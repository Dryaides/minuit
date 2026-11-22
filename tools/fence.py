"""Import fence for common/ (docs/MULTIVERSION.md, slice 5), after MyCompanion's tools/fence.py.

    python tools/fence.py <tree>           check against <tree>/common/fence.tsv
    python tools/fence.py <tree> --write   rewrite fence.tsv with today's counts (only after a drop)
    python tools/fence.py <tree> --write-copies   rewrite tools/fence-copies.tsv (only after a drop)
    ./gradlew :common:fence                    the same check, also run by :common:check

Counts, per file under common/src/main/java/dev/dryaides/minuit, the distinct Minecraft names it
uses: net.minecraft and com.mojang imports, plus the fully qualified ones written in code (comments
and strings skipped). No folder is free: mixin/ and port/mc/ live in the port dirs. The port
variant folders (common/src/port<dir>/java) are not part of that count.
Fails if a file goes over its row or a file with no row has any Minecraft name.

src/main stays Java 17 source, because common compiles at Java 25 in this build: no Math.clamp,
getFirst/getLast/removeFirst/removeLast, guarded or record patterns in case, unnamed _.

Variant dirs (common/src/port<dir>/java): fails when a variant file names no Minecraft type (except a
main_overrides stand-in), when two version dirs of
one generation (port_dirs in gradle/versions/*.properties) hold a file with the same code, or when
a class sits in both the generation dir and a version dir of one port_dirs list. The loaders' version
dirs (fabric/, forge/, neoforge/ src/port<dir>/java) take the same checks; there a loader API import
also counts as a version-bound name.

Copy ratchet: same-named classes in two variant dirs (common and loaders, all families) are compared
on code lines (comments, imports and spacing left out). Per class, the lines held by copies beyond
the first at 85% and 95% similarity may not rise and no new pair of copies may appear. The counts
live in tools/fence-copies.tsv, which only --write-copies rewrites (--write leaves it alone).

Java 8 floor: the sources compiled at language level 8 (1.16.5 and 1.12.2: toolchain 8, no syntax
backport in the build) may not use var, records, sealed types, switch arrows or switch expressions,
text blocks, instanceof patterns, or the List/Set/Map.of factories (JDK 9).
"""
import difflib, glob, os, re, sys, time

FREE = ()
IMPORT = re.compile(r'^import\s+(?:static\s+)?((?:net\.minecraft|com\.mojang)\.[\w.*]+)\s*;', re.M)
FQN = re.compile(r'\b((?:net\.minecraft|com\.mojang)\.(?:[a-z_]\w*\.)+[A-Z]\w*)')
COMMENT = re.compile(r'//[^\n]*|/\*.*?\*/|"(?:\.|[^"\\n])*"', re.S)
# Comments, text blocks, strings and char literals, for the checks added after fence.tsv.
NOT_CODE = re.compile(r'//[^\n]*|/\*.*?\*/|""".*?"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])+\'', re.S)
COMMENTS = re.compile(r'//[^\n]*|/\*.*?\*/', re.S)
JAVA17 = [
    (re.compile(r'\bMath\.clamp\s*\('), 'Math.clamp (Java 21), use internal.Maths.clamp'),
    (re.compile(r'\.(?:getFirst|getLast|removeFirst|removeLast)\s*\(\s*\)'), 'SequencedCollection call (Java 21)'),
    (re.compile(r'\bcase\b[^:;]*?\bwhen\b'), 'guarded case pattern (Java 21)'),
    (re.compile(r'\bcase\s+[A-Z]\w*(?:<[^>]*>)?\s*\('), 'record pattern in case (Java 21)'),
    (re.compile(r'(?<![\w$])_(?![\w$])'), 'unnamed _ (Java 22)'),
]
# Not yet Java 17 and leaving src/main for port26x (SEPARATION.md section 9): empty since lot 3;
# FREE folders empty since lot 6. Only goes down.
JAVA17_LATER = ()
# Loader files already copied between two version dirs of one generation when loaders joined the
# port checks. Only goes down.
SAME_LATER = ('fabric/dev/dryaides/minuit/client/MinuitReiPlugin.java',)


def counts(tree):
    src = os.path.join(tree, 'common', 'src', 'main', 'java', 'dev', 'dryaides', 'minuit')
    out = {}
    for dp, _, fs in os.walk(src):
        for f in fs:
            if not f.endswith('.java'):
                continue
            rel = os.path.relpath(os.path.join(dp, f), src).replace(os.sep, '/')
            if rel.startswith(FREE):
                continue
            with open(os.path.join(dp, f), encoding='utf-8') as h:
                text = h.read()
            names = set(IMPORT.findall(text))
            names |= set(FQN.findall(COMMENT.sub(' ', IMPORT.sub('', text))))
            if names:
                out[rel[:-5]] = len(names)
    return out


def blank(m):
    return re.sub(r'[^\n]', ' ', m.group())


def java17(tree):
    src = os.path.join(tree, 'common', 'src', 'main', 'java')
    bad = []
    for dp, _, fs in os.walk(src):
        for f in fs:
            if not f.endswith('.java'):
                continue
            path = os.path.join(dp, f)
            rel = os.path.relpath(path, os.path.join(src, 'dev', 'dryaides', 'minuit')).replace(os.sep, '/')
            if rel.startswith(FREE) or rel in JAVA17_LATER:
                continue
            with open(path, encoding='utf-8') as h:
                code = NOT_CODE.sub(blank, h.read())
            for rx, why in JAVA17:
                for m in rx.finditer(code):
                    bad.append(f'common/src/main/java/.../{rel}:{code.count(chr(10), 0, m.start()) + 1}: {why}')
    return bad


def port_lists(tree):
    lists = []
    for p in sorted(glob.glob(os.path.join(tree, 'gradle', 'versions', '*.properties'))):
        with open(p, encoding='utf-8') as h:
            for line in h:
                if line.startswith('port_dirs='):
                    lists.append([d.strip() for d in line.split('=', 1)[1].split(',')])
    return lists


LOADERS = ('fabric', 'forge', 'neoforge')
LOADER_API = re.compile(r'^import\s+(?:static\s+)?(?:net\.fabricmc|net\.minecraftforge|net\.neoforged|cpw\.mods'
                        r'|org\.spongepowered|me\.shedaniel|mezz\.jei|dev\.emi|com\.terraformersmc)\.', re.M)


def variant_files(tree, root='common'):
    """{dir suffix: {class path: text}} for every <root>/src/port<dir>/java."""
    out = {}
    for d in sorted(glob.glob(os.path.join(tree, root, 'src', 'port*'))):
        java = os.path.join(d, 'java')
        files = {}
        for dp, _, fs in os.walk(java):
            for f in fs:
                if f.endswith('.java'):
                    rel = os.path.relpath(os.path.join(dp, f), java).replace(os.sep, '/')
                    with open(os.path.join(dp, f), encoding='utf-8') as h:
                        files[rel] = h.read()
        out[os.path.basename(d)[4:]] = files
    return out


def code_lines(text):
    return [l.rstrip() for l in COMMENTS.sub('', text).split('\n') if l.strip()]


def port_check(tree, root='common'):
    dirs = variant_files(tree, root)
    pre = '' if root == 'common' else root + '/'
    bad = []
    # A version dir's stand-in for a src/main class (main_overrides) may name no Minecraft type.
    overrides = set()
    vdir = os.path.join(tree, 'gradle', 'versions')
    for f in os.listdir(vdir):
        with open(os.path.join(vdir, f), encoding='utf-8') as h:
            for line in h:
                if line.startswith('main_overrides='):
                    overrides.update(x.strip() for x in line.split('=', 1)[1].split(',') if x.strip())
    for d, files in dirs.items():
        for rel, text in sorted(files.items()):
            if rel not in overrides and not IMPORT.search(text) and not FQN.search(NOT_CODE.sub(' ', text)) \
                    and not (pre and LOADER_API.search(text)):
                bad.append(f'{pre}port{d}/{rel}: names no Minecraft type, belongs in core or src/main')
    gens = {}
    for lst in port_lists(tree):
        gens.setdefault(lst[0], set()).update(lst[1:])
        for v in lst[1:]:
            for rel in sorted(set(dirs.get(lst[0], {})) & set(dirs.get(v, {}))):
                bad.append(f'{pre}{rel}: in both port{lst[0]} and port{v} (port_dirs={",".join(lst)})')
    for g, vs in sorted(gens.items()):
        vs = sorted(vs)
        for i, a in enumerate(vs):
            for b in vs[i + 1:]:
                for rel in sorted(set(dirs.get(a, {})) & set(dirs.get(b, {}))):
                    if code_lines(dirs[a][rel]) == code_lines(dirs[b][rel]) and pre + rel not in SAME_LATER:
                        bad.append(f'{pre}{rel}: same code in port{a} and port{b}, belongs in port{g}')
    lines = {pre + d: sum(len(code_lines(t)) for t in fs.values()) for d, fs in dirs.items()}
    return bad, lines


def port_fence(tree):
    bad, now = [], {}
    for root in ('common',) + LOADERS:
        b, n = port_check(tree, root)
        bad += b
        now.update(n)
    for b in bad:
        print(f'port-fence: {b}')
    print(f'port-fence: {len(now)} dirs, {sum(now.values())} code lines, ' + ('FAIL' if bad else 'ok'))
    return 1 if bad else 0


KEEP_STRINGS = re.compile(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])+\'|//[^\n]*|/\*.*?\*/', re.S)
PATTERN = re.compile(r'instanceof (\w+(?:<[^>]*>)?) (\w+)\)')


def copy_lines(text):
    # An instanceof pattern reads as the plain test, so a Java 8 copy of Java 16 code still matches.
    t = KEEP_STRINGS.sub(lambda m: m.group() if m.group()[0] in '"\'' else '', text)
    t = PATTERN.sub(r'instanceof \1)', t)
    out = []
    for line in t.split('\n'):
        line = re.sub(r'\s+', ' ', line).strip()
        if line and not line.startswith(('import ', 'package ')):
            out.append(line)
    return out


def copies(tree, cut):
    """{class: (copied lines, [[file, ...], ...])}: per class, each copy joins the first group whose
    first member it matches at ratio >= cut; a group counts its first member's lines once per extra copy."""
    by = {}
    for root in ('common',) + LOADERS:
        for d, files in variant_files(tree, root).items():
            for rel, text in files.items():
                by.setdefault(rel.rsplit('/', 1)[-1][:-5], []).append(
                    (f'{root}/src/port{d}/java/{rel}', copy_lines(text)))
    out = {}
    for name, fams in sorted(by.items()):
        if len(fams) < 2:
            continue
        groups = []
        for path, ls in sorted(fams):
            for g in groups:
                m = difflib.SequenceMatcher(None, g[0][1], ls, autojunk=False)
                if m.real_quick_ratio() >= cut and m.quick_ratio() >= cut and m.ratio() >= cut:
                    g.append((path, ls))
                    break
            else:
                groups.append([(path, ls)])
        multi = [g for g in groups if len(g) > 1]
        if multi:
            out[name] = (sum(len(g[0][1]) * (len(g) - 1) for g in multi), [[p for p, _ in g] for g in multi])
    return out


def family(path):
    root, _, port = path.split('/')[:3]
    return f'{root}:{port[4:]}'


def pairs(groups):
    out = set()
    for g in filter(None, groups.split('|')):
        fs = g.split(',')
        out |= {(a, b) for i, a in enumerate(fs) for b in fs[i + 1:]}
    return out


def copy_fence(tree, write):
    tsv = os.path.join(tree, 'tools', 'fence-copies.tsv')
    c85, c95 = copies(tree, 0.85), copies(tree, 0.95)
    rows = {k: (v[0], c95.get(k, (0,))[0], '|'.join(','.join(family(p) for p in g) for g in v[1]))
            for k, v in c85.items()}
    t85, t95 = sum(r[0] for r in rows.values()), sum(r[1] for r in rows.values())
    if write:
        with open(tsv, 'w', encoding='utf-8', newline='\n') as h:
            h.write('# class\tcode lines in copies beyond the first, at 85% similarity\tat 95%'
                    '\tgroups at 85% (root:port dir); only goes down\n')
            for k in sorted(rows):
                h.write(f'{k}\t{rows[k][0]}\t{rows[k][1]}\t{rows[k][2]}\n')
        print(f'copies: wrote {len(rows)} classes, {t85} lines at 85%, {t95} at 95%')
        return 0
    base = {}
    if os.path.exists(tsv):
        with open(tsv, encoding='utf-8') as h:
            for line in h:
                if line.strip() and not line.startswith('#'):
                    k, a, b, g = line.rstrip('\n').split('\t')
                    base[k] = (int(a), int(b), g)
    bad = 0
    for k, (a, b, g) in sorted(rows.items()):
        ba, bb, bg = base.get(k, (0, 0, ''))
        new = sorted(pairs(g) - pairs(bg))
        if a > ba or b > bb or new:
            bad += 1
            why = f'{a} lines in copies at 85% (allowed {ba}), {b} at 95% (allowed {bb})'
            if new:
                why += ', new pairs ' + ' '.join(f'{x}={y}' for x, y in new)
            print(f'copies: {k}: {why}; move the shared part to core or to common/src/main')
            for grp in c85[k][1]:
                print('    ' + ' = '.join(grp))
    drops = 0
    for k, (ba, bb, bg) in base.items():
        a, b, g = rows.get(k, (0, 0, ''))
        if a <= ba and b <= bb and pairs(g) <= pairs(bg) and (a, b, pairs(g)) != (ba, bb, pairs(bg)):
            drops += 1
    print(f'copies: {len(rows)} classes, {t85} lines at 85%, {t95} at 95%, ceiling '
          f'{sum(v[0] for v in base.values())}/{sum(v[1] for v in base.values())}'
          + (f', {drops} rows can go down (--write-copies)' if drops else '')
          + (' FAIL' if bad else ' ok'))
    return 1 if bad else 0


JAVA8 = [
    (re.compile(r'\bvar\s+[A-Za-z_$][\w$]*\s*[=:,)]'), 'var (Java 10)'),
    (re.compile(r'\brecord\s+[A-Z]\w*\s*[(<]'), 'record (Java 16)'),
    (re.compile(r'(?<![\w-])(?:sealed|non-sealed)\s+(?:abstract\s+)?(?:class|interface)\b|\bpermits\s+[A-Z]'),
     'sealed type (Java 17)'),
    (re.compile(r'\bcase\b[^:;{}]*?->|\bdefault\s*->'), 'switch arrow (Java 14)'),
    (re.compile(r'(?:[=(,]|\breturn|->)\s*switch\s*\('), 'switch expression (Java 14)'),
    (re.compile(r'\binstanceof\s+(?:final\s+)?[\w.$]+(?:<[^<>]*>)?(?:\s*\[\s*\])*\s+[A-Za-z_$]'),
     'instanceof pattern (Java 16)'),
    (re.compile(r'\b(?:List|Set|Map)\.(?:of|copyOf|ofEntries|entry)\s*\('), 'List/Set/Map factory (JDK 9)'),
]


def java8_files(tree):
    """Sources compiled at language level 8: the port dirs of the java_version=8 versions, and what the
    1.16.5 loaders take besides (common and fabric/forge main, modmenu-api, less main_overrides). The
    dev dirs (-PminuitDev only, never shipped) are left out: common/src/dev already uses Java 16.
    1.12.2 compiles three src/main files only, a subset of the same scan."""
    dirs, overrides = [], set()
    for p in sorted(glob.glob(os.path.join(tree, 'gradle', 'versions', '*.properties'))):
        with open(p, encoding='utf-8') as h:
            props = dict(line.rstrip('\n').split('=', 1) for line in h if '=' in line and not line.startswith('#'))
        if props.get('java_version', '').strip() != '8':
            continue
        for d in props.get('port_dirs', '').split(','):
            dirs += [f'{root}/src/port{d.strip()}/java' for root in ('common',) + LOADERS]
        if props.get('legacy_forge', '').strip() != 'true':
            overrides.update(x.strip() for x in props.get('main_overrides', '').split(',') if x.strip())
            dirs += [f'{root}/src/main/java' for root in ('common', 'fabric', 'forge')]
            dirs.append('fabric/src/modmenu-api/java')
    out = []
    for d in sorted(set(dirs)):
        top = os.path.join(tree, d)
        for dp, _, fs in os.walk(top):
            for f in fs:
                rel = os.path.relpath(os.path.join(dp, f), top).replace(os.sep, '/')
                if f.endswith('.java') and not (d == 'common/src/main/java' and rel in overrides):
                    out.append((f'{d}/{rel}', os.path.join(dp, f)))
    return out


def java8(tree):
    bad = []
    for name, path in java8_files(tree):
        with open(path, encoding='utf-8') as h:
            text = h.read()
        for m in NOT_CODE.finditer(text):
            if m.group().startswith('"""'):
                bad.append(f'{name}:{text.count(chr(10), 0, m.start()) + 1}: text block (Java 15)')
        code = NOT_CODE.sub(blank, text)
        for rx, why in JAVA8:
            for m in rx.finditer(code):
                bad.append(f'{name}:{code.count(chr(10), 0, m.start()) + 1}: {why}')
    return bad


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        return 2
    tree = sys.argv[1]
    write = '--write' in sys.argv[2:]
    start = time.time()
    j17 = java17(tree)
    for b in j17:
        print(f'java17: {b}')
    print(f'java17: {len(j17)} problems in common/src/main' + (' FAIL' if j17 else ' ok'))
    j8 = java8(tree)
    for b in j8:
        print(f'java8: {b}')
    print(f'java8: {len(j8)} problems in {len(java8_files(tree))} level-8 files' + (' FAIL' if j8 else ' ok'))
    port = port_fence(tree) | copy_fence(tree, '--write-copies' in sys.argv[2:])
    j17 = j17 or j8
    tsv = os.path.join(tree, 'common', 'fence.tsv')
    now = counts(tree)
    if write:
        with open(tsv, 'w', encoding='utf-8', newline='\n') as h:
            h.write('# file\tallowed Minecraft names (imports and FQN classes); only goes down\n')
            for k in sorted(now):
                h.write(f'{k}\t{now[k]}\n')
        print(f'fence: wrote {len(now)} files, {sum(now.values())} names')
        return 1 if j17 or port else 0
    allowed = {}
    with open(tsv, encoding='utf-8') as h:
        for line in h:
            if line.strip() and not line.startswith('#'):
                k, v = line.rstrip('\n').split('\t')
                allowed[k] = int(v)
    bad = [(k, n, allowed.get(k, 0)) for k, n in sorted(now.items()) if n > allowed.get(k, 0)]
    for k, n, a in bad:
        print(f'fence: {k} has {n} Minecraft names, allowed {a}')
    drops = sum(1 for k, a in allowed.items() if now.get(k, 0) < a)
    print(f'fence: {len(now)} files, {sum(now.values())} names, ceiling {sum(allowed.values())}'
          + (f', {drops} rows can go down (--write)' if drops else '')
          + (' FAIL' if bad else ' ok'))
    print(f'fence: {time.time() - start:.1f} s')
    return 1 if bad or j17 or port else 0


if __name__ == '__main__':
    sys.exit(main())
