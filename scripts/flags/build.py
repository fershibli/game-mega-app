#!/usr/bin/env python3
"""Builds the pictures and names of the flag quiz into app/src/main/assets/flags/.

- <code>.txt: the flag, as drawing operations (see flag_svg.py), then the outline of the country
  for the hint (see outline.py).
- names.tsv: the name of each country in the app's ten languages.

Sources (see README.md in this folder):

    curl -L -o flags.zip https://codeload.github.com/hampusborgos/country-flags/zip/refs/heads/main
    unzip flags.zip
    curl -L -O https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_10m_admin_0_countries.geojson
    curl -L -O https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_10m_admin_0_countries_ukr.geojson
    curl -L -O https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_10m_lakes.geojson
    mkdir gb  # the smallest countries come from geoBoundaries (see outline.py); check_outlines.py downloads
              # every country into gb/ as <CODE>.geojson
    python3 scripts/flags/build.py country-flags-main/svg ne_10m_admin_0_countries.geojson ne_10m_admin_0_countries_ukr.geojson ne_10m_lakes.geojson gb

Needs Python 3 with svgelements and shapely, and a JDK (for the country names).
"""
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from countries import INCLUDED  # noqa: E402
from flag_svg import convert  # noqa: E402
from outline import load, outline  # noqa: E402

OUT = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "flags")

# CLDR names that read badly on a button: the two Congos told apart by their capitals, a second
# name in brackets, abbreviations.
NAME_FIXES = {
    "CD": ["DR Congo", "República Democrática do Congo", "República Democrática del Congo", "République démocratique du Congo",
           "Repubblica Democratica del Congo", "Demokratische Republik Kongo", "ДР Конго", "コンゴ民主共和国", "刚果（金）",
           "جمهورية الكونغو الديمقراطية"],
    "PS": ["Palestine", "Palestina", "Palestina", "Palestine", "Palestina", "Palästina", "Палестина", "パレスチナ", "巴勒斯坦", "فلسطين"],
    "CG": ["Republic of the Congo", "República do Congo", "República del Congo", "République du Congo", "Repubblica del Congo",
           "Republik Kongo", "Республика Конго", "コンゴ共和国", "刚果（布）", "جمهورية الكونغو"],
}


def tidy(code, column, name):
    if code in NAME_FIXES:
        return NAME_FIXES[code][column]
    # "Myanmar (Burma)": keep the first name.
    name = name.split(" (")[0].split("（")[0].split("(")[0].strip()
    if column == 0:
        name = name.replace(" & ", " and ").replace("St. ", "Saint ")
    if column == 6:
        name = name.replace("о-ва", "острова")
    return name


def names():
    rows = subprocess.run(["java", os.path.join(HERE, "CountryNames.java")] + INCLUDED,
                          check=True, capture_output=True, text=True).stdout.strip().split("\n")
    out = []
    for row in rows:
        code, *cells = row.split("\t")
        assert len(cells) == 10, row
        out.append("\t".join([code] + [tidy(code, i, c) for i, c in enumerate(cells)]))
    return "\n".join(out) + "\n"


def main(flags, ne, ne_ukr, lakes, gb_dir):
    os.makedirs(OUT, exist_ok=True)
    shapes = load(ne, ne_ukr, lakes, gb_dir)
    for code in INCLUDED:
        c = code.lower()
        patch = os.path.join(HERE, "patches", c + ".svg")
        with open(patch if os.path.exists(patch) else os.path.join(flags, c + ".svg"), encoding="utf-8") as f:
            w, h, ops = convert(f.read())
        ow, oh, od = outline(shapes[code])
        with open(os.path.join(OUT, c + ".txt"), "w", encoding="utf-8", newline="\n") as f:
            f.write(f"flag {w} {h}\n" + "\n".join(ops) + f"\noutline {ow} {oh}\n{od}\n")
    with open(os.path.join(OUT, "names.tsv"), "w", encoding="utf-8", newline="\n") as f:
        f.write(names())
    print(f"{len(INCLUDED)} countries written to {os.path.normpath(OUT)}")


if __name__ == "__main__":
    main(*sys.argv[1:6])
