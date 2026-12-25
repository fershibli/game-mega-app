"""The farm's buildings in isometric pixel art (issue #111): the house, the barn and the mill on 3 x 3
tiles (21 squares a side) at levels 0 to 4, the oven on one tile and the farm supply store on 3 x 2. Running this file draws them
and writes app/src/main/java/.../games/farm/FarmBuildingPixels.kt; with --preview it also saves a
PNG of every picture in /tmp. Needs numpy (and Pillow for the preview)."""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from iso import *  # noqa: E402,F403

O = '3B2A20'
S = 21

def thin_l(s, b, a0, a1, h0, h1, ch, depth=0.2):
    s.add(box(a0, b, h0, a1, b + depth, h1, solid(ch), edge=False))

def thin_r(s, a, b0, b1, h0, h1, ch, depth=0.2):
    s.add(box(a, b0, h0, a + depth, b1, h1, solid(ch), edge=False))

def window_l(s, b, a0, a1, h0, h1, glass='g', frame='t', shutters=None):
    if shutters:
        thin_l(s, b, a0 - 1, a0, h0, h1, shutters, 0.3)
        thin_l(s, b, a1, a1 + 1, h0, h1, shutters, 0.3)
    thin_l(s, b, a0, a1, h0, h1, frame)
    thin_l(s, b + 0.2, a0 + 0.5, a1 - 0.5, h0 + 0.5, h1 - 0.5, glass)

def window_r(s, a, b0, b1, h0, h1, glass='g', frame='t', shutters=None):
    if shutters:
        thin_r(s, a, b0 - 1, b0, h0, h1, shutters, 0.3)
        thin_r(s, a, b1, b1 + 1, h0, h1, shutters, 0.3)
    thin_r(s, a, b0, b1, h0, h1, frame)
    thin_r(s, a + 0.2, b0 + 0.5, b1 - 0.5, h0 + 0.5, h1 - 0.5, glass)

def chimney(s, a0, b0, a1, b1, h0, h1, light='b', dark='B'):
    s.add(box(a0, b0, h0, a1, b1, h1, faces(light, light, dark), name='chimney'))
    s.add(box(a0 - 0.3, b0 - 0.3, h1 - 1, a1 + 0.3, b1 + 0.3, h1, faces(light, light, dark), name='chimney-cap'))

# ---------------------------------------------------------------- house
HOUSE_PAL = dict(o=O, w='FFF3D6', W='E3CFA6', v='CDB68C', r='D0604A', R='A8402E', d='7A5230', D='4A2E18',
                 g='A8D8F5', G='6FA8D6', s='4C7A4C', b='C0633F', B='8E3A2A', c='A3A3A3', C='7A7A7A',
                 t='FFFFFF', T='D8D8D8', n='6F93BD', N='4F6E94', y='F2C14E')
WALL = faces('w', 'w', 'W')
ROOF = faces('r', 'r', 'R', slope_right='r', slope_left='R')
SLATE = faces('n', 'n', 'N', slope_right='n', slope_left='N')
WHITE = faces('t', 't', 'T')

# The blocks of tiles each level of the house stands on (columns, rows): from the first upgrade it is a
# tile wider, to the left, keeping its front on the yard (issue #111: "ligeiramente maior"). It can't grow
# backward: a taller house there would reach the lake.
HOUSE_BLOCKS = [(3, 3), (4, 3), (4, 3), (4, 3), (4, 3)]

def spread(lo, hi, width, count):
    """[count] spans of [width] squares spread evenly between lo and hi."""
    if count == 1:
        m = (lo + hi) / 2
        return [(round(m - width / 2), round(m - width / 2) + width)]
    step = (hi - lo - width) / (count - 1)
    return [(round(lo + k * step), round(lo + k * step) + width) for k in range(count)]

def house(level):
    cols, rows = HOUSE_BLOCKS[level]
    A, B = cols * 7, rows * 7
    s = Scene(A, B, 100)
    a0, b0, a1, b1 = 3, 2, A - 4, B - 3
    roof = SLATE if level == 4 else ROOF
    two = level >= 2
    h = 12 if not two else 20
    rise = 7 if cols == 3 else 9
    m = (a0 + a1) / 2
    s.add(box(a0, b0, 0, a1, b1, h, WALL, name='walls'))
    thin_l(s, b1, a0, a1, 0, 1, 'v'); thin_r(s, a1, b0, b1, 0, 1, 'v')
    if two:
        thin_l(s, b1, a0, a1, 10, 11, 'W'); thin_r(s, a1, b0, b1, 10, 11, 'W')
    s.add(*gable_b(a0, b0, a1, b1, h, rise, roof, WALL, eave=1, ends=1))
    sh = 's' if level in (1, 2) else None
    glass = 'g' if level < 3 else 'G'
    # the door under the gable, facing the lane
    dm = round(m)
    thin_l(s, b1, dm - 2, dm + 2, 0, 8, 'T' if level >= 3 else 'd')
    thin_l(s, b1 + 0.2, dm - 1.5, dm + 1.5, 0, 7.5, 'd')
    thin_l(s, b1 + 0.4, dm + 0.5, dm + 1, 3.5, 4, 'y')
    if level in (1, 2):
        s.add(*gable_b(dm - 3, b1, dm + 3, b1 + 2.5, 8.5, 2.5, roof, WALL, eave=0.3, ends=0, th=0.7, name='awning'))
    if level >= 3:
        for x in (dm - 5, dm + 4):
            s.add(box(x, b1 + 1.5, 0, x + 1, b1 + 2.5, 10, WHITE, edge=False, name='column'))
        s.add(box(dm - 5.5, b1, 10, dm + 5.5, b1 + 3, 11, WHITE, name='beam'))
        s.add(*gable_b(dm - 5.5, b1, dm + 5.5, b1 + 3, 11, 3, roof, WHITE, eave=0.2, ends=0.2, th=0.7, name='pediment'))
    tall = level == 4
    floors = [(2, 8) if tall else (4, 8)] + ([(12, 18) if tall else (13, 17)] if two else [])
    # windows on the front, beside the door (two more on a wide house), and along the side
    front = [(a0 + 1, a0 + 3), (a1 - 3, a1 - 1)] + ([(a0 + 5, a0 + 7), (a1 - 7, a1 - 5)] if cols == 4 else [])
    side = spread(b0 + 2, b1 - 2, 3, 3 if rows == 3 else 4)
    for (z0, z1) in floors:
        for (x0, x1) in front:
            window_l(s, b1, x0, x1, z0, z1, glass, shutters=sh)
        for (y0, y1) in side:
            window_r(s, a1, y0, y1, z0, z1, glass, shutters=sh)
    if two:
        window_l(s, b1, dm - 2, dm + 2, 13 if not tall else 12, 17 if not tall else 18, glass, shutters=sh if level == 2 else None)
        window_l(s, b1, dm - 1, dm + 1, h + 1.5, h + 4, glass)
    else:
        window_l(s, b1, dm - 1, dm + 1, h + 1.5, h + 4.5, glass)
    if level == 0:
        chimney(s, a1 - 5, 5, a1 - 3, 7, h + 2, h + 9, 'c', 'C')
    elif level <= 2:
        chimney(s, a1 - 5, 5, a1 - 3, 7, h + 2, h + 9)
    else:
        chimney(s, m - 1, b0 + 2, m + 1, b0 + 4, h + rise - 3, h + rise + 1)
        chimney(s, m - 1, b1 - 4, m + 1, b1 - 2, h + rise - 3, h + rise + 1)
    if level == 4:
        mb = (b0 + b1) / 2
        top = h + rise - 2
        s.add(box(m - 1.5, mb - 1.5, top, m + 1.5, mb + 1.5, top + 5, WHITE, name='lantern'))
        thin_r(s, m + 1.5, mb - 0.5, mb + 0.5, top + 1, top + 4, 'G')
        thin_l(s, mb + 1.5, m - 0.5, m + 0.5, top + 1, top + 4, 'G')
        s.add(pyramid(m - 2, mb - 2, m + 2, mb + 2, top + 5, (m, mb, m, mb, top + 8), SLATE, name='lantern-roof'))
    return s

# ---------------------------------------------------------------- barn
BARN_PAL = dict(o=O, r='C24A36', R='8F3324', q='D85A43', Q='A13A29', x='9A5240', X='6E3528', p='C9CED3', P='979EA6',
                c='B0AA9E', C='847E72', t='FFFFFF', T='D8D8D8', d='7A5230', D='4A2E18', k='E8C66A', K='C9A13F')

def barn_door(s, b, a0, a1, h1, trim='t', fill='d', cross='T'):
    """A big barn door on a left wall (the face at b): a white frame with a white cross on brown boards."""
    thin_l(s, b, a0, a1, 0, h1, trim)
    thin_l(s, b + 0.2, a0 + 1, a1 - 1, 0, h1 - 1, fill)
    w = a1 - a0 - 2; hh = h1 - 1
    n = int(max(w, hh) * 2)
    for i in range(n + 1):
        t = i / n
        x = a0 + 1 + t * w
        for z in (t * hh, (1 - t) * hh):
            s.add(box(x - 0.45, b + 0.4, z - 0.45, x + 0.45, b + 0.6, z + 0.45, solid(cross), edge=False))

def side_door(s, a, b0, b1, h1, trim='t', fill='d'):
    thin_r(s, a, b0, b1, 0, h1, trim)
    thin_r(s, a + 0.2, b0 + 1, b1 - 1, 0, h1 - 1, fill)

# The blocks of tiles each level of the barn stands on (columns, rows): from the first upgrade it is a tile
# longer, backward (issue #111: size first, then paint, roof and doors; "esticar para trás, mais do que
# pros lados"). It can't grow further: its back corner would leave the screen on the right.
BARN_BLOCKS = [(3, 3), (3, 4), (3, 4), (3, 4), (3, 4)]

def barn(level):
    cols, rows = BARN_BLOCKS[level]
    A, B = cols * 7, rows * 7
    s = Scene(A, B, 110)
    a0, b0, a1, b1 = 3, 1, A - 3, B - 3
    w = a1 - a0
    new = level >= 2
    wall = faces('q', 'q', 'Q') if new else faces('r', 'r', 'R')
    metal = level >= 3
    roof = faces('p', 'p', 'P', slope_right='p', slope_left='P') if metal else faces('x', 'x', 'X', slope_right='x', slope_left='X')
    h = 10 if level == 0 else 13
    s.add(box(a0, b0, 0, a1, b1, h, wall, name='walls'))
    db = 0
    if new:
        s.add(box(a0 - 0.3, b0 - 0.3, 0, a1 + 0.3, b1 + 0.3, 2, faces('c', 'c', 'C'), name='base'))
        s.add(box(a1 - 0.7, b1 - 0.7, 2, a1 + 0.3, b1 + 0.3, h, WHITE, edge=False))
        s.add(box(a0, b1 - 0.7, 2, a0 + 1, b1 + 0.3, h, WHITE, edge=False))
        s.add(box(a1 - 0.7, b0, 2, a1 + 0.3, b0 + 1, h, WHITE, edge=False))
        db = 0.3
    s.add(*gambrel_b(a0, b0, a1, b1, h, round(w * 0.4), w * 0.63, roof, wall, knee=0.22, eave=1, ends=1))
    m = round((a0 + a1) / 2)
    barn_door(s, b1 + db, m - 3.5 if w % 2 else m - 3, m + 3.5 if w % 2 else m + 4, 9)
    if level >= 1:
        thin_l(s, b1, m - 1.5, m + 1.5, h + 1, h + 5, 't')
        thin_l(s, b1 + 0.2, m - 1, m + 1, h + 1.5, h + 4.5, 'D')
        thin_l(s, b1 + 0.4, m - 1, m + 1, h + 1.5, h + 2.5, 'k')
    windows = spread(b0 + 3, b1 - 3, 2, 2 if rows == 3 else 3 if rows == 4 else 4)
    if level >= 4:
        barn_door(s, b1 + db, a0 + 0.5, a0 + 4.5, 7)
        barn_door(s, b1 + db, a1 - 4.5, a1 - 0.5, 7)
        mb = round((b0 + b1) / 2)
        side_door(s, a1 + db, mb - 3, mb + 3, 8)
        windows = [windows[0], windows[-1]]
    for (y0, y1) in windows:
        thin_r(s, a1 + db, y0, y1, 5, 8, 't')
        thin_r(s, a1 + db + 0.2, y0 + 0.5, y1 - 0.5, 5.5, 7.5, 'D')
    if metal:
        top = h + w * 0.63 - 1.5
        vents = [(b0 + b1) / 2] if rows < 5 else [b0 + (b1 - b0) * 0.3, b0 + (b1 - b0) * 0.7]
        mm = (a0 + a1) / 2
        for mb in vents:
            s.add(box(mm - 1.5, mb - 1.5, top, mm + 1.5, mb + 1.5, top + 4, WHITE, name='vent'))
            thin_r(s, mm + 1.5, mb - 1, mb + 1, top + 1, top + 3, 'P')
            thin_l(s, mb + 1.5, mm - 1, mm + 1, top + 1, top + 3, 'P')
            s.add(pyramid(mm - 2.2, mb - 2.2, mm + 2.2, mb + 2.2, top + 4, (mm, mb, mm, mb, top + 7), faces('p', 'p', 'P', slope_right='p', slope_left='P'), name='vent-roof'))
    return s

# ---------------------------------------------------------------- mill
MILL_PAL = dict(o=O, w='EAD9B5', W='C9B58A', V='A8936A', b='C0633F', B='8E3A2A', u='F4F4F0', U='CFCFC8', z='A9ABAD', Z='7E8184',
                k='B5AFA6', K='8C877E', g='A8D8F5', G='5F8FBF', r='5B7FA6', R='466385', d='6E3A26', t='7A5230', T='5A3A20',
                c='E8CF8A', C='C9A95E', m='C8CDD2', M='8E959C', s='D6D2C8', S='A9A398', y='F2C14E')

def curved(chars):
    """A paint for round things: a band of [chars] (light to dark) by how much the surface faces the light."""
    def paint(p, n):
        if n[2] > 0.95:
            return chars[0]
        return tone(chars, n)
    return paint

def mill(level, frame):
    s = Scene(S, S, 90)
    ca = cb = 10.5
    # the tower: stone, then white, brick, and concrete with glass bands
    tower = [('w', 'W', 'V'), ('w', 'W', 'V'), ('u', 'U', 'z'), ('b', 'b', 'B'), ('k', 'K', 'Z')][level]
    cap = [('r', 'R'), ('r', 'R'), ('z', 'Z'), ('r', 'R'), ('m', 'M')][level]
    top = 22 if level < 4 else 24
    def tower_paint(p, n):
        if level == 4 and int(p[2]) % 6 in (3, 4) and p[2] > 5:
            return tone(('g', 'G', 'G'), n)
        if level == 3 and (int(p[2]) % 3 == 0) and n[2] < 0.5:
            return tone(('B', 'B', 'B'), n) if int(p[2] / 3) % 2 == 0 else tone(tower, n)
        return tone(tower, n)
    s.add(Cone(ca, cb, 6.0, 0, 4.6, top, tower_paint, name='tower'))
    s.add(Cone(ca, cb, 5.4, top, 0.2, top + 6, lambda p, n: tone(cap + (cap[1],), n), name='cap'))
    # the door and a window, facing the lane (toward +b, a little to the front)
    door_n = np.array([0.35, 0.94, 0])
    def opening(p, n, z0, z1, half):
        return z0 <= p[2] <= z1 and abs(n[0] * door_n[1] - n[1] * door_n[0]) < half and n @ door_n > 0
    base = s.shapes[0].paint
    def tower_with_door(p, n):
        if opening(p, n, 0, 6, 0.18):
            return 'd'
        if opening(p, n, 10, 13, 0.12) or opening(p, n, 16, 18.5, 0.1):
            return 'G' if level < 4 else 'g'
        return base(p, n)
    s.shapes[0].paint = tower_with_door
    # outbuildings
    if level >= 1:
        sa0, sb0, sa1, sb1 = 15, 8, 20, 14
        walls = faces('w', 'w', 'W') if level == 1 else faces('u', 'u', 'U') if level == 2 else faces('s', 's', 'S')
        roofp = faces('r', 'r', 'R', slope_right='r', slope_left='R') if level != 2 else faces('z', 'z', 'Z', slope_right='z', slope_left='Z')
        s.add(box(sa0, sb0, 0, sa1, sb1, 6, walls, name='shed'))
        s.add(*gable_b(sa0, sb0, sa1, sb1, 6, 3, roofp, walls, eave=0.6, ends=0.6, th=0.7, name='shed-roof'))
        thin_l(s, sb1, 16.5, 18.5, 0, 4, 'd')
        thin_r(s, sa1, 10, 12, 2, 4, 'G' if level < 4 else 'g')
        if level == 2:
            s.add(box(18, 9, 6, 19, 10, 11, faces('b', 'b', 'B'), name='flue'))
    if level >= 3:
        # silos: round, with a domed top
        silos = [(17.0, 5.0)] if level == 3 else [(17.0, 5.0), (12.0, 2.8)]
        for (sa, sb) in silos:
            col = ('m', 'M', 'M') if level == 4 else ('s', 'S', 'S')
            s.add(Cylinder(sa, sb, 2.4, 0, 14, curved(col), name='silo'))
            s.add(Sphere(sa, sb, 14, 2.4, curved(('m', 'M', 'M')), hmin=14, name='silo-top'))
    # the sails, in the plane facing the lane, turning a quarter of a circle over the frames
    hb = cb + 5.6
    hh = top - 1
    ha = ca
    cloth = ('c', 'C') if level < 2 else ('m', 'M')
    spar = 't' if level < 2 else 'Z'
    ang0 = math.radians(frame * 90 / 4 + 15)
    L = 11.5
    for k in range(4):
        ang = ang0 + k * math.pi / 2
        ux, uz = math.cos(ang), math.sin(ang)
        vx, vz = -uz, ux
        # the spar
        pts = [(ha + ux * r + vx * w, hh + uz * r + vz * w) for (r, w) in ((0, -0.45), (L, -0.45), (L, 0.45), (0, 0.45))]
        s.add(prism_b_poly(pts, hb, hb + 0.4, solid(spar)))
        # the sail beside it
        pts = [(ha + ux * r + vx * w, hh + uz * r + vz * w) for (r, w) in ((2.5, 0.6), (L, 0.6), (L, 3.4), (2.5, 3.4))]
        s.add(prism_b_poly(pts, hb - 0.1, hb + 0.3, lambda p, n, ux=ux, uz=uz: cloth[0] if (int(((p[0] - ha) * ux + (p[2] - hh) * uz) * 0.75) % 2 == 0) else cloth[1]))
    # the hub
    s.add(box(ha - 0.8, hb, hh - 0.8, ha + 0.8, hb + 0.8, hh + 0.8, solid('T'), edge=False))
    return s

def prism_b_poly(pts, b0, b1, paint):
    """A flat piece in the plane of constant b (from b0 to b1), with a convex outline of (a, h) points."""
    return prism_b(pts, b0, b1, paint, edge=False)

# ---------------------------------------------------------------- oven (one tile)
OVEN_PAL = dict(o=O, l='E3A36B', c='C9773F', C='9E5A2C', k='2A1A12', b='B8AC98', B='8C8170', f='F7C948', F='E0602A', w='6B4220')

def oven(fire=None):
    """The clay oven on a stone base; [fire] is None (cold) or 0 / 1 (the two flames)."""
    s = Scene(7, 7, 30)
    s.add(box(1, 1, 0, 6, 6, 1.5, faces('b', 'b', 'B'), name='base'))
    mouth = np.array([0.6, 0.8, 0.0]); mouth /= np.linalg.norm(mouth)
    def dome(p, n):
        side = n[0] * mouth[1] - n[1] * mouth[0]
        if p[2] < 4.4 and n @ mouth > 0.55 and abs(side) < 0.42:
            if fire is None:
                return 'k'
            z = p[2] - 1.5
            if z < 0.8:
                return 'w' if abs(side) > 0.2 else 'F'
            if z < 1.6:
                return 'F' if (abs(side) < 0.25) ^ (fire == 1 and side > 0) else 'f'
            return 'f' if abs(side) < 0.15 + 0.1 * fire else 'k'
        return tone(('l', 'c', 'C', 'C'), n)
    s.add(Sphere(3.5, 3.5, 1.5, 3.2, dome, hmin=1.5, name='dome'))
    return s

# ---------------------------------------------------------------- the orders' vehicles and the mailbox (one tile each)
TRUCK_PAL = dict(o=O, w='B9824F', W='8E5F36', k='6B4A2B', K='4A3220', f='E8873A', F='B8642A', c='F3E3C3', C='CDB98F',
                 b='4F86C6', B='35609A', r='D04A3A', R='9C3328', u='F2F2EE', U='C9C9C2', g='4F9A5A', G='37703F',
                 y='E8C44A', Y='B8962E', q='A8D8F5', Q='6FA8D6', t='4A4A4A', T='2A2A2A', m='C8CDD2', M='8E959C',
                 n='5B7FA6', N='466385', s='E04A3A')

def wheel(s, a0, a1, cb, ch, r, tire=('t', 'T'), hub='m'):
    """A wheel in the plane of constant a (the vehicles point along b, toward the lane)."""
    pts = [(cb + r * math.cos(k * math.pi / 4 + math.pi / 8), ch + r * math.sin(k * math.pi / 4 + math.pi / 8)) for k in range(8)]
    s.add(prism_a(pts, a0, a1, faces(tire[0], tire[0], tire[1]), edge=False, name='wheel'))
    if hub:
        h = r * 0.45
        pts = [(cb + h * math.cos(k * math.pi / 2 + math.pi / 4), ch + h * math.sin(k * math.pi / 2 + math.pi / 4)) for k in range(4)]
        s.add(prism_a(pts, a1, a1 + 0.1, solid(hub), edge=False))

# A vehicle stands on a 1 x 2 block (7 squares across, 14 along b), its nose toward the lane (+b).
VA0, VA1 = 1.0, 6.0

def wheels(s, centers, r, tire=('t', 'T'), hub='m'):
    for cb in centers:
        wheel(s, VA1, VA1 + 0.5, cb, r, r, tire, hub)
        wheel(s, VA0 - 0.5, VA0, cb, r, r, tire, None)

def cart():
    """The old farm cart: an open wooden box full of hay on two big wheels, its shafts toward the lane."""
    s = Scene(7, 14, 40)
    paint = faces('w', 'w', 'W')
    s.add(box(VA0, 1.5, 2.2, VA1, 9.5, 2.8, paint, name='floor'))
    for (a0, b0, a1, b1) in ((VA0, 1.5, VA1, 2.1), (VA0, 8.9, VA1, 9.5), (VA0, 1.5, VA0 + 0.6, 9.5), (VA1 - 0.6, 1.5, VA1, 9.5)):
        s.add(box(a0, b0, 2.8, a1, b1, 5.0, paint, name='side'))
    s.add(box(VA0 + 0.6, 2.1, 2.8, VA1 - 0.6, 8.9, 5.4, faces('y', 'y', 'Y'), edge=False, name='hay'))
    s.add(box(VA0 + 1.2, 3.0, 5.4, VA1 - 1.2, 7.6, 6.2, faces('y', 'y', 'Y'), edge=False, name='hay'))
    for a in (VA0 + 0.8, VA1 - 1.4):
        s.add(box(a, 9.5, 2.4, a + 0.6, 13.5, 3.0, solid('K'), edge=False, name='shaft'))
    wheels(s, [5.5], 2.4, tire=('k', 'K'), hub='K')
    return s

def pickup(body, trim='m', glass=('q', 'Q')):
    """A pickup truck with an open bed: [body] is (light, dark)."""
    s = Scene(7, 14, 40)
    paint = faces(body[0], body[0], body[1])
    s.add(box(VA0, 0.6, 1.3, VA1, 13.2, 2.2, faces(trim, trim, 'M'), name='chassis'))
    s.add(box(VA0, 0.6, 2.2, VA1, 7.2, 2.8, paint, name='bed'))
    for (a0, b0, a1, b1) in ((VA0, 0.6, VA1, 1.2), (VA0, 0.6, VA0 + 0.6, 7.2), (VA1 - 0.6, 0.6, VA1, 7.2)):
        s.add(box(a0, b0, 2.8, a1, b1, 4.6, paint, name='bedside'))
    s.add(box(VA0, 7.2, 2.2, VA1, 10.4, 7.0, paint, name='cab'))
    s.add(box(VA0, 10.4, 2.2, VA1, 13.4, 4.4, paint, name='hood'))
    s.add(box(VA0 + 0.6, 10.4, 4.6, VA1 - 0.6, 10.6, 6.6, solid(glass[1]), edge=False))
    s.add(box(VA1, 7.8, 4.6, VA1 + 0.2, 10.0, 6.6, solid(glass[0]), edge=False))
    s.add(box(VA0, 13.4, 1.4, VA1, 13.6, 2.2, solid(trim), edge=False))
    s.add(box(VA0 + 0.4, 13.4, 3.0, VA0 + 1.4, 13.6, 3.8, solid('y'), edge=False))
    s.add(box(VA1 - 1.4, 13.4, 3.0, VA1 - 0.4, 13.6, 3.8, solid('y'), edge=False))
    wheels(s, [3.0, 11.2], 1.5)
    return s

def road_truck(cab, cargo=('u', 'U'), stripe=None, glass=('q', 'Q')):
    """A road truck: a cab over the engine and a tall box behind it."""
    s = Scene(7, 14, 40)
    s.add(box(VA0, 0.4, 1.3, VA1, 13.4, 2.1, faces('m', 'm', 'M'), name='chassis'))
    s.add(box(VA0 - 0.2, 0.4, 2.1, VA1 + 0.2, 9.4, 9.0, faces(cargo[0], cargo[0], cargo[1]), name='cargo'))
    if stripe:
        s.add(box(VA1 + 0.2, 1.0, 5.0, VA1 + 0.4, 8.8, 6.2, solid(stripe), edge=False))
    s.add(box(VA0, 9.8, 2.1, VA1, 13.4, 8.0, faces(cab[0], cab[0], cab[1]), name='cab'))
    s.add(box(VA0 + 0.5, 13.4, 5.2, VA1 - 0.5, 13.6, 7.4, solid(glass[1]), edge=False))
    s.add(box(VA1, 10.4, 5.2, VA1 + 0.2, 12.6, 7.4, solid(glass[0]), edge=False))
    s.add(box(VA0, 13.4, 1.4, VA1, 13.6, 2.4, solid('M'), edge=False))
    s.add(box(VA0 + 0.4, 13.4, 3.0, VA0 + 1.4, 13.6, 3.8, solid('y'), edge=False))
    s.add(box(VA1 - 1.4, 13.4, 3.0, VA1 - 0.4, 13.6, 3.8, solid('y'), edge=False))
    wheels(s, [2.4, 5.4, 11.6], 1.4)
    return s

def mailbox():
    """The mailbox by the lane, next to the truck: a box on a post, its little flag up."""
    s = Scene(7, 7, 30)
    s.add(box(3.1, 3.1, 0, 3.9, 3.9, 4.2, faces('w', 'w', 'W'), name='post'))
    s.add(box(2.4, 1.8, 4.2, 4.6, 5.4, 5.6, faces('n', 'n', 'N'), name='box'))
    s.add(prism_b([(2.4, 5.6), (3.5, 6.4), (4.6, 5.6)], 1.8, 5.4, faces('n', 'n', 'N', slope_right='n', slope_left='N'), name='lid'))
    s.add(box(2.6, 5.4, 4.4, 4.4, 5.6, 5.9, solid('N'), edge=False))
    s.add(box(4.6, 2.4, 5.0, 4.8, 2.8, 7.4, solid('s'), edge=False, name='flag'))
    s.add(box(4.6, 2.8, 6.4, 4.8, 4.0, 7.4, solid('s'), edge=False, name='flag'))
    return s

def fleets():
    """The vehicles of each level, one per tile: a cart, a pickup of the seventies, a modern pickup, then two and
    three road trucks of different colors."""
    cart0 = cart()
    old = pickup(('f', 'F'), trim='c')
    new = pickup(('b', 'B'))
    red = road_truck(('r', 'R'), stripe='r')
    green = road_truck(('g', 'G'), stripe='g')
    yellow = road_truck(('y', 'Y'), cargo=('m', 'M'), stripe='y')
    return [[cart0], [old], [new], [red, green], [red, green, yellow]]

# ---------------------------------------------------------------- the farm supply store (three by two tiles)
# Two looks were drawn: the small-town farm supply store (shop) and a Japanese convenience store (konbini).
# SHOP_LOOK says which one goes into the app; both are saved in the preview.
SHOP_PAL = dict(o=O, w='FBF3E0', W='E2D6B8', b='4FB3A0', B='3A8C7C', r='D9503F', R='A83A2C', t='FFFFFF', T='D8D8D8',
                c='D2774A', C='A65532', D='3A2418', g='3E8E41', G='2B6A2F', y='F7D348', k='EFE3C0', K='C7B488',
                h='8A5A32', m='B8BEC4', M='7E858C', Q='6FA8D6', f='7BAF4A')

def shop():
    """A small-town farm supply store on 3 x 2 tiles: a cream false front with a sea-green band at the bottom
    and a green sign, a clay tile roof behind it, two wide open doors under a red and white striped awning,
    sacks of feed and a rack of seedlings on the sidewalk, and a hoe and a rake leaning by the door."""
    s = Scene(21, 14, 70)
    a0, b0, a1, b1 = 2.0, 1.5, 19.5, 9.5
    h = 7
    wall = faces('w', 'w', 'W')
    s.add(box(a0, b0, 0, a1, b1, h, wall, name='walls'))
    thin_r(s, a1, b0, b1, 0, 2, 'B')
    s.add(*gable_a(a0, b0, a1, b1, h, 3, faces('c', 'c', 'C', slope_right='c', slope_left='C'), wall, eave=0.6, ends=0.4, th=0.6))
    f = b1 + 0.4
    top = h + 4.5
    s.add(box(a0 - 0.6, b1, 0, a1 + 0.6, f, top, wall, name='front'))
    thin_l(s, f, a0 - 0.6, a1 + 0.6, 0, 2, 'B')
    s.add(box(a0 - 0.8, b1 - 0.2, top, a1 + 0.8, f + 0.3, top + 0.8, faces('b', 'b', 'B'), name='cornice'))
    # the upper part of the front painted green as the sign, with a yellow sprout and a white line of letters
    thin_l(s, f, a0 - 0.6, a1 + 0.6, h + 0.4, top, 'g')
    thin_l(s, f + 0.2, a0 + 1.6, a0 + 3.4, h + 1.0, h + 3.6, 'y')
    thin_l(s, f + 0.2, a0 + 5.0, a1 - 2.0, h + 1.8, h + 2.8, 't')
    # two wide open doors, dark inside, their steel shutters rolled up at the top
    doors = ((a0 + 1.2, a0 + 6.8), (a0 + 9.0, a0 + 14.6))
    for (d0, d1) in doors:
        thin_l(s, f, d0 - 0.5, d1 + 0.5, 0, 6.0, 'M')
        thin_l(s, f + 0.2, d0, d1, 0, 5.0, 'D')
        thin_l(s, f + 0.2, d0, d1, 5.0, 5.8, 'm')
    # sacks of feed on the sidewalk by the second door, a rack of seedlings by the first, and two tools
    sack = faces('k', 'k', 'K')
    for (sa, sb, z) in ((a0 + 15.4, f + 0.6, 0), (a0 + 16.8, f + 0.6, 0), (a0 + 16.1, f + 0.6, 1.4), (a0 + 15.4, f + 2.2, 0)):
        s.add(box(sa, sb, z, sa + 1.3, sb + 1.4, z + 1.4, sack, name='sack'))
    s.add(box(a0 + 1.6, f + 0.5, 0, a0 + 5.6, f + 2.0, 1.2, faces('h', 'h', 'h'), name='rack'))
    s.add(box(a0 + 1.8, f + 0.7, 1.2, a0 + 5.4, f + 1.8, 2.2, lambda p, n: 'f' if int(p[0]) % 2 else 'G', edge=False, name='seedlings'))
    for (ta, head) in ((a0 + 7.4, 'm'), (a0 + 8.2, 'M')):
        s.add(box(ta, f + 0.4, 0.0, ta + 0.4, f + 0.8, 4.4, solid('h'), edge=False, name='handle'))
        s.add(box(ta - 0.4, f + 0.4, 4.4, ta + 0.8, f + 0.8, 5.0, solid(head), edge=False, name='tool'))
    thin_r(s, a1, 3.5, 6.5, 2.5, 5.0, 't')
    thin_r(s, a1 + 0.2, 4.0, 6.0, 3.0, 4.5, 'Q')
    return s

KONBINI_PAL = dict(o=O, w='FFFFFF', W='DCDCDC', s='2BA6A0', S='1F7F7A', y='F5C842', Y='C99E28', q='BFE6F7', Q='86C2DE',
                   p='E0605A', g='5FB35A', u='F2A93B', m='B8BEC4', M='7E858C', r='D9503F', R='A83A2C')

def konbini():
    """A Japanese convenience store (konbini), original, on 3 x 2 tiles: a white box with a flat roof, a teal
    and yellow band along the top, a wide glass front with the lit shelves inside, a glass door, and a red
    vending machine against the side."""
    s = Scene(21, 14, 70)
    a0, b0, a1, b1 = 2.0, 1.5, 18.5, 10.0
    h = 9
    wall = faces('w', 'w', 'W')
    s.add(box(a0, b0, 0, a1, b1, h, wall, name='walls'))
    s.add(box(a0 - 0.3, b0 - 0.3, h, a1 + 0.3, b1 + 0.3, h + 0.8, faces('W', 'W', 'm'), name='roof-edge'))
    s.add(box(a0 - 0.1, b0 - 0.1, h - 3.0, a1 + 0.1, b1 + 0.1, h - 1.2, faces('s', 's', 'S'), edge=False, name='band'))
    s.add(box(a0 - 0.15, b0 - 0.15, h - 1.2, a1 + 0.15, b1 + 0.15, h - 0.2, faces('y', 'y', 'Y'), edge=False, name='band2'))
    thin_l(s, b1 + 0.1, a0 + 0.6, a1 - 0.6, 0.3, h - 3.2, 'M')
    def glass(p, n):
        z = p[2]
        if 1.6 < z < 2.0 or 3.4 < z < 3.8:
            return 'm'
        if 1.0 < z < 1.6 or 2.0 < z < 3.4:
            return 'pgu'[int(p[0]) % 3] if int(p[0] * 2) % 2 == 0 else 'q'
        return 'q'
    s.add(box(a0 + 1.0, b1 + 0.3, 0.6, a1 - 5.0, b1 + 0.5, h - 3.6, glass, edge=False, name='window'))
    s.add(box(a1 - 4.4, b1 + 0.3, 0.0, a1 - 1.0, b1 + 0.5, h - 3.6, faces('Q', 'Q', 'Q'), edge=False, name='door'))
    s.add(box(a1 + 0.1, b1 - 2.8, 0, a1 + 1.4, b1 - 0.6, 4.8, faces('r', 'r', 'R'), name='vending'))
    thin_r(s, a1 + 1.4, b1 - 2.5, b1 - 0.9, 2.6, 4.2, 'q')
    return s

SHOP_LOOK = 'shop'

# ---------------------------------------------------------------- output

def pad_top(rows, height):
    w = len(rows[0])
    return ['.' * w] * (height - len(rows)) + rows

def build():
    out = {}
    hs = [trim(house(l).render()) for l in range(5)]
    bs = [trim(barn(l).render()) for l in range(5)]
    ms = [[trim(mill(l, f).render()) for f in range(4)] for l in range(5)]
    ov = [trim(oven(None).render()), trim(oven(0).render()), trim(oven(1).render())]
    def mono(seq):
        res, best = [], 0
        for r in seq:
            best = max(best, r if isinstance(r, int) else len(r)); res.append(best)
        return res
    hh = mono(hs); out['houses'] = [pad_top(r, h) for r, h in zip(hs, hh)]
    bh = mono(bs); out['barns'] = [pad_top(r, h) for r, h in zip(bs, bh)]
    lv = mono([max(len(f) for f in fr) for fr in ms])
    out['mills'] = [[pad_top(f, h) for f in fr] for fr, h in zip(ms, lv)]
    oh = max(len(r) for r in ov)
    out['oven'] = [pad_top(r, oh) for r in ov]
    made = {}
    def render(v):
        if id(v) not in made:
            made[id(v)] = trim(v.render())
        return made[id(v)]
    fl = [[render(v) for v in level] for level in fleets()]
    th = max(len(r) for level in fl for r in level)
    out['fleets'] = [[pad_top(r, th) for r in level] for level in fl]
    mb = trim(mailbox().render())
    out['mailbox'] = mb
    out['shop'] = trim((konbini if SHOP_LOOK == 'konbini' else shop)().render())
    out['konbini'] = trim(konbini().render())
    out['farm_store'] = trim(shop().render())
    return out

def art(rows, pal, indent):
    used = sorted({ch for r in rows for ch in r if ch not in '. '}, key=lambda c: (c != 'o', c))
    p = ' '.join('%s=%s' % (c, pal[c]) for c in used)
    pad = ' ' * indent
    lines = [pad + 'pixelArt(', pad + '    "%s",' % p]
    lines += [pad + '    "%s",' % r for r in rows]
    lines.append(pad + ')')
    return '\n'.join(lines)

def write(d, path):
    out = []
    out.append('package io.github.fershibli.megagames.games.farm')
    out.append('')
    out.append('import io.github.fershibli.megagames.ui.art.PixelArt')
    out.append('import io.github.fershibli.megagames.ui.art.pixelArt')
    out.append('')
    out.append('/*')
    out.append(' * The buildings of the farm in isometric pixel art (issue #111): the house, the barn and the mill')
    out.append(' * at each level of their upgrades, the wood-fired oven and the farm supply store. Each picture stands on its block')
    out.append(' * of tiles ([FarmMap.houseAreas] and [FarmMap.barnAreas] at its level, [FarmMap.MILL], [FarmMap.OVEN], [FarmMap.SHOP]): it is exactly as wide')
    out.append(' * as the block\'s diamond, and its bottom middle is the diamond\'s front corner (see [FarmThing.isoFoot]).')
    out.append(' *')
    out.append(' * Generated by scripts/farm_iso/buildings.py, which draws them from boxes, roofs and round shapes')
    out.append(' * seen from the farm\'s angle. Change the drawing there and run it again rather than editing here.')
    out.append(' */')
    out.append('object FarmBuildingPixels {')
    def lst(name, doc, items, pal):
        out.append('    /** %s */' % doc)
        out.append('    val %s: List<PixelArt> = listOf(' % name)
        for r in items:
            out.append(art(r, pal, 8) + ',')
        out.append('    )')
        out.append('')
    lst('houses', 'The house at levels 0 to 4, a tile wider from level 1: a cottage, then shutters and a little roof over the door, a second floor, a colonial front with columns, and a manor with a slate roof and a lantern.', d['houses'], HOUSE_PAL)
    lst('barns', 'The barn at levels 0 to 4, a tile longer from level 1: the old one, then longer and taller with a hay window, new paint with white boards and a stone base, a metal roof with a vent, and more doors.', d['barns'], BARN_PAL)
    out.append('    /** The mill at levels 0 to 4 (stone, with a shed, white with metal sails, brick with a silo, concrete with two silos), each in four turns of its sails. */')
    out.append('    val mills: List<List<PixelArt>> = listOf(')
    for frames in d['mills']:
        out.append('        listOf(')
        for r in frames:
            out.append(art(r, MILL_PAL, 12) + ',')
        out.append('        ),')
    out.append('    )')
    out.append('')
    out.append('    /** The oven: cold, then baking with its fire in two flames that take turns. */')
    out.append('    val oven: PixelArt =')
    out.append(art(d['oven'][0], OVEN_PAL, 8))
    out.append('')
    out.append('    val ovenBaking: List<PixelArt> = listOf(')
    for r in d['oven'][1:]:
        out.append(art(r, OVEN_PAL, 8) + ',')
    out.append('    )')
    out.append('')
    out.append('    /**')
    out.append('     * The vehicles of the orders at levels 0 to 4, one per tile: a cart, a pickup of the seventies, a')
    out.append('     * modern pickup, then two and three road trucks. All are the same size, so a tile always fits one.')
    out.append('     */')
    out.append('    val fleets: List<List<PixelArt>> = listOf(')
    pictures = {}
    for level in d['fleets']:
        out.append('        listOf(')
        for r in level:
            out.append(art(r, TRUCK_PAL, 12) + ',')
        out.append('        ),')
    out.append('    )')
    out.append('')
    out.append('    /** The mailbox next to the truck, by the lane. */')
    out.append('    val mailbox: PixelArt =')
    out.append(art(d['mailbox'], TRUCK_PAL, 8))
    out.append('')
    out.append('    /** The farm supply store behind the barn: a green sign over two open doors, a clay tile roof, sacks of feed and seedlings outside. */')
    out.append('    val shop: PixelArt =')
    out.append(art(d['shop'], KONBINI_PAL if SHOP_LOOK == 'konbini' else SHOP_PAL, 8))
    out.append('}')
    open(path, 'w').write('\n'.join(out) + '\n')


KOTLIN = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'app', 'src', 'main', 'java', 'io', 'github',
                      'fershibli', 'megagames', 'games', 'farm', 'FarmBuildingPixels.kt')

if __name__ == '__main__':
    pictures = build()
    write(pictures, os.path.normpath(KOTLIN))
    if '--preview' in sys.argv:
        sheet([(r, HOUSE_PAL) for r in pictures['houses']], '/tmp/farm_houses.png')
        sheet([(r, BARN_PAL) for r in pictures['barns']], '/tmp/farm_barns.png')
        sheet([(r, MILL_PAL) for fr in pictures['mills'] for r in fr], '/tmp/farm_mills.png', scale=3)
        sheet([(r, OVEN_PAL) for r in pictures['oven']], '/tmp/farm_oven.png', scale=10)
        sheet([(r, TRUCK_PAL) for lv in pictures['fleets'] for r in lv] + [(pictures['mailbox'], TRUCK_PAL)], '/tmp/farm_trucks.png', scale=10)
        sheet([(pictures['farm_store'], SHOP_PAL), (pictures['konbini'], KONBINI_PAL)], '/tmp/farm_shop.png', scale=10)
