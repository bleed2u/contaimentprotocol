"""Read ExportFacility stdout, draw a plan and a textured cutaway. No client required."""
from pathlib import Path
import json,sys,math
from functools import lru_cache
import numpy as np
from PIL import Image,ImageDraw,ImageFont
root=Path(__file__).resolve().parents[1]
assets=root/'src/main/resources/assets/containment_protocol'
out=root/'docs/previews/environment'
out.mkdir(parents=True,exist_ok=True)
lines=Path(sys.argv[1]).read_text().splitlines()
profile,layout,seed=lines[0].split()
rooms=[]
cells={}
for line in lines[1:]:
    a=line.split()
    if a[0]=='room':
        rooms.append((a[1],a[2],*map(int,a[3:9]),a[-1]))
    else: cells[tuple(map(int,a[:3]))]=a[3],int(a[4])
def font(size):
    try:return ImageFont.truetype('DejaVuSans.ttf',size)
    except OSError:return ImageFont.load_default()
def draw_map():
    colors=dict(lab='#61b9db',adm='#bcaa8d',bio='#d57767',med='#4fd0bc',log='#dfb559',tec='#9299c8')
    x0=min(x for x,y,z in cells);z0=min(z for x,y,z in cells)
    k=10
    w=(max(x for x,y,z in cells)-x0+1)*k
    h=(max(z for x,y,z in cells)-z0+1)*k
    img=Image.new('RGB',(w+390,max(830,h+148)),'#101a24')
    d=ImageDraw.Draw(img)
    def loc(x,z):return (x-x0)*k+32,(z-z0)*k+90
    d.text((32,24),f'{profile}   /   {layout}     +     SEED {seed}',font=font(30),fill='#ebf2f6')
    for (x,y,z),(n,t) in cells.items():
        a,b=loc(x,z)
        if n.endswith(('_tile','_track','_hazard')) or n=='@step':
            m=colors.get(n[:3],'#ffffff')
            if n.endswith('_tile'):m=tuple(int(int(m[i:i+2],16)*.45) for i in [1,3,5])
            d.rectangle((a,b,a+k-1,b+k-1),fill=m)
    for (x,y,z),(n,t) in cells.items():
        a,b=loc(x,z)
        if n.endswith('_base'):d.rectangle((a,b,a+k-1,b+k-1),fill='#25313d')
        if n in ['@crate','@power','@terminal','@purge']:
            c={'@crate':'#ffdf62','@power':'#ff8355','@terminal':'#65ffd0','@purge':'#a4db8b'}[n]
            d.ellipse((a-2,b-2,a+12,b+12),fill=c,outline='#101a24',width=2)
        if n.startswith('@door'):d.rectangle((a,b,a+k,b+k),fill='#ee4562')
    for i,(label,suite,x,y,z,rx,rz,high,state) in enumerate(rooms):
        a,b=loc(x,z)
        d.text((a+5,b+5),str(i),anchor='mm',font=font(17),fill='white',stroke_width=3,stroke_fill='#17202c')
        d.text((w+69,90+36*i),label,fill=colors[label[:3].lower()],font=font(16))
        d.text((w+160,90+36*i),suite.replace('_',' '),fill='#e7eff7',font=font(15))
    for i,(text,color) in enumerate([('00   Entry / evacuation','#65ffd0'),('Sample storage','#ffdf62'),('Power','#ff8355'),('Card access','#ee4562'),('Stair flight','#ffffff')]):
        d.text((w+70,140+36*len(rooms)+i*29),text,fill=color,font=font(17))
    img.save(out/f'{profile}_{seed}.png')
draw_map()

@lru_cache(None)
def model(n):
    if n.startswith('@'):return None
    obj=json.loads((assets/f'models/block/env_{n}.json').read_text())
    path=next(iter(obj['textures'].values())).split(':')[1]
    tex=np.array(Image.open(assets/f'textures/{path}.png').convert('RGB'))
    return tex,obj.get('elements',[{'from':[0,0,0],'to':[16]*3}])

def cutaway(index):
    label,suite,cx,cy,cz,rx,rz,high,state=rooms[index]
    W,H=1600,1200
    scale=1370/((rx+rz+1)*1.415)
    yaw=.70
    pitch=.67
    c,s=math.cos(yaw),math.sin(yaw)
    cp,sp=math.cos(pitch),math.sin(pitch)
    img=np.zeros((H,W,3),dtype=np.uint8)
    img[:]=[19,28,39]
    depth=np.full((H,W),-1e5)
    def project(x,y,z):
        return np.array([W/2+(c*x-s*z)*scale,H*.56+(sp*(s*x+c*z)-cp*y)*scale,cp*(s*x+c*z)+sp*y])
    def face(o,u,v,uv,tex,light):
        q=np.array([o,o+u,o+v,o+u+v])
        x0,y0=np.maximum(np.floor(q[:,:2].min(axis=0)).astype(int),0)
        x1,y1=np.minimum(np.ceil(q[:,:2].max(axis=0)).astype(int),[W,H])
        if x1<=x0 or y1<=y0:return
        y,x=np.mgrid[y0:y1,x0:x1]
        dx=x+.5-o[0];dy=y+.5-o[1]
        det=u[0]*v[1]-u[1]*v[0]
        a=(dx*v[1]-dy*v[0])/det
        b=(dy*u[0]-dx*u[1])/det
        z=o[2]+a*u[2]+b*v[2]
        mask=(a>=0)&(a<1)&(b>=0)&(b<1)&(depth[y,x]<z)
        xx,yy=x[mask],y[mask]
        depth[yy,xx]=z[mask]
        tx=((uv[0]+a[mask]*(uv[2]-uv[0]))*tex.shape[1]/16).astype(int)
        ty=((uv[1]+b[mask]*(uv[3]-uv[1]))*tex.shape[0]/16).astype(int)
        img[yy,xx]=np.minimum(tex[ty,tx]*light,255)
    # Crop adjacent corridors and hide front shell walls, retaining the partitions.
    valid=lambda x,z: abs(x)<=rx and abs(z)<=rz and (cx+x,cy,cz+z) in cells
    for (px,py,pz),(n,t) in cells.items():
        x,y,z=px-cx,py-cy,pz-cz
        if not valid(x,z) or y<0 or y>=min(high,5):continue
        if n.startswith("@") or n in ("pipe","cable","wire_drop","hatch","fan_grate"):continue
        if n.endswith(("_base","_wall","_stripe","_frame","_crack")) and (not valid(x+1,z) or not valid(x,z+1)) and x!=-rx and z!=-rz:continue
        tex,els=model(n)
        def pos(ijk):
            a,h,b=ijk
            for i in range(t):a,b=16-b,a
            return project(x-.5+a/16,y-1+h/16,z-.5+b/16)
        for el in els:
            i,j,k=el['from'];I,J,K=el['to']
            for side,start,end,bot in [('up',(i,J,k),(I,J,k),(i,J,K)),('south',(I,J,K),(i,J,K),(I,j,K)),('north',(i,J,k),(I,J,k),(i,j,k)),('east',(I,J,k),(I,J,K),(I,j,k)),('west',(i,J,K),(i,J,k),(i,j,K))]:
                actual='up' if side=='up' else ['south','west','north','east'][(['south','west','north','east'].index(side)+t)%4]
                if actual in ('north','west'):continue
                uv=el.get('faces',{}).get(side,{}).get('uv',[0,0,16,16])
                o=pos(start)
                face(o,pos(end)-o,pos(bot)-o,uv,tex,dict(up=1.04,south=.90,east=.70)[actual])
    sheet=Image.fromarray(img)
    d=ImageDraw.Draw(sheet)
    d.text((44,38),f'{profile}   /   {label}    {suite}',font=font(29),fill='#e8f8fe')
    d.text((44,82),f'SEED {seed}    +    {state}    /    STATIC CUTAWAY',font=font(17),fill='#72c6d5')
    sheet.save(out/f'{profile}_{seed}_{label}.png')
for arg in sys.argv[2:]:cutaway(int(arg))
