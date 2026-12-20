import os, sys, json, random
sys.path.insert(0, os.path.dirname(__file__))
from cpgen.items import *
from cpgen.core import MATS, paint_face
from PIL import Image
import numpy as np
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
A = f"{ROOT}/src/main/resources/assets/containment_protocol"
os.makedirs(f"{A}/textures/block/model", exist_ok=True)

DISP = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.6, 0.6, 0.6]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.35, 0.35, 0.35]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.38, 0.38, 0.38]},
}


def emit(name, boxes, seed):
    img, els = build(name, boxes, (256, 256), seed)
    img.save(f"{A}/textures/block/model/{name}.png")
    json.dump({"textures": {"0": f"containment_protocol:block/model/{name}", "particle": f"containment_protocol:block/model/{name}"},
               "elements": els, "display": DISP}, open(f"{A}/models/block/{name}.json", 'w'), indent=1)


def terminal():
    return [
        IB((1, 0, 1), (15, 3, 15), 'i_dark'),                                  # plinth
        IB((2, 3, 2), (14, 9, 14), 'i_steel'),                                 # cabinet
        IB((2.5, 9, 2.5), (13.5, 10, 13.5), 'i_dark'),
        IB((3, 10, 6.5), (13, 15.5, 9.5), 'i_dark'),                            # monitor body
        IB((3.6, 10.8, 5.9), (12.4, 14.9, 6.6), 'i_screen', [('north', 'radar', 1, 3)]),   # screen north
        IB((3.6, 10.8, 9.4), (12.4, 14.9, 10.1), 'i_screen', [('south', 'radar', 2, 2)]),  # screen south
        IB((6, 9.5, 7.2), (10, 10.5, 8.8), 'i_steel'),                          # neck
        IB((3, 6.5, 1.4), (13, 8.5, 2.0), 'i_dark', [('north', 'bars', 4)]),    # keyboard strip north
        IB((3, 6.5, 14.0), (13, 8.5, 14.6), 'i_dark', [('south', 'bars', 4)]),
        IB((10.5, 4, 1.4), (12.5, 5.2, 2.0), 'i_led_g'), IB((3.5, 4, 14.0), (5.5, 5.2, 14.6), 'i_led_g'),
        IB((1, 3.5, 4), (2, 8.5, 12), 'i_yellow'), IB((14, 3.5, 4), (15, 8.5, 12), 'i_yellow'),
    ]


def camera():
    return [
        IB((4, 12, 4), (12, 16, 12), 'i_steel'),                                # mount plate
        IB((7, 9.5, 7), (9, 12, 9), 'i_dark'),                                  # arm
        IB((4.5, 5.5, 2.5), (11.5, 10.5, 13.5), 'i_dark'),                      # body
        IB((5, 6, 0.8), (11, 10, 2.5), 'i_black'),                              # lens barrel (north)
        IB((6, 7, 0.4), (10, 9, 0.9), 'i_led_r'),                               # lens
        IB((5, 10.5, 4), (11, 11.2, 12), 'i_steel'),                            # sun shade
        IB((9.5, 8.5, 12.5), (10.5, 9.5, 13.8), 'i_led_r'),
    ]


def emergency_light(on):
    return [
        IB((3, 14, 3), (13, 16, 13), 'i_dark'),
        IB((4, 12.5, 4), (12, 14, 12), 'i_steel'),
        IB((5, 6.5, 5), (11, 12.5, 11), 'i_led_r' if on else 'i_dark'),
        IB((4.4, 6.0, 4.4), (11.6, 6.6, 11.6), 'i_dark'),
        IB((4.2, 6.5, 4.2), (4.8, 12.5, 11.8), 'i_black'), IB((11.2, 6.5, 4.2), (11.8, 12.5, 11.8), 'i_black'),
        IB((4.2, 6.5, 4.2), (11.8, 12.5, 4.8), 'i_black'), IB((4.2, 6.5, 11.2), (11.8, 12.5, 11.8), 'i_black'),
    ]


def power_switch(on):
    return [
        IB((2, 0, 2), (14, 16, 5), 'i_steel'),                                  # cabinet (north wall)
        IB((3, 2, 5), (13, 14, 6), 'i_dark'),                                   # panel
        IB((7, 3, 6), (9, 9, 7), 'i_black'),                                    # lever slot
        IB((7.2, 5.5 if not on else 8.5, 7), (8.8, 6.5 if not on else 9.5, 10.5), 'i_yellow'),  # lever (throw)
        IB((6.4, 3, 6), (9.6, 5, 7.6), 'i_steel'),
        IB((4, 11, 6), (6, 13, 7), 'i_led_g' if on else 'i_led_r'),
        IB((10, 11, 6), (12, 13, 7), 'i_led_r' if not on else 'i_black'),
        IB((4, 3, 6), (6, 9, 6.6), 'i_dark', [('south', 'bars', 5 if on else 1)]),
        IB((10, 3, 6), (12, 9, 6.6), 'i_dark', [('south', 'bars', 2)]),
        IB((2, 0, 5), (14, 1.5, 7), 'i_yellow', [('south', 'hazard')]),
    ]


def console():
    return [
        IB((0, 0, 0), (16, 4, 16), 'i_dark'),
        IB((1, 4, 1), (15, 10, 15), 'i_steel'),
        IB((1, 10, 1), (15, 11, 15), 'i_yellow', [('up', 'hazard')]),
        IB((2, 11, 2), (14, 13, 8), 'i_dark'),
        IB((2.6, 12.0, 2.6), (13.4, 12.6, 7.4), 'i_screen', [('up', 'radar', 3, 4)]),
        IB((3, 11, 9), (7, 16, 13), 'i_glass'),                                 # purifier flask
        IB((3.6, 11.5, 9.6), (6.4, 14, 12.4), 'i_reactor'),
        IB((9, 11, 9), (13, 13, 13), 'i_orange'),                               # big red button housing
        IB((10, 13, 10), (12, 14.5, 12), 'i_led_r'),
        IB((1, 6, 0.4), (15, 9, 1), 'i_dark', [('north', 'bars', 5)]),
        IB((4, 4.5, 15), (12, 8, 15.6), 'i_white', [('south', 'biohazard')]),
    ]


def biomass_node():
    r = random.Random(5)
    els = [IB((2, 0, 2), (14, 6, 14), 'i_tissue'), IB((4, 6, 4), (12, 12, 12), 'i_organ'), IB((6, 12, 6), (10, 16, 10), 'i_tissue'),
           IB((6.5, 5, 5.5), (9.5, 11, 6.2), 'i_core'), IB((6.5, 5, 9.8), (9.5, 11, 10.5), 'i_core'),
           IB((5.5, 5, 6.5), (6.2, 11, 9.5), 'i_core'), IB((9.8, 5, 6.5), (10.5, 11, 9.5), 'i_core')]
    for _ in range(6):
        x, z = r.uniform(0, 12), r.uniform(0, 12); s = r.uniform(2, 4)
        els.append(IB((x, 0, z), (x + s, r.uniform(3, 8), z + s), r.choice(['i_tissue', 'i_organ'])))
    return els


emit('facility_terminal', terminal(), 51)
emit('facility_camera', camera(), 52)
emit('emergency_light_off', emergency_light(False), 53)
emit('emergency_light_on', emergency_light(True), 54)
emit('facility_power_switch_off', power_switch(False), 55)
emit('facility_power_switch_on', power_switch(True), 56)
emit('genesis_purification_console', console(), 57)
emit('biomass_node', biomass_node(), 58)

# biomass growth: a procedural 16x16 organic cube texture
rng = random.Random(59)
m = MATS['flesh_wet']
tex = np.zeros((16, 16, 4), dtype=np.uint8)
rgba, g = paint_face(m, 16, 16, rng)
from PIL import Image as I
I.fromarray(rgba, 'RGBA').save(f"{A}/textures/block/model/biomass_growth.png")
json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": "containment_protocol:block/model/biomass_growth"}},
          open(f"{A}/models/block/biomass_growth.json", 'w'))
print('blocks ok')
