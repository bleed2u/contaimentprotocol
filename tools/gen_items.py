import os, sys, json
sys.path.insert(0, os.path.dirname(__file__))
from cpgen.items import *
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
A = f"{ROOT}/src/main/resources/assets/containment_protocol"
os.makedirs(f"{A}/textures/item/model", exist_ok=True)
os.makedirs(f"{A}/models/item/model", exist_ok=True)
os.makedirs(f"{A}/models/item", exist_ok=True)
for name, (fn, display, seed, tex, kw) in MODELS.items():
    boxes = fn()
    img, elements = build(name, boxes, tex, seed)
    img.save(f"{A}/textures/item/model/{name}.png")
    model = {"textures": {"0": f"containment_protocol:item/model/{name}", "particle": f"containment_protocol:item/model/{name}"},
             "elements": elements, "display": display}
    json.dump(model, open(f"{A}/models/item/model/{name}.json", 'w'), indent=1)
print(len(MODELS), 'models')

def ref(n): return f"containment_protocol:item/model/{n}"
def write(item, data): json.dump(data, open(f"{A}/models/item/{item}.json", 'w'), indent=1)

# plain 3D items
for n in ['medkit', 'protective_mask', 'suppression_device', 'reinforced_container', 'access_card_1', 'access_card_2', 'access_card_3',
          'sample_tissue', 'sample_blood', 'sample_parasite', 'sample_organ', 'sample_infected_core', 'sample_primary_culture',
          'sample_reactor', 'research_log_01', 'research_log_02', 'incident_report_01', 'security_memo_01']:
    write(n, {"parent": ref(n)})
# flashlight: NBT "On" toggles model
write('flashlight', {"parent": ref('flashlight_off'), "overrides": [{"predicate": {"containment_protocol:on": 1}, "model": ref('flashlight_on')}]})
# animated radar: while the sensor is on cooldown the sweep frame follows world time
for dev, count in (('motion_detector', 4), ('field_scanner', 4)):
    ov = [{"predicate": {"containment_protocol:sweep": (i + 1) / 10.0}, "model": ref(f"{dev}_f{i}")} for i in range(count)]
    write(dev, {"parent": ref(f"{dev}_f0"), "overrides": ov})
write('noise_lure', {"parent": ref('noise_lure'), "overrides": [{"predicate": {"containment_protocol:sweep": 0.1}, "model": ref('noise_lure_active')}]})
