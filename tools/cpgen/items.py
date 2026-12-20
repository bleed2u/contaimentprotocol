"""3D item models (vanilla JSON `elements`) + procedural textures + animation frames.
Convention: y is UP, the device FRONT/screen faces +z (towards the player in first person),
long devices point to -z (away from the player)."""
from __future__ import annotations
import json, math, random
import numpy as np
from PIL import Image
from .core import MATS, mat, paint_face, DECOR, decor, face_rects, Box, B
from .mobs import _put, _rect

# ---- materials
mat('i_steel',   (96, 104, 112), var=.05, blotch=.1, speck=((170, 176, 182), .04), stain=((70, 50, 40), .15))
mat('i_dark',    (38, 42, 48), var=.05, blotch=.08, speck=((90, 96, 104), .03))
mat('i_black',   (22, 24, 28), var=.04, blotch=.05)
mat('i_rubber',  (30, 30, 34), var=.08, blotch=.08, stripe=((40, 40, 46), 3, 1))
mat('i_yellow',  (214, 168, 38), var=.05, blotch=.1, stain=((90, 70, 20), .2), speck=((60, 50, 20), .04))
mat('i_orange',  (206, 100, 34), var=.05, blotch=.1, stain=((80, 40, 20), .2))
mat('i_white',   (214, 216, 218), var=.03, blotch=.06, stain=((150, 40, 40), .12))
mat('i_red',     (170, 36, 40), var=.05, blotch=.08, stain=((90, 20, 24), .2))
mat('i_screen',  (16, 40, 28), var=.03, blotch=.05, ao=0)
mat('i_glass',   (150, 200, 190), var=.04, blotch=.1, ao=.1)
mat('i_tissue',  (170, 78, 82), var=.07, blotch=.16, veins=((100, 28, 40), .16, 0), stain=((210, 130, 130), .2))
mat('i_blood',   (130, 18, 26), var=.06, blotch=.2, stain=((190, 40, 40), .25))
mat('i_para',    (86, 66, 58), var=.07, blotch=.14, stripe=((56, 42, 38), 4, 1))
mat('i_organ',   (124, 56, 74), var=.07, blotch=.2, veins=((220, 100, 110), .2, 0), stain=((170, 90, 100), .3))
mat('i_core',    (190, 70, 50), var=.08, blotch=.25, veins=((255, 220, 130), .2, 0), speck=((255, 200, 120), .05))
mat('i_culture', (110, 20, 150), var=.08, blotch=.3, veins=((230, 150, 255), .22, 0))
mat('i_paper',   (214, 206, 180), var=.04, blotch=.1, stain=((150, 120, 80), .3))
mat('i_folder',  (150, 120, 70), var=.05, blotch=.1, stain=((100, 80, 50), .25))
mat('i_card1',   (60, 150, 80), var=.03, blotch=.05)
mat('i_card2',   (60, 110, 190), var=.03, blotch=.05)
mat('i_card3',   (196, 52, 52), var=.03, blotch=.05)
mat('i_led_g',   (60, 255, 110), var=.02, blotch=.02, ao=0)
mat('i_led_r',   (255, 60, 50), var=.02, blotch=.02, ao=0)
mat('i_led_a',   (255, 190, 50), var=.02, blotch=.02, ao=0)
mat('i_lens',    (240, 245, 255), var=.02, blotch=.02, ao=0)
mat('i_lens_off', (110, 120, 130), var=.03, blotch=.05, ao=0)
mat('i_reactor', (90, 255, 170), var=.08, blotch=.3, veins=((230, 255, 240), .2, 0), ao=0)


@decor
def radar(rgba, glow, w, h, rng, frame=0, blips=0):
    _rect(rgba, glow, 0, 0, w, h, (10, 34, 24))
    cx, cy = w // 2, h // 2
    R = min(w, h) // 2 - 1
    for a in range(0, 360, 4):
        x = int(cx + math.cos(math.radians(a)) * R); y = int(cy + math.sin(math.radians(a)) * R)
        _put(rgba, glow, x, y, (30, 130, 80))
    for r in (R // 2,):
        for a in range(0, 360, 6):
            _put(rgba, glow, int(cx + math.cos(math.radians(a)) * r), int(cy + math.sin(math.radians(a)) * r), (24, 90, 60))
    ang = frame * 90
    for i in range(R):
        _put(rgba, glow, int(cx + math.cos(math.radians(ang)) * i), int(cy + math.sin(math.radians(ang)) * i), (120, 255, 170), 1)
        _put(rgba, glow, int(cx + math.cos(math.radians(ang - 14)) * i), int(cy + math.sin(math.radians(ang - 14)) * i), (50, 170, 110), 1)
    r = random.Random(7 + frame)
    for _ in range(blips):
        a, d = r.random() * 6.28, r.uniform(2, R)
        x, y = int(cx + math.cos(a) * d), int(cy + math.sin(a) * d)
        _rect(rgba, glow, x, y, x + 2, y + 2, (255, 80, 60), 1)


@decor
def bars(rgba, glow, w, h, rng, level=3):
    _rect(rgba, glow, 0, 0, w, h, (14, 20, 30))
    for i in range(5):
        col = (90, 255, 160) if i < level else (30, 50, 44)
        _rect(rgba, glow, 2 + i * 3, h - 3 - i * 2, 4 + i * 3, h - 1, col, 1 if i < level else 0)


@decor
def cross(rgba, glow, w, h, rng):
    cx, cy = w // 2, h // 2
    _rect(rgba, glow, cx - 1, cy - 4, cx + 2, cy + 5, (190, 30, 36))
    _rect(rgba, glow, cx - 4, cy - 1, cx + 5, cy + 2, (190, 30, 36))


@decor
def card_strip(rgba, glow, w, h, rng):
    _rect(rgba, glow, 0, h - 3, w, h - 1, (20, 20, 24))
    _rect(rgba, glow, 2, 2, 8, 6, (230, 200, 90))
    _rect(rgba, glow, 10, 3, w - 2, 4, (240, 240, 240))
    _rect(rgba, glow, 10, 5, w - 6, 6, (200, 200, 200))


@decor
def label(rgba, glow, w, h, rng, kind=0):
    _rect(rgba, glow, 2, 2, w - 2, h - 2, (226, 226, 220))
    _rect(rgba, glow, 3, 3, w - 3, 5, (190, 30, 36) if kind == 0 else (30, 30, 36))
    for y in range(7, h - 3, 2):
        _rect(rgba, glow, 3, y, w - 3 - (y % 3), y + 1, (80, 80, 84))


@decor
def biohazard(rgba, glow, w, h, rng):
    cx, cy = w // 2, h // 2
    for a in range(0, 360, 5):
        for r in (3, 4):
            _put(rgba, glow, int(cx + math.cos(math.radians(a)) * r), int(cy + math.sin(math.radians(a)) * r), (240, 190, 20))
    _rect(rgba, glow, cx - 1, cy - 1, cx + 1, cy + 1, (240, 190, 20))


@decor
def grille(rgba, glow, w, h, rng):
    for y in range(1, h - 1, 2):
        _rect(rgba, glow, 1, y, w - 1, y + 1, (14, 14, 18))


@decor
def paperlines(rgba, glow, w, h, rng):
    for y in range(3, h - 2, 2):
        _rect(rgba, glow, 2, y, w - 2 - rng.randrange(0, 5), y + 1, (70, 66, 60))
    _rect(rgba, glow, 2, 1, 7, 2, (170, 30, 34))


@decor
def hazard(rgba, glow, w, h, rng):
    for y in range(h):
        for x in range(w):
            _put(rgba, glow, x, y, (30, 30, 30) if ((x + y) // 2) % 2 == 0 else (230, 190, 30))


# ---- model
class IBox:
    def __init__(s, fr, to, m, decor=(), rot=None):
        s.fr, s.to, s.mat, s.decor, s.rot = fr, to, m, tuple(decor), rot
        s.uv = None

    def dims(s):
        return tuple(b - a for a, b in zip(s.fr, s.to))


# face name -> (element face key, my face key)
FACES = {'north': 'front', 'south': 'back', 'west': 'right', 'east': 'left', 'up': 'top', 'down': 'bottom'}
# Which logical "front" decor is applied to: decor tuples refer to JSON face names (north/south/...)
SCALE = 2


def build(name, boxes, tex=(64, 64), seed=1, display=None, extra_tex=None):
    TW, TH = tex
    rng = random.Random(seed)
    img = np.zeros((TH, TW, 4), dtype=np.uint8)
    # pack
    items = []
    for b in boxes:
        w, h, d = b.dims()
        tb = Box(0, 0, 0, max(1, math.ceil(w * SCALE)), max(1, math.ceil(h * SCALE)), max(1, math.ceil(d * SCALE)), b.mat)
        items.append((b, tb))
    items.sort(key=lambda t: -(t[1].d + t[1].h))
    x = y = rowh = 0
    for b, tb in items:
        ew, eh = 2 * tb.d + 2 * tb.w, tb.d + tb.h
        if x + ew > TW:
            x = 0; y += rowh; rowh = 0
        if y + eh > TH:
            raise RuntimeError(f"{name}: texture too small")
        tb.uv = (x, y); b.uv = (x, y); b.tb = tb
        x += ew; rowh = max(rowh, eh)
    for b, tb in items:
        m = MATS[b.mat]
        rects = face_rects(tb)
        for jf, mf in FACES.items():
            fx, fy, fw, fh = rects[mf]
            rgba, g = paint_face(m, fw, fh, rng, mf)
            for dec in b.decor:
                if dec[0] == jf:
                    DECOR[dec[1]](rgba, g, fw, fh, rng, *dec[2:])
            if b.mat == 'i_glass':
                rgba[..., 3] = 120
            img[fy:fy + fh, fx:fx + fw] = rgba
    elements = []
    k = 16.0 / TW
    for b, tb in items:
        rects = face_rects(tb)
        faces = {}
        for jf, mf in FACES.items():
            fx, fy, fw, fh = rects[mf]
            faces[jf] = {"uv": [round(fx * k, 3), round(fy * k, 3), round((fx + fw) * k, 3), round((fy + fh) * k, 3)], "texture": "#0"}
        el = {"from": [round(v, 3) for v in b.fr], "to": [round(v, 3) for v in b.to], "faces": faces}
        if b.rot:
            axis, ang, origin = b.rot
            el["rotation"] = {"origin": origin, "axis": axis, "angle": ang}
        elements.append(el)
    return Image.fromarray(img, 'RGBA'), elements


DISPLAY_TOOL = {
    "firstperson_righthand": {"rotation": [8, -22, 0], "translation": [2.0, -0.5, -1.0], "scale": [0.95, 0.95, 0.95]},
    "firstperson_lefthand": {"rotation": [8, 22, 0], "translation": [-2.0, -0.5, -1.0], "scale": [0.95, 0.95, 0.95]},
    "thirdperson_righthand": {"rotation": [75, 180, 0], "translation": [0, 2.5, 1], "scale": [0.7, 0.7, 0.7]},
    "thirdperson_lefthand": {"rotation": [75, 180, 0], "translation": [0, 2.5, 1], "scale": [0.7, 0.7, 0.7]},
    "gui": {"rotation": [28, 218, 0], "translation": [0, 0, 0], "scale": [0.82, 0.82, 0.82]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
}
DISPLAY_SMALL = json.loads(json.dumps(DISPLAY_TOOL))
DISPLAY_SMALL["firstperson_righthand"] = {"rotation": [12, -30, 0], "translation": [2.2, 0.5, -1.5], "scale": [1.05, 1.05, 1.05]}
DISPLAY_SMALL["firstperson_lefthand"] = {"rotation": [12, 30, 0], "translation": [-2.2, 0.5, -1.5], "scale": [1.05, 1.05, 1.05]}
DISPLAY_SMALL["gui"] = {"rotation": [28, 218, 0], "translation": [0, 0, 0], "scale": [1.05, 1.05, 1.05]}


def IB(fr, to, m, decor=()):
    return IBox(fr, to, m, decor)


# ======================================================================= definitions
def flashlight(on):
    lens = 'i_lens' if on else 'i_lens_off'
    return [
        IB((6.6, 5.2, 2.0), (9.4, 8.0, 4.0), 'i_dark'),                                   # head ring
        IB((6.0, 4.8, 3.0), (10.0, 8.4, 5.0), 'i_dark'),                                  # bezel
        IB((6.8, 5.4, 1.6), (9.2, 7.8, 2.2), lens),                                       # lens (front, -z)
        IB((7.0, 5.0, 4.5), (9.0, 7.6, 13.0), 'i_yellow', [('up', 'hazard')] if False else []),  # barrel
        IB((6.8, 4.8, 7.5), (9.2, 7.8, 12.0), 'i_rubber'),                                # grip
        IB((7.4, 7.6, 8.0), (8.6, 8.4, 9.6), 'i_led_g' if on else 'i_black'),             # switch
        IB((6.6, 4.4, 12.5), (9.4, 8.0, 13.8), 'i_dark'),                                 # tail cap
        IB((7.4, 3.0, 9.0), (8.6, 4.8, 11.0), 'i_steel'),                                 # clip
    ]


def tablet(frame=0, blips=0, label_col='i_orange', sensor='dish'):
    parts = [
        IB((3.0, 2.5, 7.0), (13.0, 14.0, 9.4), 'i_dark'),                                  # body
        IB((3.6, 3.2, 9.2), (12.4, 13.4, 9.7), 'i_screen', [('south', 'radar', frame, blips)]),  # screen (+z)
        IB((3.0, 2.5, 6.6), (13.0, 3.6, 9.4), label_col),                                  # bottom bar
        IB((3.0, 13.4, 6.6), (13.0, 14.4, 9.8), 'i_steel'),                                # top frame
        IB((6.0, 0.5, 7.4), (10.0, 2.7, 9.0), 'i_rubber'),                                 # grip
        IB((12.6, 4.0, 7.6), (13.6, 12.5, 8.8), 'i_steel'),                                # side rail
        IB((2.4, 4.0, 7.6), (3.4, 12.5, 8.8), 'i_steel'),
        IB((4.2, 2.8, 9.4), (5.6, 3.4, 10.0), 'i_led_g'),
        IB((6.2, 2.8, 9.4), (7.6, 3.4, 10.0), 'i_led_a'),
    ]
    if sensor == 'dish':
        parts += [IB((7.4, 14.4, 7.6), (8.6, 17.5, 8.8), 'i_steel'), IB((6.0, 16.6, 6.4), (10.0, 17.8, 10.0), 'i_dark')]
    else:
        parts += [IB((5.0, 14.4, 7.2), (11.0, 15.6, 9.2), 'i_dark'), IB((6.0, 15.6, 7.6), (10.0, 16.4, 8.8), 'i_led_r')]
    return parts


def medkit(open_=False):
    return [
        IB((2.0, 3.0, 5.5), (14.0, 10.5, 10.5), 'i_white', [('south', 'cross')]),
        IB((2.0, 3.0, 5.5), (14.0, 4.2, 10.5), 'i_red'),
        IB((5.5, 10.5, 6.8), (10.5, 11.6, 9.2), 'i_steel'),                          # handle
        IB((1.4, 4.5, 6.5), (2.0, 9.5, 9.5), 'i_steel'), IB((14.0, 4.5, 6.5), (14.6, 9.5, 9.5), 'i_steel'),
        IB((6.5, 6.4, 10.5), (9.5, 7.4, 10.9), 'i_dark'),
        IB((4.0, 10.5, 6.0), (12.0, 10.9, 10.0), 'i_white'),
    ]


def suppressor():
    return [
        IB((6.4, 7.0, 3.0), (9.6, 10.0, 13.0), 'i_steel', [('up', 'hazard')]),            # body
        IB((5.6, 6.2, 0.6), (10.4, 10.8, 3.0), 'i_dark'),                                 # emitter housing
        IB((6.6, 7.2, 0.2), (9.4, 9.8, 0.8), 'i_lens'),                                   # emitter
        IB((7.0, 3.0, 9.0), (9.0, 7.0, 12.0), 'i_rubber'),                                # grip
        IB((6.2, 6.6, 11.6), (9.8, 10.6, 14.4), 'i_dark', [('south', 'bars', 3)]),       # back unit with gauge
        IB((7.4, 10.0, 6.0), (8.6, 11.4, 8.6), 'i_led_a'),
        IB((7.2, 4.5, 6.2), (8.8, 5.4, 9.0), 'i_black'),                                  # trigger
        IB((5.4, 8.0, 5.0), (6.4, 9.4, 9.0), 'i_yellow'), IB((9.6, 8.0, 5.0), (10.6, 9.4, 9.0), 'i_yellow'),
    ]


def lure(blink=False):
    return [
        IB((4.5, 2.0, 4.5), (11.5, 11.0, 11.5), 'i_orange'),
        IB((5.0, 4.0, 3.9), (11.0, 9.5, 4.5), 'i_dark', [('north', 'grille')]),
        IB((5.0, 4.0, 11.5), (11.0, 9.5, 12.1), 'i_dark', [('south', 'grille')]),
        IB((3.9, 4.0, 5.0), (4.5, 9.5, 11.0), 'i_dark', [('west', 'grille')]),
        IB((11.5, 4.0, 5.0), (12.1, 9.5, 11.0), 'i_dark', [('east', 'grille')]),
        IB((5.0, 11.0, 5.0), (11.0, 12.0, 11.0), 'i_steel'),
        IB((7.2, 12.0, 7.2), (8.8, 14.0, 8.8), 'i_led_r' if blink else 'i_black'),
        IB((4.0, 0.8, 4.0), (12.0, 2.0, 12.0), 'i_dark'),
        IB((7.5, 8.8, 4.5), (8.5, 11.0, 5.5), 'i_yellow'),
    ]


def container():
    return [
        IB((4.5, 1.5, 4.5), (11.5, 11.0, 11.5), 'i_glass'),
        IB((4.2, 0.8, 4.2), (11.8, 1.8, 11.8), 'i_steel'),
        IB((4.2, 11.0, 4.2), (11.8, 12.6, 11.8), 'i_steel'),
        IB((6.5, 12.6, 6.5), (9.5, 13.8, 9.5), 'i_dark'),
        IB((5.0, 4.0, 4.1), (11.0, 9.0, 4.5), 'i_white', [('north', 'label', 0)]),
        IB((5.0, 4.0, 11.5), (11.0, 9.0, 11.9), 'i_white', [('south', 'biohazard')]),
        IB((3.4, 5.0, 7.0), (4.2, 9.0, 9.0), 'i_yellow'), IB((11.8, 5.0, 7.0), (12.6, 9.0, 9.0), 'i_yellow'),
        IB((6.0, 2.0, 6.0), (10.0, 5.0, 10.0), 'i_dark'),
    ]


def card(level):
    col = f'i_card{level}'
    return [
        IB((3.0, 3.0, 7.4), (13.0, 11.0, 8.6), col, [('south', 'card_strip')]),
        IB((3.0, 9.8, 7.2), (13.0, 11.0, 8.8), 'i_black'),
        IB((6.5, 11.0, 7.2), (9.5, 14.0, 8.8), 'i_dark'),
        IB((7.2, 12.6, 6.8), (8.8, 13.4, 9.2), 'i_steel'),
    ]


def jar(content, glow_mat=None, extra=()):
    return [
        IB((5.0, 1.5, 5.0), (11.0, 10.5, 11.0), 'i_glass'),
        IB((5.5, 2.0, 5.5), (10.5, 9.0, 10.5), content),
        IB((4.6, 10.5, 4.6), (11.4, 12.0, 11.4), 'i_steel'),
        IB((4.6, 0.8, 4.6), (11.4, 1.5, 11.4), 'i_dark'),
        IB((5.2, 4.0, 10.6), (10.8, 8.0, 11.2), 'i_white', [('south', 'label', 1)]),
        *extra,
    ]


def parasite_jar():
    return jar('i_para', extra=[IB((6.0, 3.0, 6.5), (7.4, 4.4, 9.5), 'i_dark'), IB((8.0, 5.0, 6.0), (9.4, 6.4, 9.0), 'i_dark')])


def organ_jar():
    return jar('i_organ', extra=[IB((6.5, 8.0, 6.5), (9.5, 9.6, 9.5), 'i_tissue')])


def core_item():
    return [
        IB((4.5, 1.0, 4.5), (11.5, 2.4, 11.5), 'i_dark'),
        IB((5.2, 2.4, 5.2), (10.8, 3.4, 10.8), 'i_steel'),
        IB((5.5, 3.4, 5.5), (10.5, 11.6, 10.5), 'i_core'),
        IB((6.8, 11.6, 6.8), (9.2, 13.0, 9.2), 'i_dark'),
        IB((4.2, 4.5, 4.2), (4.8, 10.5, 11.8), 'i_steel'), IB((11.2, 4.5, 4.2), (11.8, 10.5, 11.8), 'i_steel'),
        IB((4.2, 4.5, 4.2), (11.8, 10.5, 4.8), 'i_steel'), IB((4.2, 4.5, 11.2), (11.8, 10.5, 11.8), 'i_steel'),
    ]


def culture_item():
    return [
        IB((4.0, 0.8, 4.0), (12.0, 2.2, 12.0), 'i_dark'),
        IB((5.0, 2.2, 5.0), (11.0, 12.5, 11.0), 'i_glass'),
        IB((5.6, 2.8, 5.6), (10.4, 10.0, 10.4), 'i_culture'),
        IB((6.4, 10.0, 6.4), (9.6, 11.8, 9.6), 'i_culture'),
        IB((4.6, 12.5, 4.6), (11.4, 14.0, 11.4), 'i_steel'),
        IB((5.0, 4.5, 10.6), (11.0, 8.5, 11.0), 'i_white', [('south', 'biohazard')]),
    ]


def reactor_item():
    return [
        IB((3.5, 0.5, 3.5), (12.5, 2.0, 12.5), 'i_dark'),
        IB((4.5, 2.0, 4.5), (11.5, 13.0, 11.5), 'i_reactor'),
        IB((3.8, 4.0, 3.8), (12.2, 5.0, 12.2), 'i_steel'), IB((3.8, 8.0, 3.8), (12.2, 9.0, 12.2), 'i_steel'),
        IB((3.8, 11.5, 3.8), (12.2, 13.5, 12.2), 'i_steel'),
        IB((7.0, 13.5, 7.0), (9.0, 15.5, 9.0), 'i_led_g'),
        IB((5.5, 5.5, 12.2), (10.5, 7.5, 12.8), 'i_yellow', [('south', 'hazard')]),
    ]


def tissue_item():
    return [
        IB((3.0, 1.0, 3.0), (13.0, 2.0, 13.0), 'i_steel'),
        IB((4.0, 2.0, 4.0), (12.0, 4.5, 12.0), 'i_tissue'),
        IB((5.0, 4.5, 5.0), (11.0, 6.5, 11.0), 'i_tissue'),
        IB((3.0, 2.0, 3.0), (3.6, 7.0, 13.0), 'i_glass'), IB((12.4, 2.0, 3.0), (13.0, 7.0, 13.0), 'i_glass'),
        IB((3.0, 2.0, 3.0), (13.0, 7.0, 3.6), 'i_glass'), IB((3.0, 2.0, 12.4), (13.0, 7.0, 13.0), 'i_glass'),
        IB((3.0, 7.0, 3.0), (13.0, 7.8, 13.0), 'i_steel'),
        IB((4.5, 3.0, 12.4), (11.5, 6.0, 12.9), 'i_white', [('south', 'label', 0)]),
    ]


def blood_item():
    return [
        IB((6.0, 1.0, 6.0), (10.0, 11.0, 10.0), 'i_glass'),
        IB((6.4, 1.4, 6.4), (9.6, 8.0, 9.6), 'i_blood'),
        IB((5.6, 11.0, 5.6), (10.4, 12.4, 10.4), 'i_steel'),
        IB((7.0, 12.4, 7.0), (9.0, 13.6, 9.0), 'i_red'),
        IB((6.2, 3.0, 9.9), (9.8, 6.5, 10.3), 'i_white', [('south', 'label', 0)]),
        IB((5.5, 0.4, 5.5), (10.5, 1.0, 10.5), 'i_dark'),
    ]


def log_item(kind=0):
    cols = ['i_folder', 'i_orange', 'i_red', 'i_white'][kind]
    return [
        IB((3.5, 1.5, 6.5), (12.5, 14.5, 9.0), cols, [('south', 'label', 1 if kind in (0, 3) else 0)]),
        IB((3.5, 1.5, 6.2), (4.4, 14.5, 9.2), 'i_dark'),
        IB((4.4, 2.0, 7.0), (12.0, 14.0, 8.6), 'i_paper', [('up', 'paperlines'), ('east', 'paperlines')]),
        IB((6.0, 6.0, 9.0), (10.0, 10.0, 9.2), 'i_white', [('south', 'biohazard')]),
    ]


def mask_item():
    return [
        IB((3.5, 3.0, 3.5), (12.5, 13.0, 12.5), 'i_rubber'),
        IB((4.0, 7.0, 2.6), (12.0, 10.0, 3.6), 'i_steel'),
        IB((4.6, 7.4, 2.2), (7.4, 9.6, 2.8), 'i_led_g'), IB((8.6, 7.4, 2.2), (11.4, 9.6, 2.8), 'i_led_g'),
        IB((6.0, 3.4, 1.6), (10.0, 7.0, 3.6), 'i_rubber'),
        IB((6.6, 3.8, 0.6), (9.4, 6.0, 1.8), 'i_steel'),
        IB((2.6, 4.0, 5.0), (3.5, 7.0, 8.0), 'i_steel'), IB((12.5, 4.0, 5.0), (13.4, 7.0, 8.0), 'i_steel'),
        IB((3.5, 10.5, 3.5), (12.5, 11.5, 12.5), 'i_steel'),
    ]


MODELS = {}


def reg(name, boxes_fn, display=DISPLAY_TOOL, seed=1, tex=(128, 128), **kw):
    MODELS[name] = (boxes_fn, display, seed, tex, kw)


reg('flashlight_off', lambda: flashlight(False), seed=11)
reg('flashlight_on', lambda: flashlight(True), seed=11)
for i in range(4):
    reg(f'motion_detector_f{i}', (lambda i=i: tablet(i, 0 if i == 0 else 2 + i, 'i_orange', 'dish')), seed=12)
for i in range(4):
    reg(f'field_scanner_f{i}', (lambda i=i: tablet(i, 0, 'i_yellow', 'head')), seed=13)
reg('medkit', medkit, DISPLAY_SMALL, seed=14)
reg('protective_mask', mask_item, DISPLAY_SMALL, seed=18)
reg('suppression_device', suppressor, seed=15)
reg('noise_lure', lambda: lure(False), DISPLAY_SMALL, seed=16)
reg('noise_lure_active', lambda: lure(True), DISPLAY_SMALL, seed=16)
reg('reinforced_container', container, DISPLAY_SMALL, seed=17)
for lv in (1, 2, 3):
    reg(f'access_card_{lv}', (lambda lv=lv: card(lv)), DISPLAY_SMALL, seed=20 + lv)
reg('sample_tissue', tissue_item, DISPLAY_SMALL, seed=31)
reg('sample_blood', blood_item, DISPLAY_SMALL, seed=32)
reg('sample_parasite', parasite_jar, DISPLAY_SMALL, seed=33)
reg('sample_organ', organ_jar, DISPLAY_SMALL, seed=34)
reg('sample_infected_core', core_item, DISPLAY_SMALL, seed=35)
reg('sample_primary_culture', culture_item, DISPLAY_SMALL, seed=36)
reg('sample_reactor', reactor_item, DISPLAY_SMALL, seed=37)
reg('research_log_01', lambda: log_item(0), DISPLAY_SMALL, seed=41)
reg('research_log_02', lambda: log_item(1), DISPLAY_SMALL, seed=42)
reg('incident_report_01', lambda: log_item(2), DISPLAY_SMALL, seed=43)
reg('security_memo_01', lambda: log_item(3), DISPLAY_SMALL, seed=44)
