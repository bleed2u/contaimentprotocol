"""Exports every organism as a Blockbench project folder: tools/blockbench/<bio_xx>/
   <bio_xx>.bbmodel (geometry + embedded texture + idle/walk/attack/hurt/death animations),
   <bio_xx>.png, <bio_xx>_glow.png, animations.json (state notes used by BioModels.java).
Geometry/UV come from the same cpgen model description that generates GeneratedModels.java, so they never diverge."""
import os, sys, io, json, uuid, math, base64, shutil
sys.path.insert(0, os.path.dirname(__file__))
from cpgen.core import *
from cpgen import mobs

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
OUT = f"{ROOT}/tools/blockbench"
TEX = f"{ROOT}/src/main/resources/assets/containment_protocol/textures/entity"

STATE_NOTES = {
    "bio_01": "Observer: FROZEN (state 1) = statue pose, no limb motion; BURST (2) = stop-motion gait at 2 fps; STRIKE (3) = claws forward; STALK (0) = head tilt tracking.",
    "bio_02": "Echo: HIDE/MIMIC/LURE/HUNT; head tilts while mimicking, sprint only in HUNT.",
    "bio_03": "Blind: WANDER/SEARCH/STRIKE/GUARD; climbs walls in SEARCH/STRIKE (isClimbing).",
    "bio_04": "Loader: PATROL slow, INVESTIGATE, CHASE, THROW (arm wind-up), SMASH (door hits).",
    "bio_05": "Hollow: POSE (variant 0-3 statue poses), COPY (mirrors watcher), SHIFT, LUNGE.",
    "bio_07": "Incubator: DORMANT/ALERT/SPAWNING; ceiling variant flips the model 180 degrees.",
    "bio_08": "Carrier: STAFF (human idle), DOORS, STRIKE, FLEE, EXPOSED (scanner reveal, glowing).",
}

def abs_pivots(model):
    res = {}
    def walk(p, base):
        ap = (base[0] + p.pivot[0], base[1] + p.pivot[1], base[2] + p.pivot[2])
        res[id(p)] = ap
        for c in p.children: walk(c, ap)
    for p in model.parts: walk(p, (0, 0, 0))
    return res

def kf(channel, t, x, y, z, interp="catmullrom"):
    return {"channel": channel, "data_points": [{"x": x, "y": y, "z": z}], "uuid": str(uuid.uuid4()), "time": t, "color": -1, "interpolation": interp}

def animations(groups):
    """groups: name -> uuid. Generic per-limb clips; BioModels.java adds the state-specific behaviour."""
    def clip(name, length, loop, fn):
        an = {}
        for gname, gid in groups.items():
            keys = fn(gname)
            if keys: an[gid] = {"name": gname, "type": "bone", "keyframes": keys}
        return {"uuid": str(uuid.uuid4()), "name": name, "loop": loop, "override": False, "length": length, "snapping": 24,
                "selected": False, "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "", "animators": an}
    def idle(n):
        if n in ("body", "torso"): return [kf("position", 0, 0, 0, 0), kf("position", 1, 0, 0.3, 0), kf("position", 2, 0, 0, 0)]
        if n == "head": return [kf("rotation", 0, 0, 0, 0), kf("rotation", 1, 2, 4, 0), kf("rotation", 2, 0, 0, 0)]
    def walk(n):
        if n.startswith(("leg_l", "arm_r")) and not n[-1].isdigit(): return [kf("rotation", 0, 30, 0, 0), kf("rotation", 0.5, -30, 0, 0), kf("rotation", 1, 30, 0, 0)]
        if n.startswith(("leg_r", "arm_l")) and not n[-1].isdigit(): return [kf("rotation", 0, -30, 0, 0), kf("rotation", 0.5, 30, 0, 0), kf("rotation", 1, -30, 0, 0)]
    def attack(n):
        if n.startswith("arm") and not n[-1].isdigit(): return [kf("rotation", 0, 0, 0, 0), kf("rotation", 0.2, -95, 0, 0), kf("rotation", 0.5, 20, 0, 0), kf("rotation", 0.8, 0, 0, 0)]
        if n in ("body", "torso"): return [kf("rotation", 0, 0, 0, 0), kf("rotation", 0.2, 12, 0, 0), kf("rotation", 0.8, 0, 0, 0)]
    def hurt(n):
        if n in ("body", "torso"): return [kf("rotation", 0, 0, 0, 0), kf("rotation", 0.1, -10, 0, 5), kf("rotation", 0.4, 0, 0, 0)]
    def death(n):
        if n in ("body", "torso"): return [kf("rotation", 0, 0, 0, 0), kf("rotation", 1.2, -80, 0, 0)]
        if n == "head": return [kf("rotation", 0, 0, 0, 0), kf("rotation", 1.2, 25, 0, 15)]
    return [clip("idle", 2, "loop", idle), clip("walk", 1, "loop", walk), clip("attack", 0.8, "once", attack),
            clip("hurt", 0.4, "once", hurt), clip("death", 1.2, "hold", death)]

def export(name, model, tex, glow):
    folder = f"{OUT}/{name}"
    os.makedirs(folder, exist_ok=True)
    piv = abs_pivots(model)
    els, groups = [], {}
    def group(p):
        ap = piv[id(p)]
        gid = str(uuid.uuid4()); groups[p.name] = gid
        kids = []
        for b in p.boxes:
            eid = str(uuid.uuid4())
            fx, fy, fz = ap[0] + b.x, 24 - (ap[1] + b.y + b.h), ap[2] + b.z
            els.append({"name": p.name + "_cube", "box_uv": True, "rescale": False, "locked": False, "render_order": "default",
                        "allow_mirror_modeling": True, "from": [fx, fy, fz], "to": [fx + b.w, fy + b.h, fz + b.d], "autouv": 0, "color": 0,
                        "origin": [ap[0], 24 - ap[1], ap[2]], "uv_offset": [b.uv[0], b.uv[1]], "inflate": b.infl, "type": "cube", "uuid": eid})
            kids.append(eid)
        kids += [group(c) for c in p.children]
        return {"name": p.name, "origin": [ap[0], 24 - ap[1], ap[2]],
                "rotation": [-math.degrees(p.rot[0]), -math.degrees(p.rot[1]), math.degrees(p.rot[2])],
                "color": 0, "uuid": gid, "export": True, "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": kids}
    outl = [group(p) for p in model.parts]
    def b64(img):
        buf = io.BytesIO(); img.save(buf, 'PNG'); return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode()
    def texture(img, nm, i):
        return {"path": "", "name": nm, "folder": "", "namespace": "", "id": str(i), "particle": False, "render_mode": "default",
                "visible": True, "mode": "bitmap", "saved": True, "uuid": str(uuid.uuid4()), "source": b64(img)}
    data = {"meta": {"format_version": "4.5", "creation_time": 0, "model_format": "modded_entity", "box_uv": True},
            "name": name, "model_identifier": name, "visible_box": [1, 1, 0], "variable_placeholders": "",
            "resolution": {"width": model.tex[0], "height": model.tex[1]}, "elements": els, "outliner": outl,
            "textures": [texture(tex, name + ".png", 0), texture(glow, name + "_glow.png", 1)],
            "animations": animations(groups)}
    json.dump(data, open(f"{folder}/{name}.bbmodel", "w"), indent=1)
    tex.save(f"{folder}/{name}.png"); glow.save(f"{folder}/{name}_glow.png")
    json.dump({"model": name, "texture_size": list(model.tex), "parts": sorted(groups),
               "states": STATE_NOTES.get(name, "see BioModels.java"),
               "clips": ["idle", "walk", "attack", "hurt", "death"],
               "note": "Generated by tools/export_bbmodels.py from tools/cpgen/mobs.py; edit the generator or re-import changes there."},
              open(f"{folder}/animations.json", "w"), indent=1, ensure_ascii=False)
    print(name, len(els), "cubes")

for name, fn in mobs.ALL.items():
    if name == "protective_mask": continue
    m = fn(); pack(m)
    tex, glow = render_textures(m)
    export(name, m, tex, glow)
