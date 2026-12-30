#!/usr/bin/env python3
"""Checks every outline of the flag quiz against a second, independent map: geoBoundaries
(https://www.geoboundaries.org, gbOpen ADM0, CC BY 4.0), which is only read here, never shipped.

The smallest countries, drawn from geoBoundaries, are checked against Natural Earth instead.
Each country of the other map is projected and framed exactly like the app's outline, both are drawn
into the same grid, and the overlap is measured (intersection over union, 1 = identical). Borders
that the two maps draw differently on purpose (see README.md) show up as a lower overlap and are
listed, with a picture of both shapes, in the report.

    mkdir gb && python3 scripts/flags/check_outlines.py ne_10m_admin_0_countries.geojson ne_10m_admin_0_countries_ukr.geojson ne_10m_lakes.geojson gb report_dir

The geoBoundaries files are downloaded into gb/ when missing (one per country, from GitHub).
Needs Python 3 with shapely and Pillow.
"""
import json
import os
import re
import subprocess
import sys

from PIL import Image, ImageChops, ImageDraw
from shapely.geometry import box, shape

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from countries import INCLUDED  # noqa: E402
from outline import FROM_GEOBOUNDARIES, frame, load, parts, project  # noqa: E402

ASSETS = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "flags")
GRID = 400


def rings_of_asset(code):
    """The outline rings of a country's asset file, in its 1000-unit frame."""
    lines = open(os.path.join(ASSETS, code.lower() + ".txt"), encoding="utf-8").read().split("\n")
    i = next(k for k, l in enumerate(lines) if l.startswith("outline "))
    d = lines[i + 1]
    rings, cur, start, ring = [], (0, 0), (0, 0), []
    for cmd, body in re.findall(r"([MmLlZz])([^MmLlZz]*)", d):
        nums = [int(n) for n in re.findall(r"-?\d+", body)]
        if cmd in "Mm":
            x, y = (nums[0], nums[1]) if cmd == "M" else (start[0] + nums[0], start[1] + nums[1])
            cur = start = (x, y)
            ring = [cur]
        elif cmd == "l":
            for k in range(0, len(nums), 2):
                cur = (cur[0] + nums[k], cur[1] + nums[k + 1])
                ring.append(cur)
        elif cmd in "Zz":
            rings.append(ring)
            cur = start
    return rings


def raster(rings, size, scale):
    """Even-odd fill of [rings] (in frame units) into a GRID-wide mask."""
    w, h = max(1, round(size[0] * scale)), max(1, round(size[1] * scale))
    mask = Image.new("1", (w + 4, h + 4), 0)
    for ring in rings:
        if len(ring) < 3:
            continue
        one = Image.new("1", mask.size, 0)
        ImageDraw.Draw(one).polygon([(x * scale + 2, y * scale + 2) for x, y in ring], fill=1)
        mask = ImageChops.logical_xor(mask, one)
    return mask


def fetch(gb_dir, code, iso3):
    path = os.path.join(gb_dir, code + ".geojson")
    if not os.path.exists(path) or os.path.getsize(path) < 500:
        url = ("https://media.githubusercontent.com/media/wmgeolab/geoBoundaries/main/releaseData/gbOpen/"
               f"{iso3}/ADM0/geoBoundaries-{iso3}-ADM0_simplified.geojson")
        subprocess.run(["curl", "-sL", "--max-time", "120", "-o", path, url], check=True)
    return shape(json.load(open(path))["features"][0]["geometry"])


def main(ne, ne_ukr, lakes, gb_dir, out):
    os.makedirs(out, exist_ok=True)
    iso3 = {}
    for f in json.load(open(ne))["features"]:
        p = f["properties"]
        if p["ISO_A2_EH"] in INCLUDED and p["ISO_A3_EH"] != "-99":
            iso3.setdefault(p["ISO_A2_EH"], p["ISO_A3_EH"])
    for code in INCLUDED:
        fetch(gb_dir, code, iso3[code])
    shapes = load(ne, ne_ukr, lakes, gb_dir)
    # The countries drawn from geoBoundaries are checked against Natural Earth instead.
    natural_earth = load(ne, ne_ukr, lakes, None)
    rows = []
    for code in INCLUDED:
        proj, kept, bounds, s = frame(shapes[code])
        size = ((bounds[2] - bounds[0]) * s, (bounds[3] - bounds[1]) * s)
        scale = GRID / 1000.0
        mine = raster(rings_of_asset(code), size, scale)
        # The other map, framed the same way and cut to the same area (islands left out of the app's
        # outline on purpose stay out of the comparison too).
        area = box(bounds[0], bounds[1], bounds[2], bounds[3]).buffer(0.03 * max(bounds[2] - bounds[0], bounds[3] - bounds[1]))
        theirs_rings = []
        other = natural_earth[code] if code in FROM_GEOBOUNDARIES else fetch(gb_dir, code, iso3[code])
        for poly in parts(other):
            pp = project(poly, proj).buffer(0)
            pp = pp.intersection(area)
            if pp.is_empty:
                continue
            for q in parts(pp) if pp.geom_type in ("MultiPolygon", "Polygon") else [g for g in getattr(pp, "geoms", []) if g.geom_type == "Polygon"]:
                if q.geom_type != "Polygon":
                    continue
                for ring in [q.exterior] + list(q.interiors):
                    theirs_rings.append([((x - bounds[0]) * s, (y - bounds[1]) * s) for x, y in ring.coords])
        theirs = raster(theirs_rings, size, scale)
        inter = ImageChops.logical_and(mine, theirs).histogram()[-1]
        union = ImageChops.logical_or(mine, theirs).histogram()[-1]
        iou = inter / union if union else 0.0
        rows.append((iou, code))
        # Picture: the app's outline in black, geoBoundaries' in red on top, half transparent.
        pic = Image.new("RGB", mine.size, "white")
        pic.paste((40, 40, 40), mask=mine)
        overlay = Image.new("RGB", mine.size, (220, 40, 40))
        pic = Image.composite(Image.blend(pic, overlay, 0.5), pic, theirs)
        pic.save(os.path.join(out, f"{code}.png"))
    rows.sort()
    with open(os.path.join(out, "report.tsv"), "w", encoding="utf-8") as f:
        for iou, code in rows:
            f.write(f"{code}\t{iou:.3f}\n")
    print("lowest:", " ".join(f"{c} {i:.2f}" for i, c in rows[:20]))
    print("countries at 0.90 or more:", sum(1 for i, _ in rows if i >= 0.9), "of", len(rows))


if __name__ == "__main__":
    main(*sys.argv[1:6])
