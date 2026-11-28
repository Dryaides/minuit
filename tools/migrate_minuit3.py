#!/usr/bin/env python3
"""Rewrite Java sources from minuit 2.x packages to minuit 3.0 packages.

Usage:
    python -I migrate_minuit3.py SRC_DIR [--map packages.tsv] [--dry-run] [--diff]
                                 [--wildcard] [--comments] [--strings] [--move-sources]

What it does, per .java file under SRC_DIR (and only there):
- rewrites single-type imports, static imports and fully qualified names in code
  (dev.dryaides.minuit.Foo -> dev.dryaides.minuit.widget.Foo) from the map;
- replaces `import dev.dryaides.minuit.*;` with one import per minuit type the file uses
  (or, with --wildcard, one on-demand import per new package it uses), keeping the old
  wildcard line when some used types stay in the old package;
- leaves string literals and comments alone unless --strings / --comments is given
  (then dotted and slashed names are rewritten there too);
- --move-sources is for minuit's own tree: a file in an old package is moved to its new
  package directory, its package line rewritten, and the old same-package references get
  the imports they now need.

The map is a TSV with two columns, old and new fully qualified name, one top-level type per
row; '#' starts a comment line. Several --map options may be given.
Python standard library only. Never writes outside SRC_DIR, never follows a symlink out.
"""
import argparse
import difflib
import os
import re
import subprocess
import sys

ID = re.compile(r"[A-Za-z_$][A-Za-z0-9_$]*")


def mask(text):
    """Return (code, kinds): code has comments and literals blanked with spaces (newlines kept);
    kinds[i] is 'c' (code), 'm' (comment) or 's' (string/char literal) for each char."""
    out = list(text)
    kinds = ["c"] * len(text)
    i, n = 0, len(text)
    while i < n:
        ch = text[i]
        if ch == "/" and i + 1 < n and text[i + 1] == "/":
            j = text.find("\n", i)
            j = n if j < 0 else j
            for k in range(i, j):
                out[k] = " "
                kinds[k] = "m"
            i = j
        elif ch == "/" and i + 1 < n and text[i + 1] == "*":
            j = text.find("*/", i + 2)
            j = n if j < 0 else j + 2
            for k in range(i, j):
                if out[k] != "\n":
                    out[k] = " "
                kinds[k] = "m"
            i = j
        elif text.startswith('"""', i):
            j = i + 3
            while j < n:
                if text[j] == "\\":
                    j += 2
                    continue
                if text.startswith('"""', j):
                    j += 3
                    break
                j += 1
            for k in range(i, min(j, n)):
                if out[k] != "\n":
                    out[k] = " "
                kinds[k] = "s"
            i = j
        elif ch == '"' or ch == "'":
            j = i + 1
            while j < n and text[j] != ch and text[j] != "\n":
                j += 2 if text[j] == "\\" else 1
            j = min(j + 1, n)
            for k in range(i, j):
                out[k] = " "
                kinds[k] = "s"
            i = j
        else:
            i += 1
    return "".join(out), kinds


def load_map(paths):
    m = {}
    for p in paths:
        with open(p, encoding="utf-8") as f:
            for line in f:
                line = line.rstrip("\n")
                if not line or line.startswith("#"):
                    continue
                parts = line.split("\t")
                if len(parts) < 2 or parts[0] == "old":
                    continue
                m[parts[0].strip()] = parts[1].strip()
    return m


def pkg_of(fqn):
    return fqn.rsplit(".", 1)[0]


def simple(fqn):
    return fqn.rsplit(".", 1)[1]


class Mapping:
    def __init__(self, m):
        self.m = m
        self.old_pkgs = {pkg_of(k) for k in m}
        # simple name -> old fqn, per old package
        self.by_pkg = {}
        for k in m:
            self.by_pkg.setdefault(pkg_of(k), {})[simple(k)] = k
        # every old-package top-level name, including the ones that stay (old == new)
        alts = sorted(self.old_pkgs, key=len, reverse=True)
        self.fqn_re = re.compile(
            r"\b(" + "|".join(re.escape(p).replace(r"\.", r"\s*\.\s*") for p in alts) +
            r")\s*\.\s*([A-Z][A-Za-z0-9_$]*)")
        self.slash_re = re.compile(
            r"\b(" + "|".join(re.escape(p.replace(".", "/")) for p in alts) + r")/([A-Z][A-Za-z0-9_$]*)")


PKG_RE = re.compile(r"^\s*package\s+([\w.]+)\s*;", re.M)
IMPORT_RE = re.compile(r"^[ \t]*import\s+(static\s+)?([\w.\s]+?)(\.\s*\*)?\s*;[ \t]*\r?\n?", re.M)
DECL_RE = re.compile(r"\b(class|interface|enum|record)\s+([A-Za-z_$][\w$]*)")
DOC_REF_RE = re.compile(r"(?:\{@link(?:plain)?|@see|@throws|@exception)\s+([A-Z][A-Za-z0-9_$]*)\b")
TOP_DECL_RE = re.compile(r"^(?:(?:public|final|abstract|sealed|non-sealed|strictfp)\s+)*(?:class|interface|enum|record|@interface)\s+([A-Za-z_$][\w$]*)", re.M)


def used_names(code, start):
    """Simple identifiers in code after `start` that are not member accesses (not after a dot)."""
    names = set()
    for mt in ID.finditer(code, start):
        k = mt.start() - 1
        while k >= 0 and code[k] in " \t\r\n":
            k -= 1
        if k >= 0 and code[k] == ".":
            continue
        names.add(mt.group(0))
    return names


def inside(root, path):
    root = os.path.realpath(root)
    path = os.path.realpath(path)
    return os.path.commonpath([root, path]) == root


def process(path, root, mp, opts, report):
    with open(path, encoding="utf-8", newline="") as f:
        text = f.read()
    code, kinds = mask(text)
    nl = "\r\n" if "\r\n" in text else "\n"
    stats = {"imports": 0, "wildcards": 0, "added": 0, "fqn": 0, "strcom": 0, "left_strcom": 0,
             "unresolved": [], "moved": None, "package": None}

    pm = PKG_RE.search(code)
    file_pkg = pm.group(1) if pm else ""
    top_names = set(TOP_DECL_RE.findall(code))
    all_decls = {m.group(2) for m in DECL_RE.finditer(code)}

    imports = list(IMPORT_RE.finditer(code))
    body_start = imports[-1].end() if imports else (pm.end() if pm else 0)
    names = used_names(code, body_start)
    # names a javadoc tag points at: a moved file needs their import too, or javadoc cannot resolve the link
    for dm in DOC_REF_RE.finditer(text, body_start):
        if kinds[dm.start()] == "m":
            names.add(dm.group(1))

    explicit = {}  # simple name -> fqn imported explicitly (non-static)
    for im in imports:
        if not im.group(1) and not im.group(3):
            fq = re.sub(r"\s+", "", im.group(2))
            explicit[simple(fq)] = fq

    sibling_dir = os.path.dirname(path)
    edits = []  # (start, end, replacement)

    # 1. fully qualified names anywhere in code (imports included)
    for m in mp.fqn_re.finditer(code):
        old = re.sub(r"\s+", "", m.group(1)) + "." + m.group(2)
        if old in mp.m:
            new = mp.m[old]
            if new != old:
                in_import = any(im.start() <= m.start() < im.end() for im in imports)
                edits.append((m.start(), m.end(), new))
                stats["imports" if in_import else "fqn"] += 1
        else:
            # a name in an old package that the map does not know (removed, misspelt, nested path)
            stats["unresolved"].append("unknown type " + old)

    # 2. comments and strings: count, rewrite only on request
    def strcom_pass(regex, sep):
        for m in regex.finditer(text):
            kind = kinds[m.start()]
            if kind == "c":
                continue
            old = m.group(1).replace("/", ".") + "." + m.group(2)
            old = re.sub(r"\s+", "", old)
            if old not in mp.m or mp.m[old] == old:
                continue
            want = (kind == "m" and opts.comments) or (kind == "s" and opts.strings)
            if want:
                new = mp.m[old]
                edits.append((m.start(), m.end(), new.replace(".", sep)))
                stats["strcom"] += 1
            else:
                stats["left_strcom"] += 1
    fqn_text_re = re.compile(mp.fqn_re.pattern.replace(r"\s*\.\s*", r"\."))
    strcom_pass(fqn_text_re, ".")
    strcom_pass(mp.slash_re, "/")

    # 3. on-demand imports of an old package, and the implicit one for files in an old package
    wild_old = [im for im in imports if not im.group(1) and im.group(3)
                and re.sub(r"\s+", "", im.group(2)) in mp.old_pkgs]
    implicit = file_pkg in mp.old_pkgs and opts.move_sources
    new_file_pkg = file_pkg
    if implicit:
        mine = [mp.m.get(file_pkg + "." + t) for t in top_names]
        mine = [x for x in mine if x]
        if mine:
            new_file_pkg = pkg_of(mine[0])
            if len({pkg_of(x) for x in mine}) > 1:
                stats["unresolved"].append("top-level types of one file go to different packages")

    def resolve(pkg_old):
        """Old-package names this file uses through an on-demand or implicit import."""
        out, keep_old = [], False
        for name in sorted(names):
            fq = mp.by_pkg.get(pkg_old, {}).get(name)
            if not fq:
                continue
            if name in top_names:
                continue
            if name in explicit and explicit[name] != fq:
                continue
            if pkg_old != file_pkg and os.path.exists(os.path.join(sibling_dir, name + ".java")):
                stats["unresolved"].append(f"{name}: same-package {name}.java shadows the wildcard, left alone")
                continue
            new = mp.m[fq]
            if pkg_of(new) == new_file_pkg:
                continue
            if pkg_of(new) == pkg_old and pkg_old != file_pkg:
                keep_old = True
                continue
            if name in explicit and explicit[name] == fq:
                continue
            out.append(new)
        return sorted(out), keep_old

    new_imports = []
    for im in wild_old:
        pkg_old = re.sub(r"\s+", "", im.group(2))
        add, keep_old = resolve(pkg_old)
        stats["wildcards"] += 1
        lines = []
        if keep_old:
            lines.append(f"import {pkg_old}.*;")
        if opts.wildcard:
            lines += [f"import {p}.*;" for p in sorted({pkg_of(x) for x in add})]
        else:
            lines += [f"import {x};" for x in add]
        stats["added"] += len(add)
        rep = nl.join(lines) + (nl if lines else "")
        # drop the FQN edits that fall inside this import line (none expected, wildcard has no type)
        edits.append((im.start(), im.end(), rep))
    if implicit:
        add, _ = resolve(file_pkg)
        stats["added"] += len(add)
        new_imports = ([f"import {p}.*;" for p in sorted({pkg_of(x) for x in add})] if opts.wildcard
                       else [f"import {x};" for x in add])

    # 4. package line and the extra imports of a moved file
    if implicit and new_file_pkg != file_pkg:
        edits.append((pm.start(1), pm.end(1), new_file_pkg))
        stats["package"] = (file_pkg, new_file_pkg)
    if new_imports:
        block = nl.join(new_imports) + nl
        if imports:
            pos = imports[0].start()
            edits.append((pos, pos, block))
        else:
            pos = pm.end() if pm else 0
            edits.append((pos, pos, nl + nl + block.rstrip("\r\n") if pm else block))

    # apply edits from the end
    out = text
    last = None
    for s, e, r in sorted(edits, key=lambda e: (e[0], e[1]), reverse=True):
        if last is not None and e > last:
            continue  # overlapping edit (an FQN inside a replaced wildcard line): the outer one wins
        out = out[:s] + r + out[e:]
        last = s

    dest = path
    if stats["package"]:
        old_rel = file_pkg.replace(".", os.sep)
        d = os.path.dirname(os.path.abspath(path))
        if d.endswith(old_rel):
            src_root = d[: -len(old_rel)]
            dest = os.path.join(src_root, new_file_pkg.replace(".", os.sep), os.path.basename(path))
        else:
            stats["unresolved"].append("file directory does not match its package; not moved")
        if not inside(root, dest):
            stats["unresolved"].append("move target outside the folder; not moved")
            dest = path
        stats["moved"] = os.path.relpath(dest, root) if dest != path else None

    changed = out != text or dest != path
    report.append((path, stats, changed))
    if opts.diff and out != text:
        rel = os.path.relpath(path, root)
        sys.stdout.writelines(difflib.unified_diff(
            text.splitlines(True), out.splitlines(True), "a/" + rel, "b/" + rel, n=0))
    if changed and not opts.dry_run:
        if not inside(root, path) or not inside(root, dest):
            raise SystemExit(f"refusing to write outside {root}: {dest}")
        tmp = dest + ".migrate.tmp"
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        if dest != path and opts.git:
            subprocess.run(["git", "mv", path, dest], cwd=os.path.dirname(path), check=True)
            path = dest
        with open(tmp, "w", encoding="utf-8", newline="") as f:
            f.write(out)
        os.replace(tmp, dest)
        if dest != path:
            os.remove(path)  # the file now lives at dest; both are inside the folder
    return stats


def main(argv=None):
    here = os.path.dirname(os.path.abspath(__file__))
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("src")
    ap.add_argument("--map", action="append", help="TSV old<TAB>new (default: packages.tsv beside this script)")
    ap.add_argument("--dry-run", action="store_true", help="change nothing, print the per-file summary")
    ap.add_argument("--diff", action="store_true", help="also print a unified diff of each change")
    ap.add_argument("--wildcard", action="store_true", help="expand old wildcards to new-package wildcards")
    ap.add_argument("--comments", action="store_true", help="also rewrite names inside comments")
    ap.add_argument("--strings", action="store_true", help="also rewrite names inside string literals")
    ap.add_argument("--move-sources", action="store_true", help="minuit's own tree: move files of the old package")
    ap.add_argument("--git", action="store_true", help="with --move-sources: move with `git mv` so history follows")
    ap.add_argument("--quiet", action="store_true", help="only the totals")
    opts = ap.parse_args(argv)

    root = os.path.realpath(opts.src)
    if not os.path.isdir(root):
        raise SystemExit(f"not a folder: {opts.src}")
    mp = Mapping(load_map(opts.map or [os.path.join(here, "packages.tsv")]))

    files = []
    for d, dirs, fs in os.walk(root, followlinks=False):
        dirs[:] = [x for x in dirs if not os.path.islink(os.path.join(d, x))
                   and x not in (".git", "build", ".gradle", "out", "bin")]
        for fn in fs:
            p = os.path.join(d, fn)
            if fn.endswith(".java") and not os.path.islink(p) and inside(root, p):
                files.append(p)
    files.sort()

    report = []
    for p in files:
        process(p, root, mp, opts, report)

    tot = {"files": len(files), "touched": 0, "imports": 0, "wildcards": 0, "added": 0, "fqn": 0,
           "strcom": 0, "left_strcom": 0, "moved": 0, "unresolved": 0}
    mode = "dry run" if opts.dry_run else "applied"
    for p, s, changed in report:
        if not changed and not s["unresolved"] and not s["left_strcom"]:
            continue
        tot["touched"] += changed
        for k in ("imports", "wildcards", "added", "fqn", "strcom", "left_strcom"):
            tot[k] += s[k]
        tot["moved"] += bool(s["moved"])
        tot["unresolved"] += len(s["unresolved"])
        if opts.quiet:
            continue
        parts = []
        if s["imports"]:
            parts.append(f"imports {s['imports']}")
        if s["wildcards"]:
            parts.append(f"wildcard -> {s['added']} imports")
        elif s["added"]:
            parts.append(f"+{s['added']} imports")
        if s["fqn"]:
            parts.append(f"qualified names {s['fqn']}")
        if s["strcom"]:
            parts.append(f"in strings/comments {s['strcom']}")
        if s["left_strcom"]:
            parts.append(f"left in strings/comments {s['left_strcom']}")
        if s["moved"]:
            parts.append(f"moved to {s['moved']}")
        print(f"{os.path.relpath(p, root)}: " + ", ".join(parts))
        for u in s["unresolved"]:
            print(f"    unresolved: {u}")
    print(f"[{mode}] {tot['files']} java files, {tot['touched']} touched; imports rewritten {tot['imports']}, "
          f"wildcards expanded {tot['wildcards']} into {tot['added']} imports, qualified names {tot['fqn']}, "
          f"strings/comments rewritten {tot['strcom']}, left {tot['left_strcom']}, moved {tot['moved']}, "
          f"unresolved {tot['unresolved']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
