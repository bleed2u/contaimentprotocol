import subprocess,sys,json,os
from pathlib import Path
from PIL import Image,ImageDraw
root=Path(__file__).resolve().parents[1]
assets=root/'src/main/resources'
data=json.loads((assets/'environment.json').read_text())
out=root/'docs/previews/environment'
out.mkdir(parents=True,exist_ok=True)
for group in sorted(set(d['group'] for d in data.values())):
    names=['env_'+n for n,d in data.items() if d['group']==group]
    if group=='architecture':
        sheet=Image.new('RGB',(1000,600),'#18242d')
        for i,n in enumerate(names):
            x,y=i%10*100,i//10*100
            sheet.paste(Image.open(assets/f'assets/containment_protocol/textures/block/{n}.png').resize((76,76),0),(x+12,y))
            ImageDraw.Draw(sheet).text((x+12,y+78),n[4:],fill='white')
        sheet.save(out/'architecture.png')
    else:
        subprocess.run([sys.executable,str(root/'tools/preview_items.py'),str(out/(group+'.png')),*names],
                       env=dict(os.environ,SUB='block',SUB2='block/model'),check=True)
