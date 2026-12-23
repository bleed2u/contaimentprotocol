"""Generates the EIDOS uniform + belt bag: textures, Java ModelData source and Blockbench (.bbmodel) sources.

  python3 tools/gen_gear.py

Outputs
  src/main/resources/assets/containment_protocol/textures/entity/uniform.png   (128x128, top-left 64x64 = skin layout)
  src/main/resources/assets/containment_protocol/textures/entity/eidos_bag.png (128x128)
  src/client/java/ru/containmentprotocol/client/model/GearModels.java          (GENERATED)
  tools/blockbench/eidos_uniform.bbmodel, tools/blockbench/eidos_bag.bbmodel
"""
import base64, io, json, math, os, random, uuid
from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
TEX = f"{ROOT}/src/main/resources/assets/containment_protocol/textures/entity"
JAVA = f"{ROOT}/src/client/java/ru/containmentprotocol/client/model/GearModels.java"
BB = f"{ROOT}/tools/blockbench"
os.makedirs(TEX, exist_ok=True); os.makedirs(BB, exist_ok=True)

# --------------------------------------------------------------------------- palette (HUD language)
GRAPH = (38, 41, 45); GRAPH_D = (22, 25, 28); GRAPH_L = (58, 62, 68)
# CYAN/CYAN_D keep their names but are now the EIDOS amber accent colours
CYAN = (255, 170, 69); CYAN_D = (169, 107, 45); GREY_L = (172, 182, 188)
METAL = (150, 158, 164); METAL_D = (84, 90, 96); BLACK = (14, 16, 19)

# --------------------------------------------------------------------------- 3x5 pixel font
FONT = {
 'A':"010 101 111 101 101", 'B':"110 101 110 101 110", 'C':"011 100 100 100 011", 'D':"110 101 101 101 110",
 'E':"111 100 110 100 111", 'F':"111 100 110 100 100", 'G':"011 100 101 101 011", 'H':"101 101 111 101 101",
 'I':"111 010 010 010 111", 'J':"001 001 001 101 010", 'K':"101 101 110 101 101", 'L':"100 100 100 100 111",
 'M':"101 111 111 101 101", 'N':"101 111 111 111 101", 'O':"010 101 101 101 010", 'P':"110 101 110 100 100",
 'R':"110 101 110 101 101", 'S':"011 100 010 001 110", 'T':"111 010 010 010 010", 'U':"101 101 101 101 111",
 'V':"101 101 101 101 010", 'W':"101 101 111 111 101", 'X':"101 101 010 101 101", 'Y':"101 101 010 010 010",
 'Z':"111 001 010 100 111", '-':"000 000 111 000 000", ' ':"000 000 000 000 000",
 '0':"111 101 101 101 111", '1':"010 110 010 010 111", '2':"110 001 010 100 111", '3':"110 001 010 001 110",
 '4':"101 101 111 001 001", '5':"111 100 110 001 110", '6':"011 100 110 101 010", '7':"111 001 010 010 010",
 '8':"111 101 111 101 111", '9':"010 101 011 001 110",
}

def text_w(s): return len(s) * 4 - 1

def draw_text(img, s, x, y, col):
    for ch in s:
        g = FONT.get(ch, FONT[' ']).split()
        for r, row in enumerate(g):
            for c, bit in enumerate(row):
                if bit == '1' and 0 <= x + c < img.width and 0 <= y + r < img.height:
                    img.putpixel((x + c, y + r), col + (255,))
        x += 4

# --------------------------------------------------------------------------- model description
class Bx:
    def __init__(self, name, x, y, z, w, h, d, paint='fabric', infl=0.0):
        self.name, self.x, self.y, self.z, self.w, self.h, self.d = name, x, y, z, w, h, d
        self.paint, self.infl = paint, infl
        self.u = self.v = 0

    def footprint(self):
        return (2 * (math.ceil(self.d) + math.ceil(self.w)), math.ceil(self.d) + math.ceil(self.h))

    def faces(self):
        u, v, w, h, d = self.u, self.v, math.ceil(self.w), math.ceil(self.h), math.ceil(self.d)
        return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
                'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


class Part:
    def __init__(self, name, parent, pivot=(0, 0, 0), rot=(0, 0, 0)):
        self.name, self.parent, self.pivot, self.rot, self.boxes = name, parent, pivot, rot, []

    def add(self, *a, **k):
        self.boxes.append(Bx(*a, **k)); return self


def shelf_pack(boxes, regions):
    state = [{'x': r[0], 'y': r[1], 'w': r[2], 'h': r[3], 'cx': 0, 'cy': 0, 'rh': 0} for r in regions]
    for b in sorted(boxes, key=lambda b: -b.footprint()[1]):
        fw, fh = b.footprint()
        placed = False
        for s in state:
            if s['cx'] + fw > s['w']:           # next row
                s['cy'] += s['rh']; s['cx'] = 0; s['rh'] = 0
            if s['cy'] + fh <= s['h'] and s['cx'] + fw <= s['w']:
                b.u, b.v = s['x'] + s['cx'], s['y'] + s['cy']
                s['cx'] += fw; s['rh'] = max(s['rh'], fh)
                placed = True
                break
        if not placed:
            raise RuntimeError(f"no room for {b.name} {fw}x{fh}")

# --------------------------------------------------------------------------- painting helpers
def noise_fill(img, rect, base, rng, amp=4, weave=True):
    x0, y0, w, h = rect
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            k = rng.randint(-amp, amp)
            if weave: k += 3 if (x + y) % 2 == 0 else -2
            img.putpixel((x, y), tuple(max(0, min(255, c + k)) for c in base) + (255,))


def hline(img, x, y, w, col):
    for i in range(w):
        if 0 <= x + i < img.width and 0 <= y < img.height: img.putpixel((x + i, y), col + (255,))

def vline(img, x, y, h, col):
    for i in range(h):
        if 0 <= x < img.width and 0 <= y + i < img.height: img.putpixel((x, y + i), col + (255,))

def rect(img, x, y, w, h, col):
    for j in range(h): hline(img, x, y + j, w, col)

def border(img, rc, col):
    x, y, w, h = rc
    hline(img, x, y, w, col); hline(img, x, y + h - 1, w, col); vline(img, x, y, h, col); vline(img, x + w - 1, y, h, col)

def stitch(img, rc, col, step=2):
    x, y, w, h = rc
    for i in range(0, w, step): img.putpixel((x + i, y), col + (255,)); img.putpixel((x + i, y + h - 1), col + (255,))
    for j in range(0, h, step): img.putpixel((x, y + j), col + (255,)); img.putpixel((x + w - 1, y + j), col + (255,))

def emblem(img, cx, cy, col, dim):
    """EIDOS emblem: hexagon ring with an eye-slit (5x5 .. 7x7)."""
    pts = [(-1,-3),(0,-3),(1,-3),(-2,-2),(2,-2),(-3,-1),(3,-1),(-3,0),(3,0),(-3,1),(3,1),(-2,2),(2,2),(-1,3),(0,3),(1,3)]
    for dx, dy in pts: img.putpixel((cx + dx, cy + dy), col + (255,))
    for dx in (-1, 0, 1): img.putpixel((cx + dx, cy), dim + (255,))
    img.putpixel((cx, cy), col + (255,))

def alpha_clear(img, rc):
    x, y, w, h = rc
    for j in range(y, y + h):
        for i in range(x, x + w): img.putpixel((i, j), (0, 0, 0, 0))

def barcode(img, x, y, h, col, rng):
    for i in range(0, 12):
        if rng.random() < 0.6: vline(img, x + i, y, h, col)

# --------------------------------------------------------------------------- UNIFORM
def _faces(u, v, w, h, d):
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


def paint_uniform_base(img, rng):
    # --- base layer (skin layout) -------------------------------------------------------------
    parts = {'body': (16, 16, 8, 12, 4), 'rarm': (40, 16, 4, 12, 4), 'larm': (32, 48, 4, 12, 4),
             'rleg': (0, 16, 4, 12, 4), 'lleg': (16, 48, 4, 12, 4)}
    for name, (u, v, w, h, d) in parts.items():
        f = _faces(u, v, w, h, d)
        for k, rc in f.items(): noise_fill(img, rc, GRAPH, rng)
        if name == 'body':
            fx, fy, fw, fh = f['front']
            vline(img, fx + 3, fy, 9, CYAN_D); vline(img, fx + 4, fy, 9, CYAN_D)          # zip placket
            for j in range(0, 9, 2): img.putpixel((fx + 3, fy + j), METAL + (255,))
            hline(img, fx, fy + fh - 3, fw, GRAPH_D); hline(img, fx, fy + fh - 2, fw, CYAN_D)  # hem
            emblem(img, fx + 6, fy + 3, CYAN, CYAN_D) if False else None
            bx, by, bw, bh = f['back']
            hline(img, bx, by + 1, bw, GRAPH_L)
            border(img, f['top'], GRAPH_D)
            alpha_clear(img, f['top'])                                                    # neck opening
            for k in ('right', 'left'):
                x, y, w2, h2 = f[k]; vline(img, x + w2 // 2, y, h2, GRAPH_D)
        if name in ('rarm', 'larm'):
            for k in ('right', 'front', 'left', 'back'):
                x, y, w2, h2 = f[k]
                hline(img, x, y + 4, w2, CYAN if k == 'front' else CYAN_D)                # upper-arm stripe
                hline(img, x, y + 8, w2, GRAPH_D)                                         # cuff
                alpha_clear(img, (x, y + 9, w2, 3))                                       # bare hand shows the skin
            alpha_clear(img, f['bottom'])
            border(img, f['top'], GRAPH_D)
        if name in ('rleg', 'lleg'):
            for k in ('right', 'front', 'left', 'back'):
                x, y, w2, h2 = f[k]
                vline(img, x + (w2 // 2), y, 8, GRAPH_D) if k in ('front', 'back') else None
                rect(img, x, y + 8, w2, 4, GRAPH_D)                                       # boot
                hline(img, x, y + 8, w2, METAL_D)
                hline(img, x, y + 11, w2, BLACK)
            rect(img, *f['bottom'], BLACK)
            border(img, f['top'], GRAPH_D)


def paint_uniform_overlay(img, rng):
    # --- overlay layer (jacket / sleeves / pants), mostly transparent ---------------------------
    # jacket: chest rig plate
    f = _faces(16, 32, 8, 12, 4)
    for k, rc in f.items():
        if k in ('top', 'bottom'): continue
    fx, fy, fw, fh = f['front']
    noise_fill(img, (fx, fy + 1, fw, 6), GRAPH_L, rng, 3)                # chest plate
    border(img, (fx, fy + 1, fw, 6), CYAN_D)
    vline(img, fx + 3, fy + 1, 6, GRAPH_D); vline(img, fx + 4, fy + 1, 6, GRAPH_D)
    emblem(img, fx + 6, fy + 3, CYAN, CYAN_D) if False else None
    img.putpixel((fx + 1, fy + 2), CYAN + (255,)); img.putpixel((fx + 6, fy + 2), CYAN + (255,))
    noise_fill(img, (fx, fy + 8, fw, 3), GRAPH, rng, 3)                  # lower pocket flaps
    border(img, (fx, fy + 8, 3, 3), GRAPH_L); border(img, (fx + 5, fy + 8, 3, 3), GRAPH_L)
    bx, by, bw, bh = f['back']
    noise_fill(img, (bx, by + 1, bw, 7), GRAPH_L, rng, 3)                # back plate
    border(img, (bx, by + 1, bw, 7), CYAN_D)
    draw_text(img, "EI", bx + 1, by + 3, GREY_L); hline(img, bx + 1, by + 9, 6, CYAN)
    for k in ('right', 'left'):
        x, y, w2, h2 = f[k]; rect(img, x, y + 1, w2, 2, GRAPH_L); hline(img, x, y + 3, w2, CYAN_D)
    # sleeves (right 40,32 ; left 48,48): shoulder pad + elbow patch
    for (u, v) in ((40, 32), (48, 48)):
        s = _faces(u, v, 4, 12, 4)
        for k in ('right', 'front', 'left', 'back'):
            x, y, w2, h2 = s[k]
            noise_fill(img, (x, y, w2, 3), GRAPH_L, rng, 3); hline(img, x, y + 3, w2, CYAN_D)
            noise_fill(img, (x, y + 5, w2, 2), GRAPH_L, rng, 3) if k in ('front', 'back') else None
        x, y, w2, h2 = s['top']; noise_fill(img, (x, y, w2, h2), GRAPH_L, rng, 3)
    # pants (right 0,32 ; left 0,48): thigh pocket + knee pad
    for (u, v) in ((0, 32), (0, 48)):
        s = _faces(u, v, 4, 12, 4)
        for k in ('front',):
            x, y, w2, h2 = s[k]
            noise_fill(img, (x, y + 4, w2, 3), GRAPH_L, rng, 3); border(img, (x, y + 4, w2, 3), CYAN_D)
        for k in ('right', 'left'):
            x, y, w2, h2 = s[k]; noise_fill(img, (x, y + 1, w2, 3), GRAPH, rng, 3); border(img, (x, y + 1, w2, 3), GRAPH_L)


def uniform_spec():
    """Extra 3D parts attached to the player's body parts. arm parts use {AW}/{RX} placeholders in Java."""
    parts = []
    def P(name, parent, *boxes, pivot=(0, 0, 0)):
        p = Part(name, parent, pivot)
        for b in boxes: p.boxes.append(b)
        parts.append(p); return p
    P('collar', 'body', Bx('collar', -3.5, -1.2, -2.5, 7, 2, 5, 'collar', 0.0))
    P('belt', 'body', Bx('belt', -4, 9.2, -2, 8, 2, 4, 'belt', 0.62))
    P('buckle', 'body', Bx('buckle', -1.5, 9.4, -2.95, 3, 1, 1, 'buckle', 0.1))
    P('pouch_l', 'body', Bx('pouch_l', -3.6, 6.2, -3.3, 3, 2, 1, 'pouch', 0.0))
    P('pouch_r', 'body', Bx('pouch_r', 0.6, 6.2, -3.3, 3, 2, 1, 'pouch', 0.0))
    P('back_pack', 'body', Bx('back_pack', -3.5, 1.5, 2.6, 7, 5, 1, 'plate', 0.0))
    P('pad_r', 'right_arm', Bx('pad_r', 0, 0, 0, 5, 2, 5, 'pad', 0.0))       # positioned in Java (arm width)
    P('pad_l', 'left_arm', Bx('pad_l', 0, 0, 0, 5, 2, 5, 'pad', 0.0))
    P('cuff_r', 'right_arm', Bx('cuff_r', 0, 0, 0, 4, 1, 4, 'cuff', 0.0))
    P('cuff_l', 'left_arm', Bx('cuff_l', 0, 0, 0, 4, 1, 4, 'cuff', 0.0))
    P('knee_r', 'right_leg', Bx('knee_r', -1.8, 4.8, -3.15, 4, 3, 1, 'knee', 0.0))
    P('knee_l', 'left_leg', Bx('knee_l', -2.2, 4.8, -3.15, 4, 3, 1, 'knee', 0.0))
    P('boot_r', 'right_leg', Bx('boot_r', -2.4, 9.8, -2.4, 5, 2, 5, 'bootcap', 0.0))
    P('boot_l', 'left_leg', Bx('boot_l', -2.6, 9.8, -2.4, 5, 2, 5, 'bootcap', 0.0))
    return parts


def paint_extra(img, b, rng):
    f = b.faces()
    base = {'collar': GRAPH_L, 'belt': GRAPH_D, 'buckle': METAL, 'pouch': GRAPH, 'plate': GRAPH_L, 'pad': GRAPH_L,
            'cuff': GRAPH_D, 'knee': GRAPH_L, 'bootcap': GRAPH_D}[b.paint]
    for k, rc in f.items(): noise_fill(img, rc, base, rng, 3)
    fx, fy, fw, fh = f['front']
    if b.paint == 'belt':
        for k in ('front', 'back', 'right', 'left'):
            x, y, w2, h2 = f[k]; hline(img, x, y, w2, CYAN_D); hline(img, x, y + h2 - 1, w2, BLACK)
    elif b.paint == 'buckle':
        border(img, (fx, fy, fw, fh), METAL_D)
    elif b.paint == 'pouch':
        border(img, (fx, fy, fw, fh), CYAN_D); img.putpixel((fx + fw // 2, fy + 1), CYAN + (255,))
    elif b.paint == 'pad':
        for k in ('front', 'back', 'right', 'left'):
            x, y, w2, h2 = f[k]; hline(img, x, y + h2 - 1, w2, CYAN)
    elif b.paint == 'knee':
        border(img, (fx, fy, fw, fh), CYAN_D)
    elif b.paint == 'cuff':
        for k in ('front', 'back', 'right', 'left'):
            x, y, w2, h2 = f[k]; hline(img, x, y, w2, CYAN)
    elif b.paint == 'collar':
        hline(img, fx, fy, fw, CYAN_D)
    elif b.paint == 'bootcap':
        for k in ('front', 'back', 'right', 'left'):
            x, y, w2, h2 = f[k]; hline(img, x, y, w2, METAL_D)

# --------------------------------------------------------------------------- BAG (units are 4x the player's pixels)
BAG_SCALE = 0.25

def bag_spec():
    parts = []
    body = Part('body', None); parts.append(body)
    body.add('main', -12, 0, -7, 24, 14, 7, 'bagmain')
    body.add('plate', -11, 1, 0, 22, 12, 1, 'bagback')
    body.add('tab_l', -14, 4, -3, 2, 6, 3, 'tab')
    body.add('tab_r', 12, 4, -3, 2, 6, 3, 'tab')
    pocket = Part('pocket', None); parts.append(pocket)
    pocket.add('pocket', -11, 5, -10, 22, 9, 3, 'pocket')
    pocket.add('clip_l', -9, 7, -11, 3, 2, 1, 'clip')
    pocket.add('clip_r', 6, 7, -11, 3, 2, 1, 'clip')
    # the lid is hinged at the FRONT edge so that it opens away from the wearer (who looks at the bag from behind)
    lid = Part('lid', None, pivot=(0, 0, -7)); parts.append(lid)
    lid.add('lid_top', -12, -3, 0, 24, 3, 7, 'lid')
    lid.add('lid_lip', -12, -3, -1, 24, 6, 1, 'lip')
    slider = Part('slider', None, pivot=(10, 0, 0)); parts.append(slider)
    slider.add('slider', -1.5, 2, -9, 3, 3, 1, 'clip')
    slider.add('pull', -0.5, 5, -9.5, 1, 4, 1, 'pull')
    return parts


def paint_bag_box(img, b, rng):
    f = b.faces()
    p = b.paint
    base = {'bagmain': GRAPH, 'bagback': GRAPH_D, 'tab': GRAPH_L, 'pocket': GRAPH, 'clip': METAL, 'lid': GRAPH,
            'lip': GRAPH_D, 'pull': CYAN}[p]
    for k, rc in f.items(): noise_fill(img, rc, base, rng, 3)
    fx, fy, fw, fh = f['front']
    if p == 'bagmain':
        # top face = the bag interior seen when the lid is open: dark lining with compartment seams
        tx, ty, tw, th = f['top']
        noise_fill(img, f['top'], (16, 19, 23), rng, 2)
        for i in (8, 16): vline(img, tx + i, ty, th, GRAPH_L)
        hline(img, tx, ty + th // 2, tw, GRAPH_D)
        border(img, f['top'], CYAN_D)
        stitch(img, (fx + 1, fy + 1, fw - 2, fh - 2), GRAPH_L)
        for k in ('right', 'left'): stitch(img, (f[k][0] + 1, f[k][1] + 1, f[k][2] - 2, f[k][3] - 2), GRAPH_L, 3)
        # zip track along the top of the front
        hline(img, fx, fy + 3, fw, BLACK)
        for i in range(0, fw, 2): img.putpixel((fx + i, fy + 4), METAL_D + (255,))
    elif p == 'pocket':
        border(img, (fx, fy, fw, fh), GRAPH_L)
        draw_text(img, "EIDOS", fx + 8, fy + 2, GREY_L)                       # wordmark
        emblem(img, fx + 4, fy + 4, CYAN, CYAN_D)
        hline(img, fx + 1, fy + 8, fw - 2, CYAN_D)
        barcode(img, fx + 10, fy + 1 + 0, 0, METAL_D, rng)
        for k in ('top',):
            hline(img, f[k][0], f[k][1], f[k][2], METAL_D)
    elif p == 'lid':
        tx, ty, tw, th = f['top']
        hline(img, tx, ty + 1, tw, CYAN_D); hline(img, tx, ty + th - 2, tw, CYAN_D)
        stitch(img, (tx + 1, ty + 1, tw - 2, th - 2), GRAPH_L, 3)
        bx2, by2, bw2, bh2 = f['bottom']
        noise_fill(img, f['bottom'], (16, 19, 23), rng, 2)                    # lining visible when open
        border(img, f['bottom'], CYAN_D)
    elif p == 'lip':
        hline(img, fx, fy + fh - 1, fw, BLACK)
        for i in range(0, fw, 2): img.putpixel((fx + i, fy + fh - 2), METAL_D + (255,))
        draw_text(img, "0417-A", fx + 1, fy, GREY_L)                          # serial number
        hline(img, fx, fy + 6 - 1, fw, GRAPH_D) if fh > 6 else None
    elif p == 'clip':
        border(img, (fx, fy, fw, fh), METAL_D)
    elif p == 'tab':
        pass


# --------------------------------------------------------------------------- Java emission
def f(v):
    s = f"{v:.3f}".rstrip('0').rstrip('.')
    return (s if s not in ('', '-0') else '0') + 'F'

def emit_box(b, indent):
    inf = f"new Dilation({f(b.infl)})" if b.infl else "Dilation.NONE"
    return (f"{indent}.uv({b.u}, {b.v}).cuboid({f(b.x)}, {f(b.y)}, {f(b.z)}, {f(b.w)}, {f(b.h)}, {f(b.d)}, {inf})")

def emit_bag(parts):
    out = ["    /** Belt bag: closed/open is done by rotating 'lid' and sliding 'slider' (see BagAnimation). 1 unit = 1/4 pixel. */",
           "    public static TexturedModelData bag() {",
           "        ModelData data = new ModelData();",
           "        ModelPartData root = data.getRoot();"]
    for p in parts:
        piv = p.pivot
        out.append(f"        root.addChild(\"{p.name}\", ModelPartBuilder.create()")
        for b in p.boxes: out.append(emit_box(b, "                ") )
        out[-1] += ","
        out.append(f"                ModelTransform.pivot({f(piv[0])}, {f(piv[1])}, {f(piv[2])}));")
    out += ["        return TexturedModelData.of(data, 128, 128);", "    }", ""]
    return "\n".join(out)

def emit_uniform(parts):
    out = ["    /** Uniform layer: the vanilla player model layout plus extra 3D parts. Texture 128x128 (top-left 64x64 = skin layout). */",
           "    public static TexturedModelData uniform(boolean slim) {",
           "        ModelData data = net.minecraft.client.render.entity.model.PlayerEntityModel.getTexturedModelData(new Dilation(0.3F), slim);",
           "        ModelPartData root = data.getRoot();",
           "        float aw = slim ? 3F : 4F;",
           "        float rx = slim ? -2F : -3F;       // right arm x origin",
           "        float lx = -1F;                    // left arm x origin"]
    for p in parts:
        b = p.boxes[0]
        parent = p.parent
        out.append(f"        root.getChild(\"{parent}\").addChild(\"{p.name}\", ModelPartBuilder.create()")
        if p.name.startswith('pad_'):
            x = "rx - 0.5F" if p.name == 'pad_r' else "lx - 0.5F"
            out.append(f"                .uv({b.u}, {b.v}).cuboid({x}, -2.6F, -2.5F, aw + 1F, 2F, 5F, new Dilation(0.3F)), ModelTransform.NONE);")
        elif p.name.startswith('cuff_'):
            x = "rx - 0.2F" if p.name == 'cuff_r' else "lx - 0.2F"
            out.append(f"                .uv({b.u}, {b.v}).cuboid({x}, 7.4F, -2.2F, aw + 0.4F, 1F, 4.4F, new Dilation(0.45F)), ModelTransform.NONE);")
        else:
            out.append(emit_box(b, "                ") + ", ModelTransform.NONE);")
    out += ["        return TexturedModelData.of(data, 128, 128);", "    }", ""]
    return "\n".join(out)

# --------------------------------------------------------------------------- Blockbench export
def bb_export(path, name, parts, img, mc_to_bb):
    els, outl = [], []
    for p in parts:
        kids = []
        for b in p.boxes:
            fr, to, ox = mc_to_bb(b)
            u = str(uuid.uuid4())
            els.append({"name": b.name, "box_uv": True, "rescale": False, "locked": False, "render_order": "default",
                        "allow_mirror_modeling": True, "from": fr, "to": to, "autouv": 0, "color": 0, "origin": ox,
                        "uv_offset": [b.u, b.v], "inflate": b.infl, "type": "cube", "uuid": u})
            kids.append(u)
        outl.append({"name": p.name, "origin": [0, 24, 0], "color": 0, "uuid": str(uuid.uuid4()), "export": True,
                     "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": kids})
    buf = io.BytesIO(); img.save(buf, 'PNG')
    data = {"meta": {"format_version": "4.5", "creation_time": 0, "model_format": "free", "box_uv": True},
            "name": name, "model_identifier": "", "visible_box": [1, 1, 0], "variable_placeholders": "",
            "resolution": {"width": 128, "height": 128}, "elements": els, "outliner": outl,
            "textures": [{"path": "", "name": os.path.basename(path).replace('.bbmodel', '.png'), "folder": "", "namespace": "",
                          "id": "0", "particle": False, "render_mode": "default", "visible": True, "mode": "bitmap",
                          "saved": True, "uuid": str(uuid.uuid4()),
                          "source": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()}]}
    json.dump(data, open(path, 'w'), indent=1)


def main():
    rng = random.Random(1707)
    # ---- uniform
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    paint_uniform_base(img, rng); paint_uniform_overlay(img, rng)
    uparts = uniform_spec()
    boxes = [b for p in uparts for b in p.boxes]
    shelf_pack(boxes, [(64, 0, 64, 128), (0, 64, 64, 64)])
    # keep the skin-layout area (0..64, 0..64) untouched: second region is below it
    for b in boxes: paint_extra(img, b, rng)
    img.save(f"{TEX}/uniform.png")
    # ---- bag
    bimg = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    bparts = bag_spec()
    bboxes = [b for p in bparts for b in p.boxes]
    shelf_pack(bboxes, [(0, 0, 128, 128)])
    for b in bboxes: paint_bag_box(bimg, b, rng)
    bimg.save(f"{TEX}/eidos_bag.png")
    # ---- java
    src = '''package ru.containmentprotocol.client.model;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;

/** GENERATED by tools/gen_gear.py - do not edit by hand. */
public final class GearModels {
    private GearModels() {}

''' + emit_uniform(uparts) + emit_bag(bparts) + "}\n"
    open(JAVA, 'w').write(src)
    # ---- blockbench sources (y up, origin at the model's pivot; coordinates converted from the MC y-down layout)
    bb_export(f"{BB}/eidos_bag.bbmodel", "EIDOS belt bag", bparts, bimg,
              lambda b: ([b.x, 24 - (b.y + b.h), b.z], [b.x + b.w, 24 - b.y, b.z + b.d], [0, 24, 0]))
    bb_export(f"{BB}/eidos_uniform_extras.bbmodel", "EIDOS uniform extras (attach to the player model)", uparts, img,
              lambda b: ([b.x, 24 - (b.y + b.h), b.z], [b.x + b.w, 24 - b.y, b.z + b.d], [0, 24, 0]))
    print("uniform extras:", len(boxes), "boxes; bag:", len(bboxes), "boxes")
    for b in bboxes: print("  bag", b.name, (b.u, b.v), b.footprint())

main()
