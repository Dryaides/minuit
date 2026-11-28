#!/usr/bin/env python3
"""One demo state across the five code families, light/dark/glass, as a single sheet.

    python families_sheet.py                          FootprintGrid, idle
    python families_sheet.py --demo Slot --state idle --scale 1

Renders through `build.py gallery` into build/gallery, then stacks the pictures into
build/gallery/sheets/<Demo>_<state>_families.png (families as rows, labelled; light, dark, glass as columns).
Needs Pillow.
"""
import argparse, json, subprocess, sys
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent
FAMILIES = ["soft:grey", "bedrock:bedrock", "slate:teal", "bubbly:lilac", "vanilla:vanilla"]
VARIANTS = ["light", "dark", "glass"]
BG = (32, 32, 36)
LEFT, TOP, GAP = 70, 16, 4


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--demo", default="FootprintGrid")
    ap.add_argument("--state", default="idle")
    ap.add_argument("--scale", default="2")
    a = ap.parse_args()
    themes = ",".join(f"{f}:{v}" for f in FAMILIES for v in VARIANTS)
    r = subprocess.run([sys.executable, str(ROOT / "build.py"), "gallery", "--demo", a.demo, "--state", a.state,
                        "--themes", themes, "--scale", a.scale])
    if r.returncode:
        sys.exit(r.returncode)
    img_dir = ROOT / "build" / "gallery" / "img" / a.demo
    page = json.loads((img_dir / "page.json").read_text(encoding="utf-8"))
    state = next(s for s in page["states"] if s["name"] == a.state)
    cells = {(c["family"], c["variant"]): Image.open(img_dir / c["file"]).convert("RGBA") for c in state["cells"]}
    w, h = next(iter(cells.values())).size
    fams = [f.split(":")[0] for f in FAMILIES]
    sheet = Image.new("RGB", (LEFT + len(VARIANTS) * (w + GAP), TOP + len(fams) * (h + GAP)), BG)
    dr = ImageDraw.Draw(sheet)
    for j, v in enumerate(VARIANTS):
        dr.text((LEFT + j * (w + GAP), 2), v, fill=(220, 220, 220))
    for i, f in enumerate(fams):
        dr.text((4, TOP + i * (h + GAP) + 16), f, fill=(220, 220, 220))
        for j, v in enumerate(VARIANTS):
            c = cells[(f, v)]
            sheet.paste(c, (LEFT + j * (w + GAP), TOP + i * (h + GAP)), c)
    out = ROOT / "build" / "gallery" / "sheets" / f"{a.demo}_{a.state}_families.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)
    print(out)


if __name__ == "__main__":
    main()
