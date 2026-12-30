#!/usr/bin/env python3
"""Checks every flag the app draws against a reference set of flag SVGs (another source), so a
wrong colour, an old design or a drawing mistake shows up.

For each country, the app's drawing (read back from app/src/main/assets/flags/) and the reference
are rendered side by side, and two numbers are measured:

- colours: each main colour (at least 2% of the flag) of one is matched with the closest main
  colour of the other; the worst colour distance (CIE76 ΔE, 0 = same, under about 10 hard to tell
  apart, over 25 another colour) is kept, both ways;
- design: both are stretched to the same size and compared point by point (mean ΔE), which shows
  stripes, emblems or stars that are not where they should be.

    python3 scripts/flags/check_flags.py <reference svg dir> <ratio: same|any> <report dir>

"same" when the reference has each flag's own proportions (Wikimedia Commons), "any" when it
does not (flag-icons draws them all 4:3, so only the colours are compared). The report lists every
country with both numbers and keeps a picture of the two flags for each.

Needs Python 3 with cairosvg, Pillow and numpy.
"""
import io
import os
import sys

import cairosvg
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from countries import INCLUDED  # noqa: E402

ASSETS = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "flags")
WIDTH = 300


def asset_svg(code):
    """The app's flag as an SVG, rebuilt from its drawing steps."""
    lines = open(os.path.join(ASSETS, code.lower() + ".txt"), encoding="utf-8").read().split("\n")
    _, w, h = lines[0].split()
    body, clips = [], 0
    for line in lines[1:]:
        if line.startswith("outline "):
            break
        if line == "]":
            body.append("</g>")
            continue
        kind, rest = line[0], line[2:]
        if kind == "[":
            rule, d = rest.split(" ", 1)
            clips += 1
            body.append(f'<clipPath id="c{clips}"><path clip-rule="{"evenodd" if rule == "e" else "nonzero"}" d="{d}"/></clipPath><g clip-path="url(#c{clips})">')
        elif kind == "F":
            color, rule, d = rest.split(" ", 2)
            body.append(f'<path {paint("fill", color)} fill-rule="{"evenodd" if rule == "e" else "nonzero"}" d="{d}"/>')
        elif kind == "S":
            color, width, ends, d = rest.split(" ", 3)
            cap = {"b": "butt", "r": "round", "s": "square"}[ends[0]]
            join = {"m": "miter", "r": "round", "v": "bevel"}[ends[1]]
            body.append(f'<path fill="none" {paint("stroke", color)} stroke-width="{width}" stroke-linecap="{cap}" stroke-linejoin="{join}" d="{d}"/>')
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">{"".join(body)}</svg>'


def paint(attr, color):
    if len(color) == 9:
        return f'{attr}="#{color[3:]}" {attr}-opacity="{int(color[1:3], 16) / 255:.3f}"'
    return f'{attr}="{color}"'


def render(svg_bytes, width, height=None):
    png = cairosvg.svg2png(bytestring=svg_bytes, output_width=width, output_height=height)
    im = Image.open(io.BytesIO(png)).convert("RGBA")
    # Transparent parts (around Nepal's flag) count as white.
    bg = Image.new("RGBA", im.size, (255, 255, 255, 255))
    return Image.alpha_composite(bg, im).convert("RGB")


def lab(rgb):
    """sRGB (0..255, any shape ending in 3) to CIE Lab."""
    c = np.asarray(rgb, dtype=float) / 255.0
    c = np.where(c > 0.04045, ((c + 0.055) / 1.055) ** 2.4, c / 12.92)
    m = np.array([[0.4124, 0.3576, 0.1805], [0.2126, 0.7152, 0.0722], [0.0193, 0.1192, 0.9505]])
    xyz = c @ m.T / np.array([0.95047, 1.0, 1.08883])
    f = np.where(xyz > 0.008856, np.cbrt(xyz), 7.787 * xyz + 16 / 116)
    return np.stack([116 * f[..., 1] - 16, 500 * (f[..., 0] - f[..., 1]), 200 * (f[..., 1] - f[..., 2])], axis=-1)


def main_colours(im):
    """The colours that cover at least 2% of the flag (after merging near shades)."""
    q = im.quantize(colors=16, method=Image.Quantize.MEDIANCUT)
    pal = np.array(q.getpalette()[:48]).reshape(-1, 3)
    counts = np.bincount(np.asarray(q).ravel(), minlength=16)
    total = counts.sum()
    return [pal[i] for i in range(16) if counts[i] >= 0.02 * total]


def colour_gap(a, b):
    la, lb = lab(np.array(a)), lab(np.array(b))
    d = np.linalg.norm(la[:, None, :] - lb[None, :, :], axis=-1)
    return max(d.min(axis=1).max(), d.min(axis=0).max())


def main(reference, ratio, out):
    os.makedirs(out, exist_ok=True)
    rows = []
    for code in INCLUDED:
        ref_path = os.path.join(reference, code.lower() + ".svg")
        if not os.path.exists(ref_path):
            rows.append((code, None, None, "no reference"))
            continue
        mine = render(asset_svg(code).encode(), WIDTH)
        theirs = render(open(ref_path, "rb").read(), WIDTH)
        gap = colour_gap(main_colours(mine), main_colours(theirs))
        note = ""
        design = None
        if ratio == "same":
            if abs(mine.size[1] / mine.size[0] - theirs.size[1] / theirs.size[0]) > 0.02:
                note = f"proportions {mine.size[1] / mine.size[0]:.3f} / {theirs.size[1] / theirs.size[0]:.3f}"
            size = (120, round(120 * mine.size[1] / mine.size[0]))
            a = lab(np.asarray(mine.resize(size, Image.LANCZOS)))
            b = lab(np.asarray(theirs.resize(size, Image.LANCZOS)))
            design = float(np.linalg.norm(a - b, axis=-1).mean())
        rows.append((code, gap, design, note))
        pic = Image.new("RGB", (WIDTH * 2 + 20, max(mine.size[1], theirs.size[1])), "white")
        pic.paste(mine, (0, 0))
        pic.paste(theirs, (WIDTH + 20, 0))
        pic.save(os.path.join(out, f"{code}.png"))
    key = (lambda r: -(r[2] if r[2] is not None else -1)) if ratio == "same" else (lambda r: -(r[1] or -1))
    rows.sort(key=key)
    with open(os.path.join(out, "report.tsv"), "w", encoding="utf-8") as f:
        f.write("country\tcolour gap\tdesign gap\tnote\n")
        for code, gap, design, note in rows:
            f.write(f"{code}\t{'' if gap is None else f'{gap:.1f}'}\t{'' if design is None else f'{design:.1f}'}\t{note}\n")
    print("\n".join(f"{c}\t{g if g is None else round(g, 1)}\t{d if d is None else round(d, 1)}\t{n}" for c, g, d, n in rows[:25]))


if __name__ == "__main__":
    main(*sys.argv[1:4])
