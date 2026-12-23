"""Creature definitions for CONTAINMENT PROTOCOL (BIO-01..BIO-09 + parasite)."""
from .core import *

# ------------------------------------------------------------------ materials
mat('pale',        (196, 190, 182), var=.05, blotch=.10, veins=((92, 70, 92), .10, 0), stain=((150, 120, 118), .25))
mat('pale_dark',   (150, 146, 142), var=.06, blotch=.12, veins=((70, 52, 72), .12, 0))
mat('gown',        (96, 112, 112), var=.08, blotch=.16, stain=((120, 40, 40), .22), speck=((60, 70, 72), .05))
mat('flesh',       (146, 64, 66), var=.07, blotch=.16, veins=((88, 24, 34), .16, 0), stain=((190, 110, 100), .2))
mat('flesh_dark',  (88, 38, 46), var=.08, blotch=.16, veins=((52, 18, 28), .14, 0), stain=((120, 60, 60), .18))
mat('flesh_wet',   (128, 54, 70), var=.06, blotch=.2, veins=((255, 70, 70), .12, 0.9), stain=((210, 120, 130), .22))
mat('membrane',    (150, 120, 118), var=.05, blotch=.2, veins=((220, 60, 70), .18, 0.8), stain=((180, 150, 120), .3))
mat('egg',         (120, 160, 110), var=.06, blotch=.2, veins=((220, 255, 150), .12, 1.0), glow=0.35)
mat('gray_skin',   (112, 124, 130), var=.06, blotch=.14, veins=((60, 80, 96), .12, 0), stain=((80, 90, 100), .2))
mat('blind_skin',  (126, 118, 112), var=.07, blotch=.16, veins=((70, 44, 50), .14, 0), stain=((90, 70, 66), .25))
mat('chitin',      (42, 40, 48), var=.10, blotch=.16, speck=((120, 120, 140), .05))
mat('bone',        (216, 206, 180), var=.05, blotch=.14, stain=((160, 130, 90), .3))
mat('metal',       (92, 98, 104), var=.06, blotch=.12, speck=((170, 176, 182), .05), stain=((120, 70, 40), .22))
mat('metal_dark',  (52, 56, 62), var=.06, blotch=.1, speck=((100, 106, 112), .04))
mat('vest',        (196, 108, 32), var=.06, blotch=.12, stripe=((230, 230, 220), 8, 1), stain=((60, 36, 22), .3))
mat('mannequin',   (226, 222, 214), var=.025, blotch=.05, ao=.25)
mat('mannequin_d', (176, 172, 166), var=.03, blotch=.06, ao=.3)
mat('labcoat',     (206, 210, 212), var=.04, blotch=.10, stain=((140, 30, 30), .22), speck=((170, 176, 180), .04))
mat('trousers',    (58, 66, 80), var=.06, blotch=.12, stain=((40, 20, 24), .2))
mat('boot',        (36, 36, 40), var=.06, blotch=.1)
mat('carrier_skin', (170, 150, 140), var=.06, blotch=.14, veins=((100, 40, 60), .18, 0), stain=((130, 70, 70), .28))
mat('void_c',     (16, 12, 18), var=.05, blotch=.1, veins=((170, 40, 50), .12, 0.7), glow=0.10)
mat('core',        (255, 90, 70), var=.08, blotch=.25, veins=((255, 220, 140), .2, 1.0), glow=0.9)
mat('eyeglow',     (255, 60, 50), var=.04, blotch=.05, glow=1.0, ao=0)
mat('mucus',       (92, 128, 70), var=.08, blotch=.2, veins=((190, 240, 120), .12, .6), stain=((60, 90, 50), .3))
mat('shell',       (90, 70, 60), var=.08, blotch=.14, stripe=((60, 44, 40), 5, 1))
mat('cilia',       (60, 52, 58), var=.1, blotch=.1)


# ------------------------------------------------------------------ decor
def _put(rgba, glow, x, y, col, g=0):
    if 0 <= y < rgba.shape[0] and 0 <= x < rgba.shape[1]:
        rgba[y, x, :3] = col
        rgba[y, x, 3] = 255
        if g:
            glow[y, x, :3] = col
            glow[y, x, 3] = 255
        else:
            glow[y, x, 3] = 0


def _rect(rgba, glow, x0, y0, x1, y1, col, g=0):
    for y in range(y0, y1):
        for x in range(x0, x1):
            _put(rgba, glow, x, y, col, g)


@decor
def obs_face(rgba, glow, w, h, rng):
    # smooth, featureless; faint sunken sockets and a hairline seam of a mouth
    for (cx, cy) in ((w // 3, h // 3), (2 * w // 3, h // 3)):
        _rect(rgba, glow, cx - 1, cy, cx + 1, cy + 2, (110, 96, 104))
    _rect(rgba, glow, w // 2 - 1, h * 2 // 3, w // 2 + 2, h * 2 // 3 + 1, (96, 70, 80))


@decor
def echo_face(rgba, glow, w, h, rng):
    _rect(rgba, glow, 1, h // 3, w - 1, h // 3 + 1, (40, 40, 50))
    for x in range(1, w - 1, 2):
        _put(rgba, glow, x, h // 3 + 1, (255, 190, 60), 1)


@decor
def maw(rgba, glow, w, h, rng):
    _rect(rgba, glow, 1, 1, w - 1, h - 1, (60, 14, 24))
    for x in range(1, w - 1, 2):
        _put(rgba, glow, x, 1, (230, 224, 200))
        _put(rgba, glow, x, h - 2, (230, 224, 200))


@decor
def blind_face(rgba, glow, w, h, rng):
    # a seamless scar where the eyes used to be
    _rect(rgba, glow, 0, h // 3, w, h // 3 + 2, (84, 64, 64))
    for x in range(0, w, 2):
        _put(rgba, glow, x, h // 3 + 2, (60, 40, 44))
    _rect(rgba, glow, w // 2 - 2, h * 2 // 3, w // 2 + 2, h * 2 // 3 + 2, (60, 20, 28))


@decor
def loader_face(rgba, glow, w, h, rng):
    _rect(rgba, glow, 1, h // 3, 3, h // 3 + 1, (255, 150, 40), 1)
    _rect(rgba, glow, w - 3, h // 3, w - 1, h // 3 + 1, (255, 150, 40), 1)
    _rect(rgba, glow, 1, h * 2 // 3, w - 1, h * 2 // 3 + 2, (50, 20, 24))


@decor
def crack(rgba, glow, w, h, rng):
    # a jagged hairline fracture through the porcelain
    x, y = rng.randrange(w // 4, 3 * w // 4), 0
    while y < h:
        _put(rgba, glow, x, y, (58, 46, 52))
        if rng.random() < .35: _put(rgba, glow, x + 1, y, (88, 70, 74))
        x = max(0, min(w - 1, x + rng.choice((-1, 0, 0, 1))))
        y += 1


@decor
def mannequin_face(rgba, glow, w, h, rng):
    _rect(rgba, glow, w // 2, 0, w // 2 + 1, h, (196, 192, 186))      # centre seam
    _rect(rgba, glow, 0, h // 2, w, h // 2 + 1, (206, 202, 196))


@decor
def carrier_face(rgba, glow, w, h, rng):
    _rect(rgba, glow, 1, h // 3, 3, h // 3 + 1, (240, 235, 220))
    _rect(rgba, glow, 2, h // 3, 3, h // 3 + 1, (200, 40, 40), 1)
    _rect(rgba, glow, w - 3, h // 3, w - 1, h // 3 + 1, (240, 235, 220))
    _rect(rgba, glow, w - 3, h // 3, w - 2, h // 3 + 1, (200, 40, 40), 1)
    _rect(rgba, glow, 2, h * 3 // 4, w - 2, h * 3 // 4 + 1, (80, 30, 34))


@decor
def eyes_cluster(rgba, glow, w, h, rng, n=3):
    for _ in range(n):
        x, y = rng.randrange(1, max(2, w - 1)), rng.randrange(1, max(2, h - 1))
        _rect(rgba, glow, x, y, min(w, x + 2), min(h, y + 2), (255, 70, 60), 1)


@decor
def ribs(rgba, glow, w, h, rng):
    for y in range(2, h - 1, 3):
        _rect(rgba, glow, 1, y, w - 1, y + 1, (70, 52, 62))


@decor
def grille(rgba, glow, w, h, rng):
    for y in range(1, h - 1, 2):
        _rect(rgba, glow, 1, y, w - 1, y + 1, (30, 30, 38))
    _rect(rgba, glow, 1, h // 2, w - 1, h // 2 + 1, (255, 190, 60), 1)


@decor
def badge(rgba, glow, w, h, rng):
    _rect(rgba, glow, w - 4, 2, w - 1, 6, (230, 230, 235))
    _rect(rgba, glow, w - 4, 2, w - 1, 3, (40, 120, 200))


@decor
def seam(rgba, glow, w, h, rng):
    _rect(rgba, glow, 0, h // 2, w, h // 2 + 1, (150, 146, 140))


@decor
def fissure(rgba, glow, w, h, rng):
    x = w // 2
    for y in range(1, h - 1):
        _put(rgba, glow, x, y, (255, 70, 50), 1)
        x = max(1, min(w - 2, x + rng.choice((-1, 0, 0, 1))))


@decor
def hazard(rgba, glow, w, h, rng):
    for y in range(h):
        for x in range(w):
            if ((x + y) // 2) % 2 == 0:
                _put(rgba, glow, x, y, (30, 30, 30))
            else:
                _put(rgba, glow, x, y, (230, 190, 30))


def lumps(prefix, n, radius, y0, y1, smin, smax, mats, seed, tilt=0.6):
    """Rotated cuboids scattered on a cylinder to break up boxy silhouettes."""
    r = random.Random(seed)
    out = []
    for i in range(n):
        a = r.random() * math.tau
        s_ = r.uniform(smin, smax)
        px, pz = math.cos(a) * radius, math.sin(a) * radius
        py = r.uniform(y0, y1)
        out.append(Part(f"{prefix}{i}", (px, py, pz),
                        [B(-s_ / 2, -s_ / 2, -s_ / 2, s_, s_ * r.uniform(.8, 1.4), s_, r.choice(mats))],
                        rot=(r.uniform(-tilt, tilt), r.uniform(0, 3.1), r.uniform(-tilt, tilt))))
    return out


# ------------------------------------------------------------------ builders
def limbs_pair(name, pivot, segs, rot=(0, 0, 0)):
    r = chain(f"{name}_r", (-pivot[0], pivot[1], pivot[2]), segs, rot)
    l = chain(f"{name}_l", pivot, segs, rot)
    return [r, l]


def side_name(n):
    return n.replace('_r', '_l') if '_r' in n else n


# ------------------------------------------------------------------ BIO-01
def bio01():
    legs = []
    for s, sx in (('l', 2.4), ('r', -2.4)):
        leg = chain(f"leg_{s}", (sx, 7, 0), [(3.4, 9, 3.4, 'pale'), (2.8, 7, 2.8, 'pale_dark')])
        shin = leg.children[0]
        shin.boxes.append(B(-1.6, 6.2, -3.2, 3.2, 1.0, 5.2, 'pale_dark'))
        legs.append(leg)
    arms = []
    for s, sx in (('l', 5.0), ('r', -5.0)):
        a = chain(f"arm_{s}", (sx, -12, 0), [(2.8, 9, 2.8, 'pale'), (2.4, 10, 2.4, 'pale'), (2.6, 3, 2.6, 'pale_dark')])
        hand = a.children[0].children[0]
        for fx in (-1.1, 0, 1.1):
            hand.boxes.append(B(fx - .35, 3, -.35, .7, 9, .7, 'bone'))
        a.boxes.append(B(-2.2, -1.6, -2.2, 4.4, 2.2, 4.4, 'pale_dark'))   # swollen shoulder joint
        arms.append(a)
    head = Part('head', (0, -5, 0), [B(-2.6, -9, -3, 5.2, 9, 5.6, 'pale', decor=[('front', 'obs_face'), ('top', 'crack'), ('left', 'crack')]),
                                       B(-1.6, -9.6, -2, 3.2, 1.2, 3.6, 'pale_dark')])
    neck = Part('neck', (0, -14, 0), [B(-1.2, -5, -1.2, 2.4, 5, 2.4, 'pale_dark')], [head], rot=(-0.25, 0, 0))
    body = Part('body', (0, 7, 0), [
        B(-3, -3, -2, 6, 3, 4, 'gown'),
        B(-3.5, -14, -2.2, 7, 11, 4.4, 'pale', decor=[('front', 'ribs')]),
        B(-3.9, -6, -2.6, 7.8, 5, 5.2, 'gown'),
        *[B(-.6, -13 + 3 * i, 2.2, 1.2, 1.4, 1.2, 'bone') for i in range(4)],
        # exposed, splayed ribs on both flanks
        *[B(-4.6, -12.6 + 2.5 * i, -1.6, 1.0, .9, 3.4, 'bone') for i in range(4)],
        *[B(3.6, -12.6 + 2.5 * i, -1.6, 1.0, .9, 3.4, 'bone') for i in range(4)],
        # straps that hold the gown together
        B(-3.7, -9, -2.5, 7.4, .8, 5.0, 'metal_dark'), B(-3.7, -5.5, -2.5, 7.4, .8, 5.0, 'metal_dark'),
    ], [neck] + arms, rot=(0.38, 0, 0))
    return Model('bio_01', (128, 128), [body] + legs, seed=101)


# ------------------------------------------------------------------ BIO-02
def bio02():
    jaw = Part('jaw', (0, -3, 2.5), [
        B(-3, 0, -9, 6, 3.5, 9, 'gray_skin', decor=[('top', 'maw'), ('front', 'echo_face')]),
        B(-2.6, -.8, -9, 5.2, 1, 0.8, 'bone'),
    ])
    head = Part('head', (0, -12, 0), [
        B(-3.5, -8, -3.5, 7, 5, 7, 'gray_skin', decor=[('front', 'echo_face')]),
        B(-3, -3.5, -6.5, 6, 3.5, 3, 'flesh_dark'),
        B(-2.6, 0, -6.4, 5.2, 1, .8, 'bone'),
        B(-4.2, -7, -1, .8, 4, 3, 'flesh'), B(3.4, -7, -1, .8, 4, 3, 'flesh'),
    ], [jaw])
    sac = Part('throat', (0, -10, -2.1), [B(-2.4, 0, -1, 4.8, 6, 1.6, 'membrane', decor=[('front', 'grille')])])
    arms = []
    for s, sx in (('l', 5.2), ('r', -5.2)):
        arms.append(chain(f"arm_{s}", (sx, -10, 0), [(2.6, 9, 2.6, 'gray_skin'), (2.2, 10, 2.2, 'gray_skin'), (3, 4, 3, 'flesh_dark')]))
    body = Part('body', (0, 10, 0), [
        B(-4, -12, -2, 8, 12, 4, 'gray_skin', decor=[('front', 'ribs')]),
        B(-3.6, -2, -2.4, 7.2, 3.6, 4.8, 'gown'),
        *[B(-.7, -11 + 3 * i, 2, 1.4, 1.2, 1.2, 'bone') for i in range(4)],
    ], [head, sac] + arms, rot=(0.25, 0, 0))
    legs = []
    for s, sx in (('l', 2.2), ('r', -2.2)):
        leg = chain(f"leg_{s}", (sx, 10, 0), [(3.4, 7, 3.4, 'gray_skin'), (3, 7, 3, 'gray_skin')])
        leg.children[0].boxes.append(B(-1.6, 6.2, -3, 3.2, .8, 4.6, 'metal_dark'))
        legs.append(leg)
    return Model('bio_02', (128, 128), [body] + legs, seed=102)


# ------------------------------------------------------------------ BIO-03
def bio03():
    legs = []
    for fb, z in (('f', -6), ('b', 6)):
        for s, sgn in (('l', 1), ('r', -1)):
            thigh = Part(f"leg_{fb}{s}", (sgn * 4.2, -1, z), [B(-1.1, 0, -1.1, 2.2, 7, 2.2, 'blind_skin')],
                         rot=(0, 0, -sgn * 1.0))
            shin = Part(f"leg_{fb}{s}2", (0, 7, 0), [B(-.9, 0, -.9, 1.8, 8, 1.8, 'blind_skin'),
                                                    B(-.5, 7.5, -2.6, 1, .8, 2.6, 'bone')], rot=(0, 0, sgn * 1.1))
            thigh.children.append(shin)
            legs.append(thigh)
    ears = [B(-3.9, -7, -3, .6, 7, 4, 'cilia'), B(3.3, -7, -3, .6, 7, 4, 'cilia'),
            B(-3.9, -9, -2, .5, 3, 2.5, 'cilia'), B(3.4, -9, -2, .5, 3, 2.5, 'cilia')]
    head = Part('head', (0, -1, -9), [B(-3, -3, -6, 6, 6, 6, 'blind_skin', decor=[('front', 'blind_face')]),
                                       B(-2.2, 2.5, -5.5, 4.4, 1.2, 4.5, 'flesh_dark'), *ears])
    tail = chain('tail', (0, 0, 9), [(2.4, 8, 2.4, 'blind_skin'), (1.8, 8, 1.8, 'blind_skin'), (1.2, 6, 1.2, 'bone')], rot=(1.3, 0, 0))
    body = Part('body', (0, 13, 0), [B(-4, -3, -9, 8, 6, 18, 'blind_skin', decor=[('top', 'ribs')]),
                                      *[B(-.7, -4.2, -8 + 3.4 * i, 1.4, 1.4, 1.4, 'bone') for i in range(5)]],
                [head, tail] + legs)
    return Model('bio_03', (128, 128), [body], seed=103)


# ------------------------------------------------------------------ BIO-04
def bio04():
    head = Part('head', (0, -16, -1), [B(-3, -6, -3.5, 6, 6, 6.5, 'flesh', decor=[('front', 'loader_face')]),
                                        B(-3.4, -6.6, -3.9, 6.8, 2.4, 7.3, 'metal_dark')])
    arm_r = chain('arm_r', (-9.5, -14, 0), [(6, 10, 6, 'flesh_dark'), (5.5, 10, 5.5, 'metal'), (7.5, 8, 7.5, 'metal_dark')])
    arm_r.children[0].boxes.append(B(-3.6, 1, -3.6, 1.6, 8, 1.6, 'metal_dark'))
    arm_r.boxes.append(B(-3.6, -2, -3.6, 7.2, 3, 7.2, 'metal'))
    arm_l = chain('arm_l', (9.5, -14, 0), [(5, 10, 5, 'flesh'), (4.5, 10, 4.5, 'flesh_dark'), (5.5, 6, 5.5, 'flesh')])
    body = Part('body', (0, 5, 0), [
        B(-7, -16, -4.5, 14, 16, 9, 'vest', decor=[('front', 'ribs')]),
        B(-8, -17.5, -3, 16, 4, 6, 'flesh_dark'),
        B(-5, -20, 1, 10, 6, 5, 'flesh_dark'),
        B(-1, -22, 3, 2, 2, 2, 'bone'), B(-3.4, -19, 5.6, 1.6, 1.6, 1.6, 'metal'), B(1.8, -19, 5.6, 1.6, 1.6, 1.6, 'metal'),
        B(-6, -2, -4, 12, 4, 8, 'metal_dark', decor=[('front', 'hazard')]),
    ], [head, arm_r, arm_l], rot=(0.5, 0, 0))
    legs = []
    for s, sx in (('l', 4), ('r', -4)):
        leg = chain(f"leg_{s}", (sx, 5, 0), [(5.5, 9, 5.5, 'trousers'), (5, 9, 5, 'trousers')])
        leg.children[0].boxes.append(B(-3, 8, -4.2, 6, 1.6, 8, 'boot'))
        legs.append(leg)
    return Model('bio_04', (192, 192), [body] + legs, seed=104)


# ------------------------------------------------------------------ BIO-05
def bio05():
    jaw = Part('jaw', (0, -1.2, -2.6), [B(-2.6, 0, -1.0, 5.2, 3.4, 4.2, 'mannequin_d')], rot=(0.55, 0, 0))   # hangs open
    head = Part('head', (0, -15, 0), [B(-3.5, -8, -3.5, 7, 8, 7, 'mannequin', decor=[('front', 'mannequin_face'), ('front', 'crack'), ('top', 'crack'), ('right', 'crack')]),
                                      B(-3.8, -8.6, -3.8, 3.6, 3.2, 7.6, 'mannequin_d')], [jaw], rot=(0.0, 0, 0.14))
    neck = Part('neck', (0, -12, 0), [B(-1.3, -5, -1.3, 2.6, 5, 2.6, 'mannequin_d'), B(-.4, -4.5, 1.1, .8, 4, .5, 'metal_dark')])
    arms = []
    for s, sx in (('l', 5.6), ('r', -5.6)):
        if s == 'r':   # the longer, thinner, wrongly jointed arm
            segs = [(2.6, 8, 2.6, 'mannequin', [('front', 'seam')]), (2.0, 9, 2.0, 'mannequin'), (2.6, 4, 2.6, 'mannequin_d')]
        else:
            segs = [(3, 6, 3, 'mannequin', [('front', 'seam')]), (2.8, 6, 2.8, 'mannequin'), (3, 3.4, 3, 'mannequin_d')]
        a = chain(f"arm_{s}", (sx, -11, 0), segs)
        a.boxes.append(B(-1.7, -1.7, -1.7, 3.4, 3.4, 3.4, 'mannequin_d'))
        hand = a.children[0].children[0]
        for fx in (-1.0, 0, 1.0):
            hand.boxes.append(B(fx - .3, segs[2][1], -.3, .6, 5 if s == 'r' else 3, .6, 'mannequin_d'))
        a.children[0].boxes.append(B(-1.4, -.8, -1.4, 2.8, 1.6, 2.8, 'metal_dark'))   # exposed wire joint
        arms.append(a)
    body = Part('body', (0, 8, 0), [
        B(-4, -12, -2, 8, 12, 4, 'mannequin', decor=[('back', 'seam'), ('right', 'crack')]),
        B(-3.6, -1, -2.2, 7.2, 3, 4.4, 'mannequin_d'),
        # the hollow: an open cavity in the chest with a faint glow and snapped rib-fibres
        B(-2.6, -10.4, -2.3, 5.2, 6.4, .5, 'void_c', decor=[('front', 'fissure')]),
        *[B(-3.0 + 1.3 * k, -10.8, -2.9, .5, 7.0, .5, 'bone') for k in range(5)],
        # a stolen EIDOS lanyard badge
        B(-.4, -12.2, -2.35, .8, 4.0, .3, 'metal_dark'), B(-1.7, -8.4, -2.5, 3.4, 2.2, .3, 'mannequin_d', decor=[('front', 'badge')]),
    ], [head, neck] + arms)
    legs = []
    for s, sx in (('l', 2), ('r', -2)):
        leg = chain(f"leg_{s}", (sx, 8, 0), [(3.8, 8, 3.8, 'mannequin'), (3.4, 8, 3.4, 'mannequin', [('front', 'seam')])])
        leg.boxes.append(B(-2, -1, -2, 4, 2, 4, 'mannequin_d'))
        leg.children[0].boxes.append(B(-1.8, 7, -3.4, 3.6, 1, 5.2, 'mannequin_d'))
        legs.append(leg)
    return Model('bio_05', (128, 128), [body] + legs, seed=105)


# ------------------------------------------------------------------ BIO-07
def bio07():
    tendrils = []
    for i in range(6):
        ang = i / 6 * math.tau
        px, pz = math.cos(ang) * 11, math.sin(ang) * 11
        t = chain(f"tendril{i}", (px, -4, pz), [(3, 8, 3, 'flesh'), (2.4, 8, 2.4, 'flesh_wet'), (1.8, 8, 1.8, 'flesh_wet')],
                  rot=(math.sin(ang) * 1.0, 0, -math.cos(ang) * 1.0))
        tendrils.append(t)
    pods = []
    for i in range(8):
        ang = i / 8 * math.tau + .2
        px, pz = math.cos(ang) * 22, math.sin(ang) * 22
        pods.append(Part(f"pod{i}", (px, 0, pz), [B(-3, -7, -3, 6, 7, 6, 'egg'), B(-1.5, -8.5, -1.5, 3, 1.6, 3, 'flesh_dark')]))
    maw = Part('maw', (0, -14, -12), [B(-5, -3, -1, 10, 6, 1.5, 'core'), B(-5.5, -4.2, -1.6, 11, 1.6, 2, 'bone'),
                                        B(-5.5, 2.6, -1.6, 11, 1.6, 2, 'bone')])
    sac = Part('sac', (0, 0, 0), [
        B(-12, -26, -12, 24, 26, 24, 'membrane'),
        B(-10, -34, -10, 20, 8, 20, 'membrane'),
        B(-7, -40, -7, 14, 6, 14, 'flesh_wet'),
    ], [maw] + tendrils + lumps('lump', 9, 11.5, -30, -4, 5, 9, ['membrane', 'flesh_wet', 'flesh'], 7))
    mound = Part('mound', (0, 24, 0), [B(-16, -6, -16, 32, 6, 32, 'flesh_dark')], [sac] + pods)
    return Model('bio_07', (256, 192), [mound], seed=107)


# ------------------------------------------------------------------ BIO-08
def bio08():
    head = Part('head', (0, -12, 0), [B(-4, -8, -4, 8, 8, 8, 'carrier_skin', decor=[('front', 'carrier_face')]),
                                        B(-4.3, -8.3, -4.3, 8.6, 2.6, 8.6, 'chitin'),
                                        B(2, -6, -2, 3, 3, 3, 'flesh_wet')], rot=(0, 0, 0.12))
    arm_r = chain('arm_r', (-5.5, -10, 0), [(3, 6, 3, 'labcoat'), (2.8, 6, 2.8, 'labcoat'), (2.6, 3.5, 2.6, 'carrier_skin')])
    arm_l = chain('arm_l', (5.5, -10, 0), [(3.4, 6, 3.4, 'labcoat'), (3, 9, 3, 'flesh'), (3.4, 5, 3.4, 'flesh_dark')])
    body = Part('body', (0, 12, 0), [
        B(-4, -12, -2, 8, 12, 4, 'labcoat', decor=[('front', 'badge')]),
        B(-4.4, -1, -2.4, 8.8, 8, 4.8, 'labcoat'),
        B(2.2, -15, -2, 4, 5, 4, 'flesh_wet'), B(3.6, -18, -1, 3, 4, 3, 'flesh'),
    ], [head, arm_r, arm_l], rot=(0.12, 0, 0))
    legs = []
    for s, sx in (('l', 1.9), ('r', -1.9)):
        leg = chain(f"leg_{s}", (sx, 12, 0), [(3.8, 6, 3.8, 'trousers'), (3.6, 6, 3.6, 'trousers')])
        leg.children[0].boxes.append(B(-1.9, 5, -2.4, 3.8, 1, 5, 'boot'))
        legs.append(leg)
    return Model('bio_08', (128, 128), [body] + legs, seed=108)


# ------------------------------------------------------------------ BIO-09
def bio09():
    tendrils = []
    for i in range(10):
        ang = i / 10 * math.tau
        px, pz = math.cos(ang) * 20, math.sin(ang) * 20
        t = chain(f"t{i}", (px, -4, pz),
                  [(5, 12, 5, 'flesh'), (4.2, 12, 4.2, 'flesh_wet'), (3.4, 11, 3.4, 'flesh_wet'), (2.6, 10, 2.6, 'bone')],
                  rot=(math.sin(ang) * 1.25, 0, -math.cos(ang) * 1.25))
        tendrils.append(t)
    eyes = [B(x, y, -9.6, 4, 4, 1.6, 'eyeglow') for x, y in ((-7, -33), (3, -33), (-3, -28), (-10, -27))]
    ribs = [B(-17.5 + 12 * k, -48, -19.5, 3, 26, 3, 'bone') for k in range(4)]
    crown = Part('crown', (0, -30, 0), [B(-9, -36, -9, 18, 14, 18, 'flesh_wet', decor=[('front', 'eyes_cluster', 4)]), *eyes,
                                         B(-1.5, -44, -1.5, 3, 8, 3, 'bone'), B(-6, -40, -5, 2.5, 6, 2.5, 'bone'), B(3.5, -40, -5, 2.5, 6, 2.5, 'bone')])
    core = Part('core', (0, 0, 0), [B(-6, -44, -20.5, 12, 14, 6, 'core')])
    mass = Part('mass', (0, 0, 0), [B(-14, -52, -14, 28, 22, 28, 'flesh_wet')],
                [crown] + lumps('mlump', 8, 14, -50, -32, 6, 11, ['flesh_wet', 'membrane', 'flesh'], 11, tilt=.8))
    trunk = Part('trunk', (0, 16, 0), [B(-18, -30, -18, 36, 30, 36, 'flesh', decor=[('front', 'ribs')]), *ribs],
                 [mass, core] + tendrils + lumps('tlump', 12, 18, -28, -2, 7, 13, ['flesh', 'flesh_dark', 'flesh_wet'], 13, tilt=.9))
    base = Part('base', (0, 24, 0), [B(-30, -8, -30, 60, 8, 60, 'flesh_dark')], [trunk])
    return Model('bio_09', (256, 384), [base], seed=109)


# ------------------------------------------------------------------ parasite
def parasite():
    parts = []
    prev = None
    sizes = [(5, 4, 5), (6, 5, 5), (6, 5, 5), (5, 4, 5), (4, 3.4, 4.5), (3, 2.6, 4)]
    segs = []
    for i, (w, h, d) in enumerate(sizes):
        legs = []
        if i < 4:
            legs = [B(-w / 2 - 1.6, -1.6, -.5, 1.6, .8, 1, 'chitin'), B(w / 2, -1.6, -.5, 1.6, .8, 1, 'chitin')]
        segs.append(Part(f"s{i}", (0, 0, 0 if i == 0 else sizes[i - 1][2] - .4),
                         [B(-w / 2, -h, 0, w, h, d, 'shell' if i else 'chitin'), *legs]))
    head = Part('head', (0, 0, 0), [B(-2.5, -4, -4, 5, 4, 4, 'chitin', decor=[('front', 'eyes_cluster', 2)]),
                                     B(-2.8, -1.6, -5.4, .8, .8, 2, 'bone'), B(2, -1.6, -5.4, .8, .8, 2, 'bone')])
    # chain segments: each is a child of the previous (z-forward wave)
    for a, b in zip(segs, segs[1:]):
        a.children.append(b)
    segs[0].children.append(head)
    root = Part('s_root', (0, 24, -1), [], [segs[0]])
    return Model('bio_parasite', (96, 96), [root], seed=110)


mat('mask_rubber', (44, 52, 48), var=.07, blotch=.12, speck=((80, 90, 84), .04), stain=((30, 34, 30), .3))
mat('mask_lens', (60, 220, 170), var=.05, blotch=.12, glow=0.55, ao=.1)
mat('mask_metal', (110, 116, 120), var=.06, blotch=.12, speck=((180, 186, 190), .05))


def protective_mask():
    face = Part('mask', (0, 0, 0), [
        B(-4.6, -8.6, -4.6, 9.2, 9.2, 9.2, 'mask_rubber'),                       # hood
        B(-4.0, -6.0, -5.3, 8.0, 3.0, 1.0, 'mask_metal'),                         # visor frame
        B(-3.4, -5.6, -5.6, 2.8, 2.2, .6, 'mask_lens'), B(.6, -5.6, -5.6, 2.8, 2.2, .6, 'mask_lens'),
        B(-2.2, -3.4, -6.4, 4.4, 3.6, 2.2, 'mask_rubber'),                        # snout
        B(-1.6, -2.4, -7.4, 3.2, 2.0, 1.0, 'mask_metal'),                         # filter
        B(-5.0, -3.0, -3.0, 1.0, 3.0, 3.0, 'mask_metal'), B(4.0, -3.0, -3.0, 1.0, 3.0, 3.0, 'mask_metal'),  # side cans
        B(-4.9, -7.0, -1.0, 9.8, 1.2, 2.0, 'mask_metal'),                         # strap
    ])
    return Model('protective_mask', (64, 64), [face], seed=120)


ALL = {
    'protective_mask': protective_mask,
    'bio_01': bio01, 'bio_02': bio02, 'bio_03': bio03, 'bio_04': bio04, 'bio_05': bio05,
    'bio_07': bio07, 'bio_08': bio08, 'bio_09': bio09, 'bio_parasite': parasite,
}
