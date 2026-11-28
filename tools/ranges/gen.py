"""Version ranges from gradle/ranges.tsv (docs/MULTIVERSION.md, "Version ranges").

    python tools/ranges/gen.py [root]           print, per file, the declared ranges and names
    python tools/ranges/gen.py [root] --list    file, loader, game versions (tab separated, for publish.py)
    python tools/ranges/gen.py [root] --check   fail when gradle/versions/*.properties drift from the table
    python tools/ranges/gen.py [root] --write   rewrite the range keys of gradle/versions/*.properties

Wiring: the table drives the existing range keys (minecraft_version_range for mods.toml and
neoforge.mods.toml, minecraft_version_range_alt for fabric.mod.json), which the loader builds already
expand into the metadata. The Gradle scripts stay untouched: a Gradle build compiles one
gradle/versions file at a time and never sees a whole range, so the table is read where ranges
exist, here and in the packaging step that assembles a range file from its per-version builds.

A one-version file keeps the range its properties file declares today (Forge-type upper bounds such
as [26.1.2,26.2) and Fabric's ~26.2 are not derivable from the version alone); --check only proves its
floor is the row's version. A file covering several versions gets closed bounds, written by --write.
Names: minuit-<loader>-<mc> for one version, minuit-<loader>-<from>-<to> for a range; the 1.12.2
archive is minuit-forge (forge1122/build.gradle), its Maven artifact minuit-forge-1.12.2.
"""
import csv, os, re, sys

MOD = "minuit"
COLUMNS = ["file", "loader", "mc", "build", "from", "to"]
METADATA_LOADERS = ("forge", "neoforge", "fabric")


def version_key(v):
    """Mojang release order: numeric parts compared as integers, 1.20 < 1.20.1, 1.21.11 < 26.1."""
    return tuple(int(p) for p in v.split("."))


def read_table(root):
    with open(os.path.join(root, "gradle", "ranges.tsv"), newline="") as f:
        rows = list(csv.DictReader(f, delimiter="\t"))
    if rows and list(rows[0].keys()) != COLUMNS:
        sys.exit("ranges.tsv: columns must be " + " ".join(COLUMNS))
    files = {}
    for r in rows:
        files.setdefault(r["file"], []).append(r)
    for fid, rs in files.items():
        if len({(r["loader"], r["from"], r["to"]) for r in rs}) != 1:
            sys.exit(f"ranges.tsv: {fid}: loader, from and to must be the same on each of its rows")
        mcs = sorted((r["mc"] for r in rs), key=version_key)
        lo, hi = rs[0]["from"], rs[0]["to"]
        if version_key(lo) > version_key(mcs[0]) or mcs[-1] != hi:
            sys.exit(f"ranges.tsv: {fid}: rows cover {mcs[0]}..{mcs[-1]}, from/to say {lo}..{hi}")
    return files


def read_props(root, build):
    path = os.path.join(root, "gradle", "versions", build + ".properties")
    props = {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            if "=" in line and not line.lstrip().startswith("#"):
                k, v = line.rstrip("\r\n").split("=", 1)
                props[k.strip()] = v.strip()
    return path, props


def names(loader, lo, hi):
    span = lo if lo == hi else f"{lo}-{hi}"
    artifact = f"{MOD}-{loader}-{span}"
    archive = f"{MOD}-forge" if (loader, lo, hi) == ("forge", "1.12.2", "1.12.2") else artifact
    return archive, artifact


def closed_ranges(lo, hi):
    """(Forge-type Maven range, Fabric version predicate) admitting exactly lo..hi."""
    if lo == hi:
        return f"[{lo}]", lo
    return f"[{lo},{hi}]", f">={lo} <={hi}"


def floor_of(rng):
    m = re.match(r"\s*[\[(]?\s*(?:>=|~)?\s*([0-9][0-9.]*)", rng)
    return m.group(1) if m else None


def describe(root, files):
    out = []
    for fid, rs in files.items():
        r0 = rs[0]
        loader, lo, hi = r0["loader"], r0["from"], r0["to"]
        archive, artifact = names(loader, lo, hi)
        mcs = sorted((r["mc"] for r in rs), key=version_key)
        forge_rng = fabric_rng = None
        if loader in METADATA_LOADERS:
            if lo == hi:
                _, p = read_props(root, r0["build"])
                forge_rng = p.get("minecraft_version_range")
                fabric_rng = p.get("minecraft_version_range_alt")
            else:
                forge_rng, fabric_rng = closed_ranges(lo, hi)
        out.append(dict(file=fid, loader=loader, mcs=mcs, builds=sorted({r["build"] for r in rs}, key=version_key),
                        forge_range=forge_rng, fabric_range=fabric_rng, archive=archive, artifact=artifact))
    return out


def check(root, files, write=False):
    errors = []
    for fid, rs in files.items():
        r0 = rs[0]
        loader, lo, hi = r0["loader"], r0["from"], r0["to"]
        if loader not in METADATA_LOADERS:
            continue
        for r in rs:
            path, p = read_props(root, r["build"])
            if p.get("minecraft_version") != r["build"]:
                errors.append(f"{path}: minecraft_version {p.get('minecraft_version')} != build {r['build']}")
            if r["build"] == "1.12.2":
                continue
            if lo == hi:
                for key in ("minecraft_version_range", "minecraft_version_range_alt"):
                    if floor_of(p.get(key, "")) != lo:
                        errors.append(f"{path}: {key}={p.get(key)} does not start at {lo} ({fid})")
                continue
            want = dict(zip(("minecraft_version_range", "minecraft_version_range_alt"), closed_ranges(lo, hi)))
            drift = {k: v for k, v in want.items() if p.get(k) != v}
            if drift and write:
                rewrite(path, drift)
            elif drift:
                errors.append(f"{path}: {drift} expected for {fid}, found {[p.get(k) for k in drift]}")
    return errors


def rewrite(path, values):
    with open(path, encoding="utf-8", newline="") as f:
        lines = f.readlines()
    for i, line in enumerate(lines):
        k = line.split("=", 1)[0].strip()
        if k in values:
            eol = "\r\n" if line.endswith("\r\n") else "\n"
            lines[i] = f"{k}={values[k]}{eol}"
    with open(path, "w", encoding="utf-8", newline="") as f:
        f.writelines(lines)


def main(argv):
    args = [a for a in argv if not a.startswith("--")]
    root = args[0] if args else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
    files = read_table(root)
    if "--list" in argv:
        for d in describe(root, files):
            print(f"{d['file']}\t{d['loader']}\t{','.join(d['mcs'])}")
        return 0
    if "--check" in argv or "--write" in argv:
        errors = check(root, files, write="--write" in argv)
        for e in errors:
            print(e, file=sys.stderr)
        print(f"ranges: {len(files)} files, {len(errors)} errors")
        return 1 if errors else 0
    for d in describe(root, files):
        print("\t".join([d["file"], d["archive"], d["artifact"], str(d["forge_range"]), str(d["fabric_range"]),
                         ",".join(d["mcs"])]))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
