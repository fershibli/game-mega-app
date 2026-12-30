# Flags for the flag quiz

`build.py` writes `app/src/main/assets/flags/`: one file per country with its flag and its outline,
and `names.tsv` with the country names. The app draws them on a `Canvas`; there are no images.

## Which countries

`countries.py` lists them: the 193 members of the United Nations and its two observer states (the Vatican and Palestine), minus the ones
left out (each with its reason in Portuguese, as agreed with the people who decide the product):
countries whose flag is disputed or about to change, and countries that became independent after
2000.

## Sources

| What | Where it comes from | License |
|---|---|---|
| Flags | [hampusborgos/country-flags](https://github.com/hampusborgos/country-flags), SVGs from Wikimedia Commons following each country's law | Public domain (flags are not under copyright) |
| Flag of Kyrgyzstan (2023 design) | The emblem of [lipis/flag-icons](https://github.com/lipis/flag-icons), placed on the 3:5 field in `patches/kg.svg` | MIT, see below |
| Country outlines | [Natural Earth](https://www.naturalearthdata.com/) 1:10m admin 0 countries and lakes; Ukraine and Russia from its Ukrainian point of view | Public domain |
| Outlines of the smallest countries (under about 1,000 km², listed in `outline.py`) | [geoBoundaries](https://www.geoboundaries.org/) gbOpen ADM0, by the William & Mary geoLab (Runfola et al., 2020, *geoBoundaries: A global database of political administrative boundaries*, PLoS ONE 15(4): e0231866) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| Country names | The CLDR data of the JDK (`CountryNames.java`), with the fixes in `build.py` | Unicode License |

The outlines follow the United Nations: the whole island of Cyprus, Somalia with Somaliland,
Serbia with Kosovo and Crimea in Ukraine. Each outline is projected around the country itself
(Lambert azimuthal equal-area), so it keeps its shape without showing where it is on the map.
Large lakes are cut out, as on a map of the land. Islands far from the main land (Hawaii, the
Canary Islands, Svalbard) are left out, and tiny islands are drawn a little bigger so they can be
seen.

## Checking

- `check_outlines.py` draws each outline over the same country from geoBoundaries (and the
  countries taken from geoBoundaries over Natural Earth) and measures how much they overlap.
  Differences come from tiny islands drawn bigger, from the coarse Natural Earth shapes of the
  smallest countries, and from the borders chosen above (Kosovo, Western Sahara, Kashmir).
- `check_flags.py` compares each flag with another set of flags (Wikimedia Commons, flag-icons):
  its main colours and, when both have the same proportions, its design point by point.

### flag-icons license

```
The MIT License (MIT)

Copyright (c) 2013 Panayiotis Lipiridis

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal in
the Software without restriction, including without limitation the rights to
use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of
the Software, and to permit persons to whom the Software is furnished to do so,
subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
```

## Running it

See the docstring of `build.py` for the downloads. It needs Python 3 with `svgelements` and
`shapely`, and a JDK. Run it again when a flag changes, then check the flags in the screenshots.
