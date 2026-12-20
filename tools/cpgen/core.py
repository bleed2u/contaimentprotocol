"""Core of the CONTAINMENT PROTOCOL asset generator.

One description of every model (parts + cuboids + materials) produces:
  * a texture sheet with a deterministic procedural paint job,
  * a glow (emissive) sheet,
  * Java ModelData source for entity models,
  * block/item JSON models,
  * an orthographic software preview used to check the result without the game.
"""
from __future__ import annotations
import math, random
from dataclasses import dataclass, field
import numpy as np
from PIL import Image, ImageFilter

# ----------------------------------------------------------------------------
# Materials / painting
# ----------------------------------------------------------------------------

def _lowfreq(w, h, rng, cell):
    gw, gh = max(2, w // cell + 2), max(2, h // cell + 2)
    g = np.array([[rng.random() for _ in range(gw)] for _ in range(gh)], dtype=np.float32)
    im = Image.fromarray((g * 255).astype(np.uint8)).resize((max(w, 1), max(h, 1)), Image.BICUBIC)
    return np.asarray(im, dtype=np.float32) / 255.0


@dataclass
class Mat:
    base: tuple
    var: float = 0.06          # per-pixel noise amplitude
    blotch: float = 0.12       # low-frequency mottling amplitude
    cell: int = 4
    veins: tuple | None = None  # (color, count, glow)
    stain: tuple | None = None  # (color, amount 0..1)
    speck: tuple | None = None  # (color, density)
    stripe: tuple | None = None # (color, period, width)
    ao: float = 0.18            # darkening of face borders
    glow: float = 0.0           # whole-surface emissive strength


MATS: dict[str, Mat] = {}


def mat(name, base, **kw):
    MATS[name] = Mat(base=base, **kw)
    return name


def paint_face(m: Mat, w, h, rng, face='front'):
    """Return (rgba uint8 [h,w,4], glow uint8 [h,w,4])."""
    base = np.array(m.base, dtype=np.float32)
    img = np.ones((h, w, 3), dtype=np.float32) * base
    blot = _lowfreq(w, h, rng, m.cell)[..., None]
    img *= (1.0 + (blot - 0.5) * 2 * m.blotch)
    pix = np.array([[rng.random() for _ in range(w)] for _ in range(h)], dtype=np.float32)[..., None]
    img *= (1.0 + (pix - 0.5) * 2 * m.var)
    glow = np.zeros((h, w), dtype=np.float32)
    if m.stripe:
        col, period, width = m.stripe
        for y in range(h):
            for x in range(w):
                if ((x + y) % period) < width:
                    img[y, x] = np.array(col, dtype=np.float32)
    if m.stain:
        col, amt = m.stain
        s = _lowfreq(w, h, rng, 6)
        mask = np.clip((s - (1.0 - amt)) * 6, 0, 1)[..., None]
        img = img * (1 - mask) + np.array(col, dtype=np.float32) * mask
    if m.speck:
        col, dens = m.speck
        for y in range(h):
            for x in range(w):
                if rng.random() < dens:
                    img[y, x] = np.array(col, dtype=np.float32)
    if m.veins:
        col, count, vglow = m.veins
        for _ in range(max(1, int(count * (w * h) / 64))):
            x, y = rng.randrange(w), rng.randrange(h)
            dx, dy = rng.choice([(1, 0), (0, 1), (1, 1), (1, -1), (-1, 1)])
            for _s in range(rng.randrange(3, 9)):
                if 0 <= x < w and 0 <= y < h:
                    img[y, x] = np.array(col, dtype=np.float32)
                    if vglow:
                        glow[y, x] = vglow
                if rng.random() < 0.35:
                    dx, dy = rng.choice([(1, 0), (0, 1), (1, 1), (-1, 1), (1, -1), (0, -1), (-1, 0)])
                x += dx; y += dy
    if m.ao > 0 and w > 2 and h > 2:
        edge = np.ones((h, w), dtype=np.float32)
        edge[0, :] -= m.ao; edge[-1, :] -= m.ao; edge[:, 0] -= m.ao; edge[:, -1] -= m.ao
        img *= edge[..., None]
    if m.glow > 0:
        glow = np.maximum(glow, m.glow)
    img = np.clip(img, 0, 255).astype(np.uint8)
    rgba = np.dstack([img, np.full((h, w), 255, np.uint8)])
    g = np.zeros((h, w, 4), dtype=np.uint8)
    gm = (glow > 0)
    g[gm, :3] = img[gm]
    g[gm, 3] = 255
    return rgba, g


# ----------------------------------------------------------------------------
# Model description
# ----------------------------------------------------------------------------

@dataclass
class Box:
    x: float; y: float; z: float
    w: float; h: float; d: float
    mat: str
    infl: float = 0.0
    decor: tuple = ()          # tuple of (face, fn_name, *args)
    uv: tuple | None = None    # assigned by packer


@dataclass
class Part:
    name: str
    pivot: tuple = (0, 0, 0)
    boxes: list = field(default_factory=list)
    children: list = field(default_factory=list)
    rot: tuple = (0, 0, 0)     # pitch, yaw, roll (radians)

    def walk(self, prefix=""):
        path = f"{prefix}{self.name}"
        yield path, self
        for c in self.children:
            yield from c.walk(path + "/")


def B(x, y, z, w, h, d, m, infl=0.0, decor=()):
    return Box(x, y, z, w, h, d, m, infl, tuple(decor))


def chain(name, pivot, segs, rot=(0, 0, 0), centered=True):
    """Build a chain of segments hanging down +y.
    segs: list of (w, h, d, mat[, decor]) — each segment is a child of the previous one.
    Returns the root Part. Segment i is named name (i=0) / name2 / name3 ..."""
    parts = []
    for i, s in enumerate(segs):
        w, h, d, m = s[:4]
        decor = s[4] if len(s) > 4 else ()
        nm = name if i == 0 else f"{name}{i+1}"
        piv = pivot if i == 0 else (0, segs[i - 1][1], 0)
        p = Part(nm, piv, [B(-w / 2 if centered else 0, 0, -d / 2, w, h, d, m, decor=decor)],
                 rot=rot if i == 0 else (0, 0, 0))
        parts.append(p)
    for a, b in zip(parts, parts[1:]):
        a.children.append(b)
    return parts[0]


def mirror_x(part: Part, newname_map):
    """Deep copy with x pivots mirrored and names remapped (left/right)."""
    import copy
    p = copy.deepcopy(part)
    def fix(q, root):
        q.name = newname_map(q.name)
        if root:
            q.pivot = (-q.pivot[0], q.pivot[1], q.pivot[2])
            q.rot = (q.rot[0], -q.rot[1], -q.rot[2])
        for c in q.children:
            fix(c, False)
    fix(p, True)
    return p


@dataclass
class Model:
    name: str
    tex: tuple
    parts: list
    seed: int = 1

    def all_parts(self):
        for p in self.parts:
            yield from p.walk()

    def all_boxes(self):
        for path, p in self.all_parts():
            for b in p.boxes:
                yield path, p, b


# ----------------------------------------------------------------------------
# UV packing + texture generation
# ----------------------------------------------------------------------------

def box_extent(b: Box):
    w, h, d = int(math.ceil(b.w)), int(math.ceil(b.h)), int(math.ceil(b.d))
    return 2 * d + 2 * w, d + h


def pack(model: Model):
    boxes = [b for _, _, b in model.all_boxes()]
    order = sorted(boxes, key=lambda b: -box_extent(b)[1])
    TW, TH = model.tex
    x = y = 0
    rowh = 0
    for b in order:
        ew, eh = box_extent(b)
        if x + ew > TW:
            x = 0; y += rowh; rowh = 0
        if y + eh > TH:
            raise RuntimeError(f"{model.name}: texture {TW}x{TH} too small (needs more than {y+eh})")
        b.uv = (x, y)
        x += ew
        rowh = max(rowh, eh)


def face_rects(b: Box):
    u, v = b.uv
    w, h, d = int(math.ceil(b.w)), int(math.ceil(b.h)), int(math.ceil(b.d))
    return {
        'top':    (u + d, v, w, d),
        'bottom': (u + d + w, v, w, d),
        'right':  (u, v + d, d, h),          # model -x
        'front':  (u + d, v + d, w, h),      # model -z
        'left':   (u + d + w, v + d, d, h),  # model +x
        'back':   (u + 2 * d + w, v + d, w, h),  # model +z
    }


DECOR = {}


def decor(fn):
    DECOR[fn.__name__] = fn
    return fn


def render_textures(model: Model):
    TW, TH = model.tex
    color = np.zeros((TH, TW, 4), dtype=np.uint8)
    glow = np.zeros((TH, TW, 4), dtype=np.uint8)
    rng = random.Random(model.seed)
    for path, part, b in model.all_boxes():
        m = MATS[b.mat]
        for face, (fx, fy, fw, fh) in face_rects(b).items():
            if fw <= 0 or fh <= 0:
                continue
            rgba, g = paint_face(m, fw, fh, rng, face)
            for dec in b.decor:
                if dec[0] == face:
                    DECOR[dec[1]](rgba, g, fw, fh, rng, *dec[2:])
            color[fy:fy + fh, fx:fx + fw] = rgba
            glow[fy:fy + fh, fx:fx + fw] = g
    return Image.fromarray(color, 'RGBA'), Image.fromarray(glow, 'RGBA')


# ----------------------------------------------------------------------------
# Java emission
# ----------------------------------------------------------------------------

def _f(v):
    s = ("%.3f" % v).rstrip('0').rstrip('.')
    return (s if s not in ('', '-0') else '0') + 'F'


def emit_java_model(model: Model, fn_name: str) -> str:
    pack(model)
    lines = []
    ind = '        '

    def emit(part: Part, parent_var: str, depth: int):
        var = f"p{depth}_{part.name}"
        bld = "ModelPartBuilder.create()"
        for b in part.boxes:
            infl = f", new Dilation({_f(b.infl)})" if b.infl else ""
            bld += f".uv({b.uv[0]}, {b.uv[1]}).cuboid({_f(b.x)}, {_f(b.y)}, {_f(b.z)}, {_f(b.w)}, {_f(b.h)}, {_f(b.d)}{infl})"
        pv = part.pivot
        if any(part.rot):
            tr = f"ModelTransform.of({_f(pv[0])}, {_f(pv[1])}, {_f(pv[2])}, {_f(part.rot[0])}, {_f(part.rot[1])}, {_f(part.rot[2])})"
        else:
            tr = f"ModelTransform.pivot({_f(pv[0])}, {_f(pv[1])}, {_f(pv[2])})"
        lines.append(f'{ind}ModelPartData {var} = {parent_var}.addChild("{part.name}", {bld}, {tr});')
        for c in part.children:
            emit(c, var, depth + 1)

    for p in model.parts:
        emit(p, "root", 0)
    paths = [path for path, _ in model.all_parts()]
    names = [p.rsplit('/', 1)[-1] for p in paths]
    assert len(set(names)) == len(names), f"duplicate part names in {model.name}"
    body = "\n".join(lines)
    plist = ", ".join(f'"{p}"' for p in paths)
    return f'''    public static final String[] {fn_name.upper()}_PARTS = {{{plist}}};

    public static TexturedModelData {fn_name}() {{
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
{body}
        return TexturedModelData.of(data, {model.tex[0]}, {model.tex[1]});
    }}
'''


# ----------------------------------------------------------------------------
# Software preview (orthographic splat renderer)
# ----------------------------------------------------------------------------

def _rot(v, pitch, yaw, roll):
    x, y, z = v
    # Rx then Ry then Rz (matches ModelPart: translate, rotZ, rotY, rotX applied to vertices innermost-first)
    cp, sp = math.cos(pitch), math.sin(pitch)
    y, z = y * cp - z * sp, y * sp + z * cp
    cy, sy = math.cos(yaw), math.sin(yaw)
    x, z = x * cy + z * sy, -x * sy + z * cy
    cr, sr = math.cos(roll), math.sin(roll)
    x, y = x * cr - y * sr, x * sr + y * cr
    return (x, y, z)


def entity_faces(model: Model):
    """Yield (corner origin, u_vec, v_vec, rect, img_index) in absolute model space."""
    out = []

    # explicit recursion with composed transforms
    def walk(part, parent_fn):
        def fn(p):
            p = _rot(p, *part.rot)
            p = (p[0] + part.pivot[0], p[1] + part.pivot[1], p[2] + part.pivot[2])
            return parent_fn(p)
        for b in part.boxes:
            x0, y0, z0 = b.x - b.infl, b.y - b.infl, b.z - b.infl
            x1, y1, z1 = b.x + b.w + b.infl, b.y + b.h + b.infl, b.z + b.d + b.infl
            R = face_rects(b)
            defs = {
                'front':  ((x0, y0, z0), (x1 - x0, 0, 0), (0, y1 - y0, 0)),
                'back':   ((x1, y0, z1), (-(x1 - x0), 0, 0), (0, y1 - y0, 0)),
                'right':  ((x0, y0, z1), (0, 0, -(z1 - z0)), (0, y1 - y0, 0)),
                'left':   ((x1, y0, z0), (0, 0, z1 - z0), (0, y1 - y0, 0)),
                'top':    ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, -(z1 - z0))),
                'bottom': ((x0, y1, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0)),
            }
            for face, (o, uvec, vvec) in defs.items():
                rect = R[face]
                if rect[2] <= 0 or rect[3] <= 0:
                    continue
                oo = fn(o)
                ou = fn((o[0] + uvec[0], o[1] + uvec[1], o[2] + uvec[2]))
                ov = fn((o[0] + vvec[0], o[1] + vvec[1], o[2] + vvec[2]))
                uu = tuple(a - c for a, c in zip(ou, oo))
                vv = tuple(a - c for a, c in zip(ov, oo))
                out.append((oo, uu, vv, rect))
        for c in part.children:
            walk(c, fn)
    for p in model.parts:
        walk(p, lambda q: q)
    return out


def splat(faces, tex: Image.Image, glow: Image.Image | None, size=(420, 520), yaw=0.55, pitch=0.12,
          scale=9.0, center=(0, 8, 0), bg=(24, 27, 33)):
    W, H = size
    zbuf = np.full((H, W), 1e9, dtype=np.float32)
    out = np.zeros((H, W, 3), dtype=np.float32)
    out[:] = bg
    T = np.asarray(tex.convert('RGBA'), dtype=np.float32)
    G = np.asarray(glow.convert('RGBA'), dtype=np.float32) if glow is not None else None
    cy, sy = math.cos(yaw), math.sin(yaw)
    cp, sp = math.cos(pitch), math.sin(pitch)
    for (o, uu, vv, rect) in faces:
        fx, fy, fw, fh = rect
        ss = 7
        us = (np.arange(fw * ss) + 0.5) / ss
        vs = (np.arange(fh * ss) + 0.5) / ss
        U, V = np.meshgrid(us, vs)
        px = o[0] + uu[0] * (U / fw) + vv[0] * (V / fh) - center[0]
        py = o[1] + uu[1] * (U / fw) + vv[1] * (V / fh) - center[1]
        pz = o[2] + uu[2] * (U / fw) + vv[2] * (V / fh) - center[2]
        # view from the front (-z) rotated by yaw around y, tilt by pitch
        x1 = px * cy + pz * sy
        z1 = -px * sy + pz * cy
        y1 = py * cp - z1 * sp
        z2 = py * sp + z1 * cp
        sx = (W / 2 + x1 * scale).astype(int)
        sy_ = (H / 2 + y1 * scale).astype(int)
        ok = (sx >= 0) & (sx < W) & (sy_ >= 0) & (sy_ < H)
        tx = (fx + np.clip(U.astype(int), 0, fw - 1))
        ty = (fy + np.clip(V.astype(int), 0, fh - 1))
        col = T[ty, tx, :3]
        a = T[ty, tx, 3]
        if G is not None:
            ga = G[ty, tx, 3] > 0
            col = np.where(ga[..., None], np.minimum(255, col * 1.35 + 30), col)
        # crude face lighting from face normal
        n = np.cross(uu, vv)
        nl = np.linalg.norm(n) + 1e-6
        n = n / nl
        nx = n[0] * cy + n[2] * sy
        nz = -n[0] * sy + n[2] * cy
        ny = n[1] * cp - nz * sp
        nz2 = n[1] * sp + nz * cp
        light = 0.62 + 0.38 * max(0.0, (-nz2 * 0.7 - ny * 0.5 + nx * -0.3))
        col = col * light
        idx = np.where(ok & (a > 0))
        for yy, xx, zz, c in zip(sy_[idx], sx[idx], z2[idx], col[idx]):
            if zz < zbuf[yy, xx]:
                zbuf[yy, xx] = zz
                out[yy, xx] = c
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGB')
