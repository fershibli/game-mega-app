"""Isometric pixel art by ray casting, for the farm's buildings (issue #111). Map space: a down-right (the farm's columns), b down-left (its
rows), h up, all in squares (a tile is 7 squares along a and b). Picture: x = a - b + B0,
y = Y0 + (a + b) / 2 - h. The ray through a picture square runs along (1, 1, 1) toward the viewer."""
import math

import numpy as np

EPS = 1e-9

class Convex:
    """A convex solid given by half-spaces n·p <= d; [paint] gives the character for a hit (point, normal)."""
    def __init__(self, planes, paint, edge=True, name=''):
        self.planes = [(np.array(n, float), float(d)) for n, d in planes]
        self.paint = paint
        self.edge = edge
        self.name = name

    def hit(self, o, v):
        t0, t1, n0 = -1e9, 1e9, None
        for n, d in self.planes:
            nv = n @ v
            no = n @ o
            if abs(nv) < EPS:
                if no > d + 1e-7:
                    return None
                continue
            t = (d - no) / nv
            if nv < 0:  # the ray enters the half-space here
                if t > t0:
                    t0, n0 = t, n
            else:
                if t < t1:
                    t1 = t
        if t0 > t1 or n0 is None:
            return None
        return t0, n0

def box(a0, b0, h0, a1, b1, h1, paint, **kw):
    return Convex([((1, 0, 0), a1), ((-1, 0, 0), -a0), ((0, 1, 0), b1), ((0, -1, 0), -b0), ((0, 0, 1), h1), ((0, 0, -1), -h0)], paint, **kw)

def plane_through(p, q, r, inside):
    """Half-space bounded by the plane through p, q, r that contains the point [inside]."""
    p, q, r, inside = map(lambda x: np.array(x, float), (p, q, r, inside))
    n = np.cross(q - p, r - p)
    n /= np.linalg.norm(n)
    d = n @ p
    if n @ inside > d:
        n, d = -n, -d
    return (tuple(n), d)

def prism_b(profile, b0, b1, paint, **kw):
    """A solid extruded along b from b0 to b1, with a convex cross-section [profile] of (a, h) points."""
    pts = [np.array(p, float) for p in profile]
    cx = sum(p[0] for p in pts) / len(pts); ch = sum(p[1] for p in pts) / len(pts)
    planes = [((0, 1, 0), b1), ((0, -1, 0), -b0)]
    for i in range(len(pts)):
        (a1, h1), (a2, h2) = pts[i], pts[(i + 1) % len(pts)]
        planes.append(plane_through((a1, 0, h1), (a2, 0, h2), (a1, 1, h1), (cx, 0.5, ch)))
    return Convex(planes, paint, **kw)

def prism_a(profile, a0, a1, paint, **kw):
    """A solid extruded along a from a0 to a1, with a convex cross-section [profile] of (b, h) points."""
    pts = [np.array(p, float) for p in profile]
    cx = sum(p[0] for p in pts) / len(pts); ch = sum(p[1] for p in pts) / len(pts)
    planes = [((1, 0, 0), a1), ((-1, 0, 0), -a0)]
    for i in range(len(pts)):
        (b1, h1), (b2, h2) = pts[i], pts[(i + 1) % len(pts)]
        planes.append(plane_through((0, b1, h1), (0, b2, h2), (1, b1, h1), (0.5, cx, ch)))
    return Convex(planes, paint, **kw)

def pyramid(a0, b0, a1, b1, h, top, paint, **kw):
    """A hip roof: the rectangle a0..a1 × b0..b1 at height h rising to the ridge [top] = (ta0, tb0, ta1, tb1, th)."""
    ta0, tb0, ta1, tb1, th = top
    c = ((a0 + a1) / 2, (b0 + b1) / 2, (h + th) / 2)
    planes = [((0, 0, -1), -h), ((0, 0, 1), th)]
    planes.append(plane_through((a0, b0, h), (a1, b0, h), (ta0, tb0, th), c))
    planes.append(plane_through((a1, b0, h), (a1, b1, h), (ta1, tb0, th), c))
    planes.append(plane_through((a1, b1, h), (a0, b1, h), (ta1, tb1, th), c))
    planes.append(plane_through((a0, b1, h), (a0, b0, h), (ta0, tb1, th), c))
    return Convex(planes, paint, **kw)

class Cylinder:
    """A vertical cylinder (axis along h) at (ca, cb) with radius [r] from h0 to h1."""
    def __init__(self, ca, cb, r, h0, h1, paint, edge=True, name=''):
        self.ca, self.cb, self.r, self.h0, self.h1 = ca, cb, r, h0, h1
        self.paint, self.edge, self.name = paint, edge, name

    def hit(self, o, v):
        # side: (oa + t va - ca)^2 + (ob + t vb - cb)^2 = r^2
        da, db = o[0] - self.ca, o[1] - self.cb
        A = v[0] ** 2 + v[1] ** 2
        Bq = 2 * (da * v[0] + db * v[1])
        C = da * da + db * db - self.r ** 2
        disc = Bq * Bq - 4 * A * C
        cands = []
        if disc >= 0:
            s = math.sqrt(disc)
            for t in ((-Bq - s) / (2 * A), (-Bq + s) / (2 * A)):
                p = o + t * v
                if self.h0 <= p[2] <= self.h1:
                    n = np.array([p[0] - self.ca, p[1] - self.cb, 0.0]) / self.r
                    if n @ v < 0:  # the side that faces the viewer
                        cands.append((t, n))
        # top cap
        if abs(v[2]) > EPS:
            t = (self.h1 - o[2]) / v[2]
            p = o + t * v
            if (p[0] - self.ca) ** 2 + (p[1] - self.cb) ** 2 <= self.r ** 2 and v[2] < 0:
                cands.append((t, np.array([0, 0, 1.0])))
        if not cands:
            return None
        return min(cands, key=lambda c: c[0])

class Cone:
    """A vertical cone (or frustum) at (ca, cb): radius r0 at h0 to r1 at h1."""
    def __init__(self, ca, cb, r0, h0, r1, h1, paint, edge=True, name=''):
        self.ca, self.cb, self.r0, self.h0, self.r1, self.h1 = ca, cb, r0, h0, r1, h1
        self.paint, self.edge, self.name = paint, edge, name

    def hit(self, o, v):
        k = (self.r1 - self.r0) / (self.h1 - self.h0)
        da0, db0 = o[0] - self.ca, o[1] - self.cb
        R0 = self.r0 + k * (o[2] - self.h0); K = k * v[2]
        A = v[0] ** 2 + v[1] ** 2 - K * K
        Bq = 2 * (da0 * v[0] + db0 * v[1] - R0 * K)
        C = da0 * da0 + db0 * db0 - R0 * R0
        cands = []
        roots = []
        if abs(A) < 1e-12:
            if abs(Bq) > 1e-12: roots = [-C / Bq]
        else:
            disc = Bq * Bq - 4 * A * C
            if disc >= 0:
                sq = math.sqrt(disc)
                roots = [(-Bq - sq) / (2 * A), (-Bq + sq) / (2 * A)]
        for t in roots:
            p = o + t * v
            if self.h0 <= p[2] <= self.h1 and R0 + K * t >= 0:
                da, db = p[0] - self.ca, p[1] - self.cb
                rr = math.hypot(da, db) or 1
                n = np.array([da / rr, db / rr, -k]); n /= np.linalg.norm(n)
                if n @ v < 0:
                    cands.append((t, n))
        if self.r1 > 0.05 and v[2] < 0:
            t = (self.h1 - o[2]) / v[2]
            p = o + t * v
            if (p[0] - self.ca) ** 2 + (p[1] - self.cb) ** 2 <= self.r1 ** 2:
                cands.append((t, np.array([0, 0, 1.0])))
        if not cands:
            return None
        return min(cands, key=lambda c: c[0])

class Sphere:
    def __init__(self, ca, cb, ch, r, paint, hmin=-1e9, edge=True, name=''):
        self.c = np.array([ca, cb, ch], float); self.r = r; self.hmin = hmin
        self.paint, self.edge, self.name = paint, edge, name

    def hit(self, o, v):
        d = o - self.c
        A = v @ v; Bq = 2 * d @ v; C = d @ d - self.r ** 2
        disc = Bq * Bq - 4 * A * C
        if disc < 0:
            return None
        s = math.sqrt(disc)
        for t in sorted(((-Bq - s) / (2 * A), (-Bq + s) / (2 * A))):
            p = o + t * v
            if p[2] >= self.hmin:
                n = (p - self.c) / self.r
                return t, n
        return None

# The sun stands at the upper right of the scene.
LIGHT = np.array([0.55, 0.25, 0.8])
LIGHT = LIGHT / np.linalg.norm(LIGHT)

def tone(chars, n):
    """One of [chars] (light to dark) for a surface with normal [n], lit from the upper right."""
    l = max(0.0, float(n @ LIGHT))
    i = int((1 - l) * len(chars))
    return chars[min(len(chars) - 1, max(0, i))]

def faces(top, right, left, slope_right=None, slope_left=None):
    """A paint that picks a color by which way the surface faces: up, right (+a) or left (+b)."""
    def paint(p, n):
        na, nb, nh = n
        if nh > 0.95:
            return top
        if nh > 0.2:
            return (slope_right or top) if na >= nb else (slope_left or top)
        return right if na >= nb else left
    return paint

def solid(ch):
    return lambda p, n: ch

class Scene:
    def __init__(self, A, B, H):
        """A footprint A squares along a and B along b; a picture A + B wide and H tall, whose bottom
        middle is the front corner (A, B) on the ground."""
        self.A, self.B, self.H, self.W = A, B, H, A + B
        self.Y0 = H - (A + B) / 2.0
        self.shapes = []

    def add(self, *s):
        self.shapes.extend(s)
        return self

    def proj(self, a, b, h):
        return a - b + self.B, self.Y0 + (a + b) / 2.0 - h

    def render(self, outline='o', inner_edges=True, edge_jump=2.5):
        W, H = self.W, self.H
        g = np.full((H, W), '.', dtype='<U1')
        depth = np.full((H, W), -1e9)
        owner = np.full((H, W), -1)
        v = np.array([-1.0, -1.0, -1.0])  # from the viewer into the scene
        for y in range(H):
            for x in range(W):
                X = x + 0.5 - self.B
                Yv = y + 0.5 - self.Y0
                # a point on the ray with h = 0: a - b = X, (a + b) / 2 = Yv
                a = Yv + X / 2.0; b = Yv - X / 2.0
                o = np.array([a + 100.0, b + 100.0, 100.0])  # start far toward the viewer
                best = None
                for k, s in enumerate(self.shapes):
                    r = s.hit(o, v)
                    if r is None:
                        continue
                    t, n = r
                    if best is None or t < best[0]:
                        best = (t, n, k)
                if best:
                    t, n, k = best
                    p = o + t * v
                    g[y, x] = self.shapes[k].paint(p, n)
                    depth[y, x] = p[0] + p[1] + p[2]
                    owner[y, x] = k
        if outline:
            out = g.copy()
            for y in range(H):
                for x in range(W):
                    if g[y, x] == '.':
                        # a square next to the picture becomes its outline (outside it, so thin parts survive)
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                            nx, ny = x + dx, y + dy
                            if 0 <= nx < W and 0 <= ny < H and g[ny, nx] != '.':
                                out[y, x] = outline
                                break
                        continue
                    if not inner_edges:
                        continue
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        nx, ny = x + dx, y + dy
                        if 0 <= nx < W and 0 <= ny < H and g[ny, nx] != '.' and owner[ny, nx] != owner[y, x] \
                                and self.shapes[owner[y, x]].edge and depth[y, x] - depth[ny, nx] > edge_jump:
                            out[y, x] = outline
                            break
            g = out
        self.grid = g
        return [''.join(r) for r in g]

def gable_a(a0, b0, a1, b1, h, rise, roof, wall, eave=1.0, ends=1.0, th=0.9, name='roof'):
    """A gable roof whose ridge runs along a: two thin slopes past the walls by [eave] and [ends], and the
    wall's triangle under them at each end."""
    m = (b0 + b1) / 2.0
    kl = rise / (m - b0); kr = rise / (b1 - m)
    out = []
    out.append(prism_a([(b0, h), (m, h + rise - th), (b1, h)], a0, a1, wall, name=name + '-gable'))
    out.append(prism_a([(m, h + rise), (b1 + eave, h - eave * kr), (b1 + eave, h - eave * kr - th), (m, h + rise - th * 1.2)], a0 - ends, a1 + ends, roof, name=name))
    out.append(prism_a([(b0 - eave, h - eave * kl), (m, h + rise), (m, h + rise - th * 1.2), (b0 - eave, h - eave * kl - th)], a0 - ends, a1 + ends, roof, name=name))
    return out

def gable_b(a0, b0, a1, b1, h, rise, roof, wall, eave=1.0, ends=1.0, th=0.9, name='roof'):
    """A gable roof whose ridge runs along b (its gable faces the left wall)."""
    m = (a0 + a1) / 2.0
    kl = rise / (m - a0); kr = rise / (a1 - m)
    out = []
    out.append(prism_b([(a0, h), (m, h + rise - th), (a1, h)], b0, b1, wall, name=name + '-gable'))
    out.append(prism_b([(m, h + rise), (a1 + eave, h - eave * kr), (a1 + eave, h - eave * kr - th), (m, h + rise - th * 1.2)], b0 - ends, b1 + ends, roof, name=name))
    out.append(prism_b([(a0 - eave, h - eave * kl), (m, h + rise), (m, h + rise - th * 1.2), (a0 - eave, h - eave * kl - th)], b0 - ends, b1 + ends, roof, name=name))
    return out

def gambrel_b(a0, b0, a1, b1, h, r1, r2, roof, wall, knee=0.25, eave=1.0, ends=1.0, th=0.9, name='roof'):
    """A barn roof (two slopes on each side) whose ridge runs along b, its gable on the left wall."""
    w = a1 - a0
    k1 = a0 + w * knee; k2 = a1 - w * knee; m = (a0 + a1) / 2.0
    out = [prism_b([(a0, h - th * 0.5), (k1, h + r1 - th), (m, h + r2 - th), (k2, h + r1 - th), (a1, h - th * 0.5)], b0, b1, wall, name=name + '-gable')]
    def slab(p, q):
        (pa, ph), (qa, qh) = p, q
        return prism_b([p, q, (qa, qh - th), (pa, ph - th)], b0 - ends, b1 + ends, roof, name=name)
    s1 = r1 / (k1 - a0)
    out.append(slab((a0 - eave, h - eave * s1), (k1, h + r1)))
    out.append(slab((k1, h + r1), (m, h + r2)))
    out.append(slab((m, h + r2), (k2, h + r1)))
    out.append(slab((k2, h + r1), (a1 + eave, h - eave * s1)))
    return out

def gambrel_a(a0, b0, a1, b1, h, r1, r2, roof, wall, knee=0.25, eave=1.0, ends=1.0, th=0.9, name='roof'):
    w = b1 - b0
    k1 = b0 + w * knee; k2 = b1 - w * knee; m = (b0 + b1) / 2.0
    out = [prism_a([(b0, h - th * 0.5), (k1, h + r1 - th), (m, h + r2 - th), (k2, h + r1 - th), (b1, h - th * 0.5)], a0, a1, wall, name=name + '-gable')]
    def slab(p, q):
        (pb, ph), (qb, qh) = p, q
        return prism_a([p, q, (qb, qh - th), (pb, ph - th)], a0 - ends, a1 + ends, roof, name=name)
    s1 = r1 / (k1 - b0)
    out.append(slab((b0 - eave, h - eave * s1), (k1, h + r1)))
    out.append(slab((k1, h + r1), (m, h + r2)))
    out.append(slab((m, h + r2), (k2, h + r1)))
    out.append(slab((k2, h + r1), (b1 + eave, h - eave * s1)))
    return out

def trim(rows):
    rows = list(rows)
    while rows and set(rows[0]) == {'.'}:
        rows.pop(0)
    return rows

def sheet(items, path, scale=6, bg=(170, 210, 150)):
    """A preview: pictures (rows, palette) side by side, their bottoms aligned, saved as a PNG (needs Pillow)."""
    from PIL import Image
    H = max(len(r) for r, _ in items) * scale
    W = sum(len(r[0]) * scale + 12 for r, _ in items)
    img = Image.new('RGB', (W, H), bg)
    px = img.load()
    x0 = 0
    for rows, pal in items:
        top = H - len(rows) * scale
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in '. ':
                    continue
                hx = pal[ch]
                c = (int(hx[0:2], 16), int(hx[2:4], 16), int(hx[4:6], 16))
                for i in range(scale):
                    for j in range(scale):
                        px[x0 + x * scale + i, top + y * scale + j] = c
        x0 += len(rows[0]) * scale + 12
    img.save(path)
