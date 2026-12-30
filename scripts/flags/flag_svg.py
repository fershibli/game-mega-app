"""Flatten a flag SVG into a small list of drawing operations.

Output (one operation per line, coordinates scaled so the flag is 1000 units wide):
  F <color> <rule> <d>          fill a path (rule: n = nonzero, e = even-odd)
  S <color> <width> <cap><join> <d>   stroke a path (cap/join: b butt, r round, s square, m miter, v bevel)
  [ <rule> <d>                  start clipping to a path
  ]                             end the last clip
Colors are #rrggbb or #aarrggbb.
"""
import math
import re
import xml.etree.ElementTree as ET

from svgelements import Arc, Close, CubicBezier, Line, Matrix, Move, Path, QuadraticBezier

NS = "{http://www.w3.org/2000/svg}"
XLINK = "{http://www.w3.org/1999/xlink}href"

NAMED = {
    "black": "#000000", "white": "#ffffff", "red": "#ff0000", "green": "#008000", "blue": "#0000ff",
    "yellow": "#ffff00", "navy": "#000080", "gold": "#ffd700", "silver": "#c0c0c0", "gray": "#808080",
    "grey": "#808080", "orange": "#ffa500", "maroon": "#800000", "purple": "#800080", "lime": "#00ff00",
    "aqua": "#00ffff", "teal": "#008080", "olive": "#808000", "fuchsia": "#ff00ff", "brown": "#a52a2a",
}

INHERITED = ["fill", "stroke", "stroke-width", "fill-rule", "stroke-linecap", "stroke-linejoin", "fill-opacity", "stroke-opacity", "clip-rule"]


def tag(el):
    return el.tag.split("}")[-1]


def parse_css(root):
    rules = {}
    for st in root.iter(NS + "style"):
        for sel, body in re.findall(r"\.([\w-]+)\s*\{([^}]*)\}", st.text or ""):
            d = rules.setdefault(sel, {})
            for decl in body.split(";"):
                if ":" in decl:
                    k, v = decl.split(":", 1)
                    d[k.strip()] = v.strip()
    return rules


def own_style(el, css):
    s = {}
    for cls in (el.get("class") or "").split():
        s.update(css.get(cls, {}))
    for k in INHERITED + ["opacity", "transform", "clip-path", "display"]:
        if el.get(k) is not None:
            s[k] = el.get(k)
    for decl in (el.get("style") or "").split(";"):
        if ":" in decl:
            k, v = decl.split(":", 1)
            s[k.strip()] = v.strip()
    return s


def color(value, gradients):
    if value is None or value == "none" or value == "transparent":
        return None
    value = value.strip()
    m = re.match(r"url\(#([^)]+)\)", value)
    if m:
        return gradients.get(m.group(1))
    if value in NAMED:
        return NAMED[value]
    m = re.match(r"rgb\((\d+),\s*(\d+),\s*(\d+)\)", value)
    if m:
        return "#%02x%02x%02x" % tuple(int(x) for x in m.groups())
    if re.match(r"#[0-9a-fA-F]{3}$", value):
        return "#" + "".join(c * 2 for c in value[1:]).lower()
    if re.match(r"#[0-9a-fA-F]{6}$", value):
        return value.lower()
    raise ValueError("color " + value)


def gradient_colors(root):
    """Each gradient becomes the average of its stop colors (a flag is small on screen)."""
    raw = {}
    for g in list(root.iter(NS + "linearGradient")) + list(root.iter(NS + "radialGradient")):
        stops = []
        for st in g.iter(NS + "stop"):
            sty = own_style(st, {})
            c = st.get("stop-color") or sty.get("stop-color") or dict(
                x.split(":", 1) for x in (st.get("style") or "").split(";") if ":" in x).get("stop-color")
            if c:
                stops.append(color(c, {}))
        raw[g.get("id")] = (stops, g.get(XLINK) or g.get("href"))
    out = {}
    for gid, (stops, href) in raw.items():
        while not stops and href:
            stops, href = raw.get(href.lstrip("#"), ([], None))
        if stops:
            r = sum(int(c[1:3], 16) for c in stops) / len(stops)
            g = sum(int(c[3:5], 16) for c in stops) / len(stops)
            b = sum(int(c[5:7], 16) for c in stops) / len(stops)
            out[gid] = "#%02x%02x%02x" % (round(r), round(g), round(b))
    return out


VIEW = [0, 0, 1, 1]


def length(v, axis):
    v = str(v).strip()
    if v.endswith("%"):
        size = VIEW[2] if axis == "x" else VIEW[3] if axis == "y" else math.hypot(VIEW[2], VIEW[3]) / math.sqrt(2)
        return float(v[:-1]) / 100 * size
    return float(re.sub(r"[a-z]+$", "", v))


def shape_d(el):
    t = tag(el)
    axes = {"x": "x", "width": "x", "cx": "x", "rx": "x", "x1": "x", "x2": "x",
            "y": "y", "height": "y", "cy": "y", "ry": "y", "y1": "y", "y2": "y"}
    f = lambda k, d=0.0: length(el.get(k) or d, axes.get(k, "r"))
    if t == "path":
        return el.get("d")
    if t == "rect":
        x, y, w, h = f("x"), f("y"), f("width"), f("height")
        if w <= 0 or h <= 0:
            return None
        rx = el.get("rx") or el.get("ry")
        if rx and float(rx) > 0:
            r = min(float(rx), w / 2, h / 2)
            return (f"M{x + r},{y}H{x + w - r}A{r},{r} 0 0 1 {x + w},{y + r}V{y + h - r}A{r},{r} 0 0 1 {x + w - r},{y + h}"
                    f"H{x + r}A{r},{r} 0 0 1 {x},{y + h - r}V{y + r}A{r},{r} 0 0 1 {x + r},{y}Z")
        return f"M{x},{y}H{x + w}V{y + h}H{x}Z"
    if t in ("circle", "ellipse"):
        cx, cy = f("cx"), f("cy")
        rx = f("r") if t == "circle" else f("rx")
        ry = f("r") if t == "circle" else f("ry")
        if rx <= 0 or ry <= 0:
            return None
        return f"M{cx - rx},{cy}A{rx},{ry} 0 1 0 {cx + rx},{cy}A{rx},{ry} 0 1 0 {cx - rx},{cy}Z"
    if t in ("polygon", "polyline"):
        nums = [float(n) for n in re.findall(r"-?[\d.]+(?:e-?\d+)?", el.get("points"))]
        pts = list(zip(nums[0::2], nums[1::2]))
        d = "M" + " L".join(f"{x},{y}" for x, y in pts)
        return d + ("Z" if t == "polygon" else "")
    if t == "line":
        return f"M{f('x1')},{f('y1')}L{f('x2')},{f('y2')}"
    return None


def fmt(v):
    s = ("%.1f" % v).rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def nums(vals):
    out = ""
    for v in vals:
        t = str(v)
        out += t if (not out or t.startswith("-")) else " " + t
    return out


def emit_d(d, m, scale):
    """Transform path data by matrix m, then scale, and write it back compactly: integer
    coordinates (a flag is 1000 units wide), relative commands, arcs as cubics."""
    p = Path(d) * m * Matrix.scale(scale)
    p.reify()
    parts = []
    bbox = None
    cur = (0, 0)
    start = (0, 0)
    r = lambda pt: (int(round(pt.x)), int(round(pt.y)))

    def rel(*pts):
        vals = []
        for q in pts:
            vals += [q[0] - cur[0], q[1] - cur[1]]
        return nums(vals)

    for seg in p:
        if isinstance(seg, Move):
            e = r(seg.end)
            parts.append(("M" + nums(e)) if not parts else ("m" + rel(e)))
            cur = start = e
            pts = [seg.end]
        elif isinstance(seg, Close):
            parts.append("z")
            cur = start
            pts = []
        elif isinstance(seg, Line):
            e = r(seg.end)
            if e != cur:
                if e[1] == cur[1]:
                    parts.append("h" + nums([e[0] - cur[0]]))
                elif e[0] == cur[0]:
                    parts.append("v" + nums([e[1] - cur[1]]))
                else:
                    parts.append("l" + rel(e))
            cur = e
            pts = [seg.end]
        elif isinstance(seg, QuadraticBezier):
            c, e = r(seg.control), r(seg.end)
            parts.append("q" + rel(c, e))
            cur = e
            pts = [seg.control, seg.end]
        elif isinstance(seg, (CubicBezier, Arc)):
            curves = [seg] if isinstance(seg, CubicBezier) else seg.as_cubic_curves()
            pts = []
            for c in curves:
                c1, c2, e = r(c.control1), r(c.control2), r(c.end)
                if c1 == cur and c2 == e:
                    if e != cur:
                        parts.append("l" + rel(e))
                else:
                    parts.append("c" + rel(c1, c2, e))
                cur = e
                pts += [c.control1, c.control2, c.end]
        else:
            raise ValueError(type(seg))
        for pt in pts:
            if bbox is None:
                bbox = [pt.x, pt.y, pt.x, pt.y]
            else:
                bbox = [min(bbox[0], pt.x), min(bbox[1], pt.y), max(bbox[2], pt.x), max(bbox[3], pt.y)]
    # Merge runs of the same command letter (svg allows "l1 2 3 4").
    merged = []
    for part in parts:
        if merged and part[0] == merged[-1][0] and part[0] in "lhvcq":
            body = part[1:]
            merged[-1] += body if body.startswith("-") else " " + body
        else:
            merged.append(part)
    return "".join(merged), bbox


def convert(svg_text, min_size=1.2):
    root = ET.fromstring(svg_text)
    css = parse_css(root)
    gradients = gradient_colors(root)
    ids = {el.get("id"): el for el in root.iter() if el.get("id")}
    vb = [float(v) for v in re.split(r"[\s,]+", root.get("viewBox").strip())]
    VIEW[:] = vb
    scale = 1000.0 / vb[2]
    origin = Matrix.translate(-vb[0], -vb[1])
    ops = []

    def alpha_color(c, a):
        if c is None:
            return None
        if a >= 0.999:
            return c
        return "#%02x" % round(a * 255) + c[1:]

    def clip_ops(cid, m):
        cp = ids[cid]
        cm = Matrix(cp.get("transform") or "") * m
        ds = []
        for el in cp:
            walk_geom(el, cm, ds)
        if not ds:
            return None
        rule = "e" if own_style(cp, css).get("clip-rule") == "evenodd" else "n"
        return rule, "".join(ds)

    def walk_geom(el, m, out):
        t = tag(el)
        mm = Matrix(el.get("transform") or "") * m
        if t == "use":
            ref = ids[(el.get(XLINK) or el.get("href")).lstrip("#")]
            mm = Matrix.translate(float(el.get("x", 0)), float(el.get("y", 0))) * mm
            walk_geom(ref, mm, out)
        elif t == "g":
            for c in el:
                walk_geom(c, mm, out)
        else:
            d = shape_d(el)
            if d:
                out.append(emit_d(d, mm * origin, scale)[0])

    def walk(el, m, style, opacity):
        t = tag(el)
        if t in ("defs", "clipPath", "linearGradient", "radialGradient", "style", "title", "desc", "metadata", "text"):
            return
        own = own_style(el, css)
        if own.get("display") == "none":
            return
        st = dict(style)
        st.update({k: v for k, v in own.items() if k in INHERITED})
        op = opacity * float(own.get("opacity", 1))
        mm = Matrix(own.get("transform") or "") * m
        if t == "use":
            ref = ids[(el.get(XLINK) or el.get("href")).lstrip("#")]
            mm = Matrix.translate(float(el.get("x", 0)), float(el.get("y", 0))) * mm
            children = [ref]
        elif t in ("g", "svg"):
            children = list(el)
        else:
            children = None
        clip = None
        if own.get("clip-path") and own["clip-path"] != "none":
            clip = clip_ops(re.match(r"url\(#([^)]+)\)", own["clip-path"]).group(1), mm)
            if clip is None:
                return
            ops.append("[ " + clip[0] + " " + clip[1])
        if children is not None:
            for c in children:
                walk(c, mm, st, op)
        else:
            d = shape_d(el)
            if d:
                draw(d, mm, st, op)
        if clip is not None:
            ops.append("]")

    def draw(d, m, st, op):
        fill = alpha_color(color(st.get("fill", "#000000"), gradients), op * float(st.get("fill-opacity", 1)))
        stroke = alpha_color(color(st.get("stroke"), gradients), op * float(st.get("stroke-opacity", 1)))
        full = m * origin
        path_d, bbox = emit_d(d, full, scale)
        if bbox is None:
            return
        size = max(bbox[2] - bbox[0], bbox[3] - bbox[1])
        if fill:
            if size >= min_size:
                rule = "e" if st.get("fill-rule") == "evenodd" else "n"
                ops.append(f"F {fill} {rule} {path_d}")
        if stroke:
            w = float(re.sub(r"[a-z]+$", "", st.get("stroke-width", "1"))) * math.sqrt(abs(full.determinant)) * scale
            if w >= 0.3 and size + w >= min_size:
                cap = {"round": "r", "square": "s"}.get(st.get("stroke-linecap"), "b")
                join = {"round": "r", "bevel": "v"}.get(st.get("stroke-linejoin"), "m")
                ops.append(f"S {stroke} {fmt(w)} {cap}{join} {path_d}")

    walk(root, Matrix(), {}, 1.0)
    # Drop clips that ended up holding nothing.
    cleaned = []
    for o in ops:
        if o == "]" and cleaned and cleaned[-1].startswith("["):
            cleaned.pop()
        else:
            cleaned.append(o)
    return 1000, round(1000 * vb[3] / vb[2]), cleaned
