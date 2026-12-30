"""Country outlines for the flag quiz hint, from Natural Earth (public domain)."""
import json
import math
import os

from shapely.geometry import MultiPolygon, Polygon, box, shape
from shapely.ops import unary_union

R = 6371.0

# Parts of a country that Natural Earth draws as separate features (the outline follows the
# UN view: the whole island of Cyprus, Somalia with Somaliland, Serbia with Kosovo).
MERGE = {
    "CY": ["Northern Cyprus", "Cyprus No Mans Area"],
    "SO": ["Somaliland"],
    "RS": ["Kosovo"],
}
# Ukraine and Russia come from Natural Earth's Ukrainian point of view, with Crimea in Ukraine
# (UN General Assembly resolution 68/262).
FROM_UKR_VIEW = {"UA", "RU"}

# Natural Earth's 1:10m map draws the smallest countries (under about 1,000 km²) with few points:
# their outlines come from geoBoundaries (gbOpen ADM0, CC BY 4.0) instead, which is more detailed.
FROM_GEOBOUNDARIES = {
    "AD", "AG", "BB", "BH", "DM", "FM", "GD", "KI", "KN", "LC", "LI", "MC", "MH", "MT", "MV", "NR", "PW", "SC",
    "SG", "SM", "ST", "TO", "TV", "VC",
}

# Parts left out of a country's outline: Svalbard and Jan Mayen are not drawn with Norway.
DROP = {"NO": lambda part: part.centroid.y > 74 or part.centroid.x < 0}

# Lakes larger than this (km²) are cut out of the countries, as on a map of the land.
LAKE_KM2 = 400


def load(default_path, ukr_path, lakes_path=None, gb_dir=None):
    def by_code(path):
        g = json.load(open(path))
        out, by_name = {}, {}
        for f in g["features"]:
            p = f["properties"]
            by_name[p["ADMIN"]] = shape(f["geometry"])
            code = p["ISO_A2_EH"]
            # Palestine is "indeterminate" in Natural Earth; it is in the quiz as a UN observer state.
            if code == "-99" or (p["TYPE"] in ("Dependency", "Lease", "Indeterminate") and code != "PS"):
                continue
            geom = shape(f["geometry"])
            if code not in out or geom.area > out[code].area:
                out[code] = geom
        return out, by_name

    base, names = by_code(default_path)
    ukr, _ = by_code(ukr_path)
    for code in FROM_UKR_VIEW:
        base[code] = ukr[code]
    for code, extra in MERGE.items():
        base[code] = unary_union([base[code]] + [names[n] for n in extra])
    if gb_dir:
        for code in sorted(FROM_GEOBOUNDARIES):
            with open(os.path.join(gb_dir, code + ".geojson"), encoding="utf-8") as f:
                base[code] = shape(json.load(f)["features"][0]["geometry"])
    for code, drop in DROP.items():
        base[code] = unary_union([p for p in parts(base[code]) if not drop(p)])
    if lakes_path:
        with open(lakes_path, encoding="utf-8") as f:
            lakes = [shape(l["geometry"]).buffer(0) for l in json.load(f)["features"]]
        lakes = [l for l in lakes if l.area * 111.32 ** 2 * math.cos(math.radians(l.centroid.y)) > LAKE_KM2]
        for code, geom in base.items():
            cut = [l for l in lakes if l.intersects(geom)]
            if cut:
                base[code] = geom.buffer(0).difference(unary_union(cut))
    return base


def parts(geom):
    return list(geom.geoms) if isinstance(geom, MultiPolygon) else [geom]


def laea(lon0, lat0):
    """Lambert azimuthal equal-area projection centred on (lon0, lat0), in km; y grows downwards."""
    l0, p0 = math.radians(lon0), math.radians(lat0)

    def f(lon, lat):
        d = (lon - lon0 + 540) % 360 - 180
        lam, phi = math.radians(d), math.radians(lat)
        k = math.sqrt(2 / (1 + math.sin(p0) * math.sin(phi) + math.cos(p0) * math.cos(phi) * math.cos(lam)))
        x = R * k * math.cos(phi) * math.sin(lam)
        y = R * k * (math.cos(p0) * math.sin(phi) - math.sin(p0) * math.cos(phi) * math.cos(lam))
        return x, -y
    return f


def project(poly, f):
    ext = [f(x, y) for x, y in poly.exterior.coords]
    holes = [[f(x, y) for x, y in r.coords] for r in poly.interiors]
    return Polygon(ext, holes)


def centre_of(polys):
    """Rough centre of lon/lat polygons, robust across the 180th meridian."""
    sx = sy = sz = w = 0.0
    for p in polys:
        c = p.representative_point()
        a = max(p.area, 1e-9)
        lon, lat = math.radians(c.x), math.radians(c.y)
        sx += a * math.cos(lat) * math.cos(lon)
        sy += a * math.cos(lat) * math.sin(lon)
        sz += a * math.sin(lat)
        w += a
    return math.degrees(math.atan2(sy, sx)), math.degrees(math.atan2(sz, math.hypot(sx, sy)))


def frame(geom):
    """How a country is drawn: the parts kept, the projection around them, and the scale that makes
    the longest side 1000 units. Returns (projection, kept lon/lat parts, bounds in km, scale)."""
    raw = parts(geom)
    lon0, lat0 = centre_of([max(raw, key=lambda p: p.area)])
    f = laea(lon0, lat0)
    proj = [project(p, f) for p in raw]
    main = max(proj, key=lambda p: p.area)
    minx, miny, maxx, maxy = main.bounds
    diag = math.hypot(maxx - minx, maxy - miny)
    reach = max(0.45 * diag, 300.0, 1500.0 if main.area < 1000 else 0.0)
    near = box(minx - reach, miny - reach, maxx + reach, maxy + reach)
    keep_ll = [r for r, p in zip(raw, proj) if p.intersects(near) and p.area >= main.area * 1e-4]
    # Project again around the centre of what is kept.
    lon0, lat0 = centre_of(keep_ll)
    f = laea(lon0, lat0)
    keep = [project(p, f) for p in keep_ll]
    allb = unary_union(keep).bounds
    s = 1000.0 / max(allb[2] - allb[0], allb[3] - allb[1])
    return f, keep_ll, allb, s


def outline(geom, tolerance=1.2):
    """The country's shape, projected, scaled so its longest side is 1000 units, as path data."""
    f, keep_ll, allb, s = frame(geom)
    keep = [project(p, f) for p in keep_ll]
    w, h = allb[2] - allb[0], allb[3] - allb[1]
    W, H = round(w * s), round(h * s)
    out = []
    for p in keep:
        rings = [list(p.exterior.coords)] + [list(r.coords) for r in p.interiors]
        rings = [[((x - allb[0]) * s, (y - allb[1]) * s) for x, y in ring] for ring in rings]
        poly = Polygon(rings[0], rings[1:]).simplify(tolerance, preserve_topology=True)
        if poly.is_empty:
            continue
        for q in parts(poly) if not isinstance(poly, Polygon) else [poly]:
            bx = q.bounds
            size = max(bx[2] - bx[0], bx[3] - bx[1])
            rs = [list(q.exterior.coords)] + [list(r.coords) for r in q.interiors]
            if size < 18:
                # A speck of an island: grow it to stay visible.
                c = q.centroid
                k = 18 / max(size, 0.01)
                rs = [[(c.x + (x - c.x) * k, c.y + (y - c.y) * k) for x, y in rs[0]]]
            for ring in rs:
                pts = [(int(round(x)), int(round(y))) for x, y in ring]
                dedup = [pts[0]] + [b for a, b in zip(pts, pts[1:]) if a != b]
                if len(dedup) < 4:
                    continue
                out.append(dedup)
    return W, H, path_data(out)


def path_data(rings):
    s = []
    cur = (0, 0)
    for ring in rings:
        x, y = ring[0]
        s.append(("M%d %d" % (x, y)) if not s else "m" + _n([x - cur[0], y - cur[1]]))
        start = cur = (x, y)
        body = []
        for x, y in ring[1:-1]:
            body += [x - cur[0], y - cur[1]]
            cur = (x, y)
        if body:
            s.append("l" + _n(body))
        s.append("z")
        cur = start
    return "".join(s)


def _n(vals):
    out = ""
    for v in vals:
        t = str(v)
        out += t if (not out or t.startswith("-")) else " " + t
    return out
