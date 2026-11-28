"""Range jar packager: one file per loader covering several game versions (PLAN-3.0 lot R2, X1 result).

    python tools/ranges/rangejar.py --jars <tree> --loader fabric --mc 26.1.2,26.2,26.3 --out <dir>
    python tools/ranges/rangejar.py --jars <tree> --row fabric-26.x --out <dir>          (rows of gradle/ranges.tsv)
    python tools/ranges/rangejar.py --jars <tree> --loader neoforge --mc ... --neoforge merged --locator <classes dir>
    python tools/ranges/rangejar.py --check <out jar> [<out jar> ...]

Inputs are the per-version build jars <tree>/<mc>/minuit-<loader>-<mc>-<version>.jar; --jar MC=PATH names
one directly instead. --expect-shared GLOB (repeatable) fails when a matching entry is not byte-identical
across the versions.

Fabric: carrier minuit_range nesting minuit_core (the byte-identical entries, once) and one small minuit
port jar per version (version <v>+<mc>, minecraft dependency exact, depends on minuit_core).
NeoForge per-version: the plain jars, copied. NeoForge merged: shared entries once under
META-INF/minuit-range/shared/, the rest under META-INF/minuit-range/v/<mc>/, plus the RangeLocator early
service that rebuilds the running version's jar at launch.
"""
import argparse, csv, fnmatch, io, json, os, re, shutil, sys, zipfile

MOD = "minuit"
CORE = "minuit_core"
CARRIER = "minuit_range"
META = {"fabric": "fabric.mod.json", "neoforge": "META-INF/neoforge.mods.toml"}
MANIFEST = "META-INF/MANIFEST.MF"
FABRIC_NEST = "META-INF/range/"
NEO_DIR = "META-INF/minuit-range/"
LOCATOR_SVC = "META-INF/services/net.neoforged.neoforgespi.locating.IModFileCandidateLocator"
LOCATOR_CLASS = "dev/dryaides/minuitrange/RangeLocator.class"
STAMP = (1980, 2, 1, 0, 0, 0)


class PackError(Exception):
    pass


def version_key(v):
    return tuple(int(p) for p in v.split("."))


def read_jar(path):
    with zipfile.ZipFile(path) as z:
        return {i.filename: z.read(i.filename) for i in z.infolist() if not i.is_dir()}


def zip_bytes(entries):
    b = io.BytesIO()
    with zipfile.ZipFile(b, "w", zipfile.ZIP_DEFLATED) as z:
        for n in sorted(entries):
            z.writestr(zipfile.ZipInfo(n, STAMP), entries[n], compress_type=zipfile.ZIP_DEFLATED)
    return b.getvalue()


def mod_version(loader, entries):
    """The jar's own version with any +<mc> suffix removed."""
    text = entries[META[loader]].decode()
    if loader == "fabric":
        v = json.loads(text)["version"]
    else:
        v = re.search(r'(?m)^version\s*=\s*"([^"]*)"', text).group(1)
    return v.split("+")[0]


def split_shared(loader, jars, expect_shared=()):
    """Entries present in every version with the same bytes; metadata and manifest stay per version."""
    versions = list(jars)
    first = jars[versions[0]]
    common = set.intersection(*(set(j) for j in jars.values())) - {META[loader], MANIFEST}
    shared = {n for n in common if all(jars[v][n] == first[n] for v in versions)}
    every = set.union(*(set(j) for j in jars.values()))
    for pattern in expect_shared:
        bad = sorted(n for n in every if fnmatch.fnmatchcase(n, pattern) and n not in shared)
        if bad:
            raise PackError(f"assigned shared by {pattern} but not byte-identical in {', '.join(versions)}: "
                            + ", ".join(bad[:10]) + (" ..." if len(bad) > 10 else ""))
    for n in shared:
        if any(jars[v][n] != first[n] for v in versions):
            raise PackError(f"shared entry differs across versions: {n}")
    return {n: first[n] for n in sorted(shared)}


def fabric_port_meta(text, version, mc):
    m = json.loads(text)
    m["version"] = f"{version}+{mc}"
    m.setdefault("depends", {}).setdefault("minecraft", mc)
    m["depends"][CORE] = version
    return json.dumps(m, indent=2).encode()


def build_fabric(jars, version, out_dir, expect_shared=()):
    shared = split_shared("fabric", jars, expect_shared)
    first = json.loads(next(iter(jars.values()))["fabric.mod.json"])
    core = dict(shared)
    core[MANIFEST] = b"Manifest-Version: 1.0\n"
    core["fabric.mod.json"] = json.dumps({"schemaVersion": 1, "id": CORE, "version": version,
                                          "environment": "*"}, indent=2).encode()
    nested = {f"{CORE}-fabric-{version}.jar": zip_bytes(core)}
    for mc, entries in jars.items():
        port = {n: d for n, d in entries.items() if n not in shared}
        port["fabric.mod.json"] = fabric_port_meta(entries["fabric.mod.json"].decode(), version, mc)
        nested[f"{MOD}-fabric-{version}+{mc}.jar"] = zip_bytes(port)
    carrier = {MANIFEST: b"Manifest-Version: 1.0\n"}
    for n, data in nested.items():
        carrier[FABRIC_NEST + n] = data
    mcs = list(jars)
    carrier["fabric.mod.json"] = json.dumps({
        "schemaVersion": 1, "id": CARRIER, "version": version, "name": f"{MOD} ({mcs[0]}-{mcs[-1]})",
        "environment": "*",
        "depends": {"fabricloader": first.get("depends", {}).get("fabricloader", "*")},
        "jars": [{"file": FABRIC_NEST + n} for n in nested]}, indent=2).encode()
    path = os.path.join(out_dir, f"{MOD}-fabric-{mcs[0]}-{mcs[-1]}-{version}.jar")
    write(path, carrier)
    return [path]


def neo_port_meta(text, version, mc):
    return re.sub(r'(?m)^version\s*=\s*"[^"]*"', f'version = "{version}+{mc}"', text, count=1).encode()


def neo_carrier_toml(version, mcs):
    return (f'modLoader = "lowcodefml"\nloaderVersion = "[1,)"\nlicense = "PolyForm Shield 1.0.0"\n\n'
            f'[[mods]]\nmodId = "{CARRIER}"\nversion = "{version}"\n'
            f'displayName = "{MOD} ({mcs[0]}-{mcs[-1]})"\ndisplayTest = "IGNORE_ALL_VERSION"\n').encode()


def build_neo_merged(jars, version, out_dir, locator, expect_shared=(), accepts=None):
    shared = split_shared("neoforge", jars, expect_shared)
    if os.path.isdir(locator):
        locator = os.path.join(locator, *LOCATOR_CLASS.split("/"))
    if not os.path.isfile(locator):
        raise PackError(f"locator class not found: {locator}")
    mcs = list(jars)
    carrier = {MANIFEST: b"Manifest-Version: 1.0\n",
               META["neoforge"]: neo_carrier_toml(version, mcs),
               LOCATOR_SVC: b"dev.dryaides.minuitrange.RangeLocator\n",
               LOCATOR_CLASS: open(locator, "rb").read(),
               NEO_DIR + "merged": b""}
    for n, d in shared.items():
        carrier[NEO_DIR + "shared/" + n] = d
    for mc, entries in jars.items():
        for n, d in entries.items():
            if n in shared:
                continue
            if n == META["neoforge"]:
                d = neo_port_meta(d.decode(), version, mc)
            carrier[NEO_DIR + f"v/{mc}/" + n] = d
    for mc, games in (accepts or {}).items():
        if mc not in jars:
            raise PackError(f"--accept {mc}: no such game version in the build")
        carrier[NEO_DIR + f"v/{mc}/accepts"] = "".join(g + "\n" for g in games).encode()
    path = os.path.join(out_dir, f"{MOD}-neoforge-{mcs[0]}-{mcs[-1]}-{version}.jar")
    write(path, carrier)
    return [path]


def build_neo_per_version(paths, version, out_dir):
    outs = []
    for mc, src in paths.items():
        dst = os.path.join(out_dir, f"{MOD}-neoforge-{mc}-{version}.jar")
        shutil.copyfile(src, dst)
        outs.append(dst)
    return outs


def write(path, entries):
    with open(path, "wb") as f:
        f.write(zip_bytes(entries))


# --- check ---

def mc_in_range(mc, rng):
    """Maven range as NeoForge writes it: [a], [a,b), [a,b], (a,b), [a,)."""
    m = re.fullmatch(r"([\[(])([^,\])]*)(?:,([^\])]*))?([\])])", rng.strip())
    if not m:
        return False
    lo_inc, lo, hi, hi_inc = m.group(1) == "[", m.group(2).strip(), m.group(3), m.group(4) == "]"
    k = version_key(mc)
    if hi is None:
        return k == version_key(lo)
    hi = hi.strip()
    if lo and (k < version_key(lo) or (k == version_key(lo) and not lo_inc)):
        return False
    if hi and (k > version_key(hi) or (k == version_key(hi) and not hi_inc)):
        return False
    return True


def neo_meta(text):
    mod_id = re.search(r'(?m)^modId\s*=\s*"([^"]*)"', text).group(1)
    ver = re.search(r'(?m)^version\s*=\s*"([^"]*)"', text).group(1)
    mc = re.search(r'modId\s*=\s*"minecraft"[^\[]*?versionRange\s*=\s*"([^"]*)"', text, re.S)
    return mod_id, ver, mc.group(1) if mc else None


def packages(names):
    return {n.rsplit("/", 1)[0] for n in names if n.endswith(".class") and "/" in n
            and not n.startswith("META-INF/")}


def check(path):
    """Returns a list of problems (empty when the jar holds) and prints one line per variant."""
    problems = []
    entries = read_jar(path)
    if "fabric.mod.json" in entries:
        top = json.loads(entries["fabric.mod.json"])
        if top.get("id") != CARRIER:
            return [f"{path}: fabric carrier id is {top.get('id')}, expected {CARRIER}"]
        version = top["version"]
        for j in top.get("jars", []):
            if j["file"] not in entries:
                problems.append(f"listed but missing: {j['file']}")
                continue
            inner = read_jar(io.BytesIO(entries[j["file"]]))
            m = json.loads(inner["fabric.mod.json"])
            dep = m.get("depends", {})
            print(f"  {j['file']}: id {m['id']}, version {m['version']}, minecraft {dep.get('minecraft', '-')}")
            if m["id"] == CORE:
                if m["version"] != version:
                    problems.append(f"{j['file']}: {CORE} version {m['version']} != {version}")
            elif m["id"] == MOD:
                v, _, mc = m["version"].partition("+")
                if v != version or not mc or not dep.get("minecraft") or dep.get(CORE) != version:
                    problems.append(f"{j['file']}: version {m['version']}, minecraft {dep.get('minecraft')}, "
                                    f"{CORE} {dep.get(CORE)} do not match {version}+<mc>")
            else:
                problems.append(f"{j['file']}: unexpected id {m['id']}")
        return problems
    toml = entries.get(META["neoforge"])
    if toml is None:
        return [f"{path}: no fabric.mod.json nor neoforge.mods.toml"]
    if NEO_DIR + "merged" not in entries:
        mod_id, ver, rng = neo_meta(toml.decode())
        print(f"  {os.path.basename(path)}: id {mod_id}, version {ver}, minecraft {rng}")
        named = re.match(rf"{MOD}-neoforge-([\d.]+?)-\d+\.\d+\.\d+\.jar$", os.path.basename(path))
        mc = ver.split("+", 1)[1] if "+" in ver else named and named.group(1)
        if mod_id != MOD or not mc or rng is None or not mc_in_range(mc, rng):
            problems.append(f"{path}: id {mod_id}, version {ver}, minecraft {rng}")
        return problems
    _, version, _ = neo_meta(toml.decode())
    if LOCATOR_CLASS not in entries or entries.get(LOCATOR_SVC, b"").strip() != b"dev.dryaides.minuitrange.RangeLocator":
        problems.append("locator class or service file missing")
    shared = {n[len(NEO_DIR + "shared/"):] for n in entries if n.startswith(NEO_DIR + "shared/")}
    per = {}
    for n in entries:
        if n.startswith(NEO_DIR + "v/"):
            mc, _, rest = n[len(NEO_DIR + "v/"):].partition("/")
            per.setdefault(mc, set()).add(rest)
    carrier_pkgs = packages(n for n in entries if not n.startswith(NEO_DIR))
    for mc in sorted(per, key=version_key):
        meta = entries.get(NEO_DIR + f"v/{mc}/" + META["neoforge"])
        if meta is None:
            problems.append(f"v/{mc}: no neoforge.mods.toml")
            continue
        mod_id, ver, rng = neo_meta(meta.decode())
        print(f"  v/{mc}: id {mod_id}, version {ver}, minecraft {rng}, {len(per[mc])} own + {len(shared)} shared")
        if mod_id != MOD or ver != f"{version}+{mc}" or rng is None or not mc_in_range(mc, rng):
            problems.append(f"v/{mc}: id {mod_id}, version {ver}, minecraft {rng}")
        # The carrier and the merged jar are two JPMS modules at launch; one package in both is refused.
        clash = carrier_pkgs & packages(shared | per[mc])
        if clash:
            problems.append(f"v/{mc}: packages split with the carrier: {', '.join(sorted(clash))}")
    return problems


# --- inputs and report ---

def find_jar(tree, loader, mc):
    d = os.path.join(tree, mc)
    pat = re.compile(rf"{MOD}-{loader}-{re.escape(mc)}-(\d+\.\d+\.\d+)\.jar$")
    hits = sorted(f for f in os.listdir(d) if pat.match(f)) if os.path.isdir(d) else []
    if not hits:
        raise PackError(f"no {MOD}-{loader}-{mc}-<version>.jar in {d}")
    return os.path.join(d, hits[-1])


def row_versions(root, file_id):
    with open(os.path.join(root, "gradle", "ranges.tsv"), newline="") as f:
        rows = [r for r in csv.DictReader(f, delimiter="\t") if r["file"] == file_id]
    if not rows:
        raise PackError(f"no row {file_id} in gradle/ranges.tsv")
    return rows[0]["loader"], sorted({r["mc"] for r in rows}, key=version_key)


def report(path):
    size = os.path.getsize(path)
    print(f"{os.path.basename(path)}: {size} bytes ({size / 1e6:.2f} MB)")
    with zipfile.ZipFile(path) as z:
        for i in z.infolist():
            if i.filename.endswith(".jar"):
                n = len(zipfile.ZipFile(io.BytesIO(z.read(i))).namelist())
                print(f"  {i.filename}: {i.file_size} bytes, {n} entries")
        if NEO_DIR + "merged" in z.namelist():
            names = z.namelist()
            print(f"  shared: {sum(n.startswith(NEO_DIR + 'shared/') for n in names)} entries")
            mcs = sorted({n[len(NEO_DIR + 'v/'):].split('/')[0] for n in names if n.startswith(NEO_DIR + 'v/')},
                         key=version_key)
            for mc in mcs:
                print(f"  v/{mc}: {sum(n.startswith(NEO_DIR + f'v/{mc}/') for n in names)} entries")


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    p.add_argument("--check", nargs="+", metavar="JAR")
    p.add_argument("--jars", help="build tree holding <mc>/minuit-<loader>-<mc>-<version>.jar")
    p.add_argument("--jar", action="append", default=[], metavar="MC=PATH")
    p.add_argument("--loader", choices=["fabric", "neoforge"])
    p.add_argument("--mc", help="comma-separated game versions")
    p.add_argument("--row", help="file id in gradle/ranges.tsv")
    p.add_argument("--root", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
    p.add_argument("--neoforge", choices=["per-version", "merged"], default="per-version")
    p.add_argument("--locator", help="compiled RangeLocator: its classes dir or the .class file")
    p.add_argument("--expect-shared", action="append", default=[], metavar="GLOB")
    p.add_argument("--accept", action="append", default=[], metavar="MC=V1,V2",
                   help="NeoForge merged: game versions served by the v/MC build")
    p.add_argument("--out")
    a = p.parse_args(argv)
    try:
        if a.check:
            bad = 0
            for j in a.check:
                print(j)
                for problem in check(j):
                    print("  FAIL " + problem)
                    bad += 1
            return 1 if bad else 0
        loader, mcs = a.loader, a.mc.split(",") if a.mc else []
        if a.row:
            loader, mcs = row_versions(a.root, a.row)
        paths = dict(kv.split("=", 1) for kv in a.jar)
        if not mcs:
            mcs = list(paths)
        mcs = sorted(mcs, key=version_key)
        if not loader or len(mcs) < 2 or not a.out:
            p.error("need --loader (or --row), two or more game versions and --out")
        paths = {mc: paths.get(mc) or find_jar(a.jars, loader, mc) for mc in mcs}
        jars = {mc: read_jar(paths[mc]) for mc in mcs}
        versions = {mod_version(loader, j) for j in jars.values()}
        if len(versions) != 1:
            raise PackError(f"input jars disagree on the mod version: {sorted(versions)}")
        version = versions.pop()
        os.makedirs(a.out, exist_ok=True)
        if loader == "fabric":
            outs = build_fabric(jars, version, a.out, a.expect_shared)
        elif a.neoforge == "merged":
            if not a.locator:
                p.error("--neoforge merged needs --locator")
            accepts = {k: v.split(",") for k, v in (kv.split("=", 1) for kv in a.accept)}
            outs = build_neo_merged(jars, version, a.out, a.locator, a.expect_shared, accepts)
        else:
            outs = build_neo_per_version(paths, version, a.out)
        for o in outs:
            report(o)
    except PackError as e:
        print("error: " + str(e), file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
