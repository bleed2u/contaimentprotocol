"""Check the shipped resources, including geometry against the server manifest."""
from pathlib import Path
from PIL import Image
import json,sys
root=Path(__file__).resolve().parents[1]/'src/main/resources'
ns='containment_protocol'
assets=root/'assets'/ns
def read(f):return json.loads(f.read_text())
data=read(root/'environment.json')
langs=[read(assets/f'lang/{code}.json') for code in ['en_us','ru_ru']]
models=set()
for name,entry in data.items():
    n='env_'+name
    model=ns+':block/'+n
    for lang in langs: assert lang[f'block.{ns}.{n}'].strip()
    states=read(assets/f'blockstates/{n}.json')['variants']
    assert read(assets/f'models/item/{n}.json')['parent']==model
    assert read(root/f'data/{ns}/loot_tables/blocks/{n}.json')['pools'][0]['entries'][0]['name']==ns+':'+n
    block=read(assets/f'models/block/{n}.json')
    assert block['parent'] in ['minecraft:block/block','minecraft:block/cube_all']
    if not entry['boxes']:
        assert states=={'':{'model':model}}
        assert block['textures']['all']==model
        with Image.open(assets/f'textures/block/{n}.png') as img: img.verify()
        continue
    for i,f in enumerate(['south','west','north','east']):
        assert states['facing='+f]=={'model':model,'y':90*i}
    assert len(states)==4
    assert block['textures']['0']==block['textures']['particle']==ns+':block/model/'+n
    tex=Image.open(assets/f'textures/block/model/{n}.png').convert('RGBA')
    els=block['elements']
    assert sorted(e['from']+e['to'] for e in els)==sorted(entry['boxes'])
    models.add(tuple(sorted(tuple(e['from']+e['to']) for e in els)))
    for e in els:
        assert all(0<=a<b<=16 for a,b in zip(e['from'],e['to']))
        assert len(e['faces'])==6
        for face in e['faces'].values():
            x,y,u,v=face['uv']
            assert face['texture']=='#0' and 0<=x<u<=16 and 0<=y<v<=16
            assert tex.crop(tuple(round(a*tex.width/16) for a in (x,y,u,v))).getchannel('A').getextrema()[0]>0,n
if len(sys.argv)>1:
    names=set(Path(sys.argv[1]).read_text().splitlines()[1].strip('[]').split(', '))
    assert set(data)=={n for n in names if not n.startswith('@')},set(data)^names
print(len(data),'blocks checked,',len(models),'distinct cuboid sets')
