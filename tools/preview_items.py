import sys, os, json
sys.path.insert(0, os.path.dirname(__file__))
from cpgen.core import splat
from PIL import Image, ImageDraw
A = os.path.abspath(os.path.join(os.path.dirname(__file__), '..')) + "/src/main/resources/assets/containment_protocol"
SUB = os.environ.get("SUB", "item/model"); SUB2 = os.environ.get("SUB2", "item/model")
names = sys.argv[2:]
tiles = []
for n in names:
    m = json.load(open(f"{A}/models/{SUB}/{n}.json"))
    tex = Image.open(f"{A}/textures/{SUB2}/{n}.png"); TW = tex.width
    faces = []
    for el in m["elements"]:
        x0, y0, z0 = el["from"]; x1, y1, z1 = el["to"]
        ya, yb = 16 - y1, 16 - y0
        defs = {
            'north': ((x0, ya, z0), (x1 - x0, 0, 0), (0, yb - ya, 0)),
            'south': ((x1, ya, z1), (-(x1 - x0), 0, 0), (0, yb - ya, 0)),
            'west':  ((x0, ya, z1), (0, 0, -(z1 - z0)), (0, yb - ya, 0)),
            'east':  ((x1, ya, z0), (0, 0, z1 - z0), (0, yb - ya, 0)),
            'up':    ((x0, ya, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0)),
            'down':  ((x0, yb, z1), (x1 - x0, 0, 0), (0, 0, -(z1 - z0))),
        }
        for f, (o, u, v) in defs.items():
            uv = el["faces"][f]["uv"]; k = TW / 16
            r = (int(round(uv[0] * k)), int(round(uv[1] * k)), int(round((uv[2] - uv[0]) * k)), int(round((uv[3] - uv[1]) * k)))
            if r[2] > 0 and r[3] > 0: faces.append((o, u, v, r))
    img = splat(faces, tex, None, size=(300, 300), yaw=3.14159 - 0.6, pitch=0.25, scale=15.0, center=(8, 8, 8))
    ImageDraw.Draw(img).text((6, 6), n, fill=(255, 255, 255)); tiles.append(img)
cols = min(4, len(tiles)); rows = (len(tiles) + cols - 1) // cols
sh = Image.new('RGB', (cols * 300, rows * 300))
for i, t in enumerate(tiles): sh.paste(t, ((i % cols) * 300, (i // cols) * 300))
sh.save(sys.argv[1])
