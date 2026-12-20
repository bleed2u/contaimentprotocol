import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from cpgen.core import *
from cpgen import mobs
from PIL import Image, ImageDraw

out = sys.argv[1] if len(sys.argv) > 1 else '/tmp/mobs_preview.png'
names = sys.argv[2:] or list(mobs.ALL)
tiles = []
for n in names:
    m = mobs.ALL[n]()
    pack(m)
    tex, glow = render_textures(m)
    faces = entity_faces(m)
    big = n in ('bio_07', 'bio_09')
    img = splat(faces, tex, glow, size=(300, 360), yaw=0.6, pitch=0.15, scale=3.2 if n == 'bio_09' else (5.2 if big else 7.0),
                center=(0, 4 if n != 'bio_09' else -2, 0))
    d = ImageDraw.Draw(img); d.text((6, 6), n, fill=(255, 255, 255))
    tiles.append(img)
cols = min(5, len(tiles)); rows = (len(tiles) + cols - 1) // cols
sheet = Image.new('RGB', (cols * 300, rows * 360))
for i, t in enumerate(tiles):
    sheet.paste(t, ((i % cols) * 300, (i // cols) * 360))
sheet.save(out)
print('saved', out)
