"""Run from any directory. Geometry, textures and server shapes share one definition."""
from pathlib import Path
import json, zlib
from PIL import Image, ImageDraw
from cpgen.items import IB, build, mat

ROOT = Path(__file__).resolve().parents[1]/'src/main/resources'
NS = 'containment_protocol'
A = ROOT/'assets'/NS
D = ROOT/'data'/NS
langs = {k:json.loads((A/f'lang/{k}.json').read_text()) for k in ['en_us','ru_ru']}
registry = {}
mat('i_enamel',(164,192,196),var=.025,blotch=.04)
mat('i_cyan',(40,144,158),var=.04)
mat('i_frost',(116,213,221),var=.03, stripe=((210,245,245),6,1))
mat('i_pad',(58,84,104),var=.04)
mat('i_wood',(156,112,78),var=.05,stripe=((139,94,64),4,1))

def write(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2 if 'lang' in path.parts else None)+'\n')

def b(x,y,z,X,Y,Z,m='dark',*decor):
    assert 0<=x<X<=16 and 0<=y<Y<=16 and 0<=z<Z<=16
    return IB((x,y,z),(X,Y,Z),'i_'+m,decor)

def emit(name,ru,boxes,group='equipment',light=0,english=None):
    assert name not in registry
    key='env_'+name
    model=NS+':block/'+key
    for k,lang in langs.items():
        lang[f'block.{NS}.{key}']=ru if k=='ru_ru' else english or name.replace('_',' ').title()
    if boxes:
        img,els=build(name,boxes,(256,256),zlib.crc32(name.encode()))
        tex=NS+':block/model/'+key
        img.save(A/f'textures/block/model/{key}.png')
        write(A/f'models/block/{key}.json',{'parent':'minecraft:block/block','textures':{'0':tex,'particle':tex},'elements':els,
            'display':{'gui':{'rotation':[30,225,0],'scale':[.63]*3}}})
        variants={'facing='+f:{'model':model,'y':90*i} for i,f in enumerate(['south','west','north','east'])}
    else:
        write(A/f'models/block/{key}.json',{'parent':'minecraft:block/cube_all','textures':{'all':model}})
        variants={'':{'model':model}}
    write(A/f'blockstates/{key}.json',{'variants':variants})
    write(A/f'models/item/{key}.json',{'parent':model})
    write(D/f'loot_tables/blocks/{key}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':NS+':'+key}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
    registry[name]=dict(group=group,light=light,boxes=[list(e.fr+e.to) for e in boxes])

def furniture(n,r,*parts): emit(n,r,parts,'furniture')
def prop(n,r,*parts): emit(n,r,parts,'prop')
def unit(n,r,*parts): emit(n,r,parts)
def legs(h=14,margin=1,m='steel'):
    return [b(x,0,z,x+2,h,z+2,m) for x in (margin,14-margin) for z in (margin,14-margin)]

# Work surfaces end at 16 so a single baked tabletop model sits flush.
for i,(name,ru,color) in enumerate([
    ('desk','Письменный стол','wood'),('counter','Стойка регистрации','enamel'),
    ('lab','Лабораторный стол','white'),('medical','Медицинский стол','cyan'),
    ('side','Прикроватная тумба','enamel'),('table','Обеденный стол','wood'),
    ('toolbench','Верстак','steel')]):
    parts=[b(0,14,0,16,16,16,color)]
    if i==5:
        parts += [b(6,1,6,10,14,10,'steel'),b(2,0,2,14,1,14)]
    elif i==4:
        parts += [b(1,0,1,15,14,14),*[b(2,y,14,14,y+5,15,'white') for y in (2,8)],
                  *[b(6,y,15,10,y+1,16,'steel') for y in (5,11)]]
    else:
        parts+=legs()+[b(3,10,1,13,14,3)]
        if i in (0,2,3):
            parts += [b(3,5 if i==0 else 1,3,8,14,14,color),b(4,11,14,7,12,15)]
        if i==1: parts += [b(1,1,3,15,14,5,'pad'),b(1,11,5,15,12,6,'cyan')]
        if i==2: parts += [b(8,1,3,13,14,14,'enamel'),b(9,11,14,12,12,15)]
        if i==3: parts += [b(8,4,3,13,5,13,'steel')]
        if i==6: parts += [b(1,3,3,15,5,13),b(3,12,13,13,14,15,'yellow')]
    furniture(name,ru,*parts)

for i,(n,r) in enumerate([('chair','Офисное кресло'),('operator','Кресло оператора'),('patient','Кресло пациента'),('stool','Лабораторный табурет')]):
    parts=[b(3,6,3,13,8,13,'cyan' if i==2 else 'pad'),b(7,2,7,9,6,9,'steel'),
           b(2,1,7,14,2,9,'steel'),b(7,1,2,9,2,14,'steel')]
    parts += [b(x,0,z,x+2,1,z+2,'rubber') for x,z in [(2,7),(12,7),(7,2),(7,12)]]
    if i!=3:
        parts += [b(3,7,1,13,14+i%2,3,'pad'),b(4,11,3,12,13,3.5,'cyan' if i==1 else 'steel')]
        for x in [2,13]: parts += [b(x,6,5,x+1,10,7,'steel'),b(x-.5,10,4,x+1.5,11,12)]
    if i==1: parts += [b(5,15,1,11,16,4,'rubber')]
    if i==2: parts += [b(4,3,12,12,4,16,'enamel')]
    furniture(n,r,*parts)
furniture('bench','Скамья',*legs(6),b(0,6,2,16,8,14,'pad'),b(0,8,1,16,13,3,'pad'))
furniture('fallen','Опрокинутое кресло',b(1,0,3,8,2,13,'pad'),b(8,0,3,10,10,13,'pad'),b(10,4,7,15,6,9,'steel'),b(14,0,7,16,10,9),b(14,4,2,16,6,14))
for i,(n,r) in enumerate([('cabinet','Шкаф'),('file','Картотека'),('locker','Шкафчик персонала'),('open_locker','Открытый шкафчик'),('shelf','Архивный стеллаж'),('med_cabinet','Аптечный шкаф')]):
    p=[b(1,0,0,15,16,2),b(1,0,2,2,16,12,'steel'),b(14,0,2,15,16,12,'steel')]
    if i in (3,4):
        for y in (0,7,15): p += [b(2,y,2,14,y+1,12,'steel')]
        for j,x in enumerate([3,5,7,9]):
            p += [b(x,8,4,x+1.8,14,11,['folder','paper','cyan','red'][j])]
        if i==3: p += [b(1,0,12,8,16,13,'pad'),b(14,0,12,15,16,16,'steel')]
        else: p += [b(4,1,3,12,6,11,'folder')]
    elif i==1:
        for y in range(0,16,4): p+=[b(2,y,2,14,y+3.8,12,'steel'),b(6,y+2,12,10,y+3,13,'paper')]
    else:
        p+=[b(2,0,2,14,16,12,'steel'),b(2,1,12,8,15,13,'enamel'),b(8.2,1,12,14,15,13,'white'),b(7,6,13,9,9,14)]
        if i==2: p += [b(3,y,13,7,y+.5,13.3) for y in (11,12,13)]
        if i==5: p += [b(10,10,13,13,11,13.2,'red'),b(11,9,13,12,12,13.2,'red')]
    furniture(n,r,*p)

for i,(n,r) in enumerate([('head','Койка • изголовье'),('foot','Койка • изножье'),('surgery','Операционный стол • верх'),('extension','Операционный стол • низ')]):
    p=legs(6) if i<2 else [b(3,0,3,13,2,13),b(6,2,5,10,6,11,'steel')]
    p += [b(1,6,0,15,7,16,'steel'),b(2,7,0,14,9,16,'enamel' if i<2 else 'pad')]
    if i==0:p+=[b(3,9,1,13,11,6,'white'),b(1,9,0,15,13,1,'cyan')]
    if i==1:p+=[b(1,9,15,15,11,16,'white')]
    if i==2:p+=[b(x,7,3,x+2,9,14,'cyan') for x in (0,14)]
    if i==3:p+=[b(7,9,1,9,9.3,16,'rubber')]
    furniture(n,r,*p)
furniture('screen','Ширма',b(2,0,4,4,1,12),b(12,0,4,14,1,12),b(2,1,7,3,16,8,'steel'),b(13,1,7,14,16,8,'steel'),b(3,3,7,13,16,8,'enamel'),b(3,12,8,13,13,8.2,'cyan'))
furniture('drip','Стойка капельницы',b(3,0,6,13,1,9),b(7,1,7,8,16,8,'steel'),b(4,15,7,12,16,8),b(9,10,6,12,15,9,'frost'),b(10,4,7,10.5,10,7.5,'white'))
for i,(n,r) in enumerate([('cart','Грузовая тележка'),('trolley','Инструментальная тележка')]):
    furniture(n,r,*legs(2,1,'rubber'),b(1,2,1,15,3,15,'steel'),b(1,3,1,15,11,2),b(1,11,1,15,12,3,'cyan'),
              *([b(1,3,13,15,9,14,'steel'),b(1,9,2,15,10,15,'white'),b(2,10,5,8,12,11,'enamel')] if i else [b(3,3,3,12,9,13,'folder')]))
# Small assemblies, all facing local +Z.
def display(x,y,z,w=10,h=6,mode='radar'):
    return [b(x,y,z,x+w,y+h,z+1),
            b(x+.5,y+.5,z+1,x+w-.5,y+h-.5,z+1.2,'screen' if mode else 'black',
              *([('south',mode,2)] if mode else []))]
def mug(x,z):
    return [b(x,0,z,x+2,3,z+2,'enamel'),b(x+.3,3,z+.3,x+1.7,3.1,z+1.7,'wood'),b(x+2,1,z+.6,x+2.7,2.5,z+1.4,'steel')]
keyboard=[b(3,0,10,11,.6,13,'black',('up','bars',3)),b(12,0,10,14,1,13,'steel')]
stand=[b(5,0,2,11,.5,6),b(7,.5,3,9,3,5,'steel')]
paper=[b(1,0,2,7,.3,10,'paper'),b(2,.3,4,6,.4,4.4,'steel'),b(2,.3,5,5,.4,5.4,'steel')]
unit('pc','Рабочая станция',*stand,*display(2,3,4,12,7),*keyboard,*mug(0,6),b(11,0,6,16,.2,9,'paper'))
unit('off','Выключенный монитор',*stand,*display(2,3,4,12,7,None),b(4,0,9,12,.6,12,'steel'))
unit('cctv','Пост видеонаблюдения',*stand,*display(0,3,4,8,6),*display(8,3,4,8,6,'bars'),*keyboard)
unit('printer','Принтер',b(1,0,3,15,6,13,'enamel'),b(3,6,4,13,7,11),b(4,2,13,12,3,16,'paper'),b(2,4,13,3,5,13.3,'led_g'))
prop('coffee','Кофе и записка',*paper,*mug(10,9))
prop('papers','Брошенные бумаги',*paper,b(8,0,6,15,.2,14,'white'),b(4,.4,8,10,.6,13,'paper'),b(5,.6,10,9,1,10.5,'pad'))
prop('journal','Журнал смены',b(2,0,3,14,1,12,'folder'),b(2,1,4,7.8,1.4,12,'paper'),b(8,1,4,14,1.4,12,'white'),b(9,1.4,5,9.6,2,11,'pad'))
prop('kettle','Кофейник',b(2,0,3,9,1,10),b(3,1,4,8,7,9,'steel'),b(4,7,5,7,8,8),b(8,3,5,10,6,7),*mug(11,10))
prop('tray','Лоток',b(1,0,2,15,.8,14,'steel'),b(2,.8,3,9,1.4,13,'white'),b(10,.8,3,11,1.5,12,'pad'),b(12,.8,5,13,1.5,12,'cyan'))
prop('kit','Медицинская укладка',b(1,0,3,10,4,11,'white'),b(4,4,4,6,4.2,10,'red'),b(2,4,6,8,4.2,8,'red'),b(12,0,4,14,4,6,'cyan'),b(12,4,4,14,5,6,'white'))
prop('tools','Ключ и отвёртка',b(3,0,3,5,1,13,'steel'),b(2,0,2,6,1,3,'steel'),b(9,0,8,11,2,14,'orange'),b(9.5,0,2,10.5,1,8,'steel'))
prop('drill','Электроинструмент',b(6,0,5,11,2,11),b(7,2,6,10,6,9,'yellow'),b(4,6,5,12,9,10,'orange'),b(1,7,7,4,8,8,'steel'))
prop('parcel','Посылка',b(2,0,3,14,6,13,'folder'),b(7,6,3,9,6.2,13,'paper'),b(3,6,7,6,6.2,11,'white'))
prop('case','Контейнер проб',b(1,0,2,15,5,14),b(1,5,2,15,6,14,'cyan'),b(5,6,6,11,7,9,'rubber'),b(7,3,14,9,5,15,'yellow'))
prop('toolbox','Ящик с инструментом',b(1,0,3,15,6,13,'red'),b(1,6,3,15,7,13),b(5,7,6,11,8,9,'steel'))
prop('box','Архивная коробка',b(2,0,2,14,9,14,'folder'),b(1,9,1,15,11,15,'paper'),b(5,4,14,11,7,14.3,'white'))
prop('bin','Корзина',b(4,0,4,12,9,12,'steel'),b(3,9,3,13,10,13),b(5,10,5,10,11,11,'paper'))
prop('debris','Обломки панели',b(1,0,2,6,1,12),b(7,0,4,14,2,9,'steel'),b(9,0,10,11,1,14,'frost'))
unit('microscope','Микроскоп',b(3,0,3,12,1,13,'steel'),b(4,1,4,6,10,6,'white'),b(6,8,4,10,10,9,'enamel'),b(7,10,6,9,13,8),b(6.5,13,5.5,9.5,14,8.5,'black'),b(7,6,7,9,8,9,'steel'),b(5,4,6,11,5,11),b(7,5,7,10,5.3,9,'frost'),b(3,6,4,4,8,6,'cyan'))
unit('vials','Штатив с пробами',b(2,0,4,14,1,11),b(2,1,4,3,4,11,'steel'),b(13,1,4,14,4,11,'steel'),b(3,3,4,13,4,11,'white'),
     *[b(x,4,6,x+1.5,8,8,m) for x,m in zip((4,7,10),('frost','reactor','culture'))])
unit('samples','Капсулы образцов',*[b(x,0,5,x+3,5,9,c) for x,c in [(1,'frost'),(6,'culture'),(11,'tissue')]],*[b(x,5,5,x+3,6,9,'steel') for x in (1,6,11)])
unit('analyzer','Анализатор',b(1,0,2,15,4,13,'white'),b(2,4,3,8,8,10,'cyan'),b(3,8,4,7,9,9,'frost'),*display(8,4,8,7,5,'bars'),b(2,2,13,6,3,14,'led_g'))
unit('lens','Оптический стенд',b(1,0,5,15,1,11,'pad'),*[b(x,1,7,x+1,6,9,'steel') for x in (3,9,13)],*[b(x,6,5,x+1,10,11,'frost') for x in (3,9,13)])
unit('ecg','Кардиомонитор',b(2,0,3,14,9,10,'white'),*display(3,2,10,10,6,'bars'),b(4,1,10,7,2,11,'led_g'))
unit('scope','Диагностический пульт',b(2,0,2,14,2,13,'white'),*display(3,2,5),b(4,2,9,12,3,12,'cyan'))
unit('monitor','Стойка наблюдения',b(2,0,3,14,2,13),b(7,2,6,9,9,8,'steel'),*display(2,9,7,12,7,'bars'),b(3,5,5,13,6,12,'white'))
unit('scanner','Сканер',b(1,0,2,15,3,13,'steel'),b(1,3,2,4,12,11,'white'),b(12,3,2,15,12,11,'white'),b(1,12,2,15,15,11,'enamel'),b(6,3,4,10,4,15,'cyan'),b(5,11,4,11,12,9,'led_g'))
unit('sink','Раковина',b(2,0,2,14,11,14,'enamel'),b(1,11,1,15,12,15,'white'),b(3,12,5,13,12.2,13,'pad'),b(7,12,2,9,15,4,'steel'),b(7,15,2,9,16,7,'steel'))
unit('console','Пульт оператора',b(2,0,1,14,8,10),b(0,8,1,16,9,15,'steel'),*display(1,9,4,14,7),b(3,9,9,12,10,13,'black',('up','bars',4)),b(13,9,11,15,10,13,'red'))
unit('rack','Серверная стойка',b(1,0,1,15,16,12,'black'),*[b(2,y,12,14,y+1.6,14,'steel') for y in range(1,16,3)],*[b(3,y,14,5,y+.6,14.3,'led_g') for y in range(1,16,3)])
unit('pallet','Грузовая палета',*[b(x,0,1,x+2,2,15,'wood') for x in (1,7,13)],b(0,2,0,16,3,16,'folder'),b(1,3,1,15,13,15,'pad'),b(4,13,1,6,14,15,'yellow'))
for i,(n,r) in enumerate([('fridge','Холодильник'),('cooler','Криохранилище'),('washer','Мойка'),('panel','Щит автоматики'),('electric','Распределительный щит'),('radiator','Радиатор'),('duct','Воздухозаборник')]):
    p=[b(1,0,1,15,16,13,'steel' if i>=3 else 'white')]
    if i<2:
        p += [b(2,1,13,14,11,14,'frost' if i else 'enamel'),b(2,12,13,14,15,14,'cyan'),b(3,5+i,14,4,10,15)]
        if i:p+=[b(10,13,14,13,14,15,'led_g')]
    if i==2:p += [b(3,2,13,13,12,14),b(4,3,14,12,11,15,'frost'),b(3,13,13,12,14,14,'pad')]
    if i==3:p+=display(2,7,13,12,7,'bars')+[b(x,3,13,x+1,5,14,'orange') for x in (3,6,9,12)]
    if i==4:p+=[b(2,1,13,14,15,14),b(4,4,14,12,11,15,'yellow'),b(7,5,15,9,10,16,'black')]
    if i==5:p+=[b(x,1,13,x+1,15,16) for x in range(2,15,2)]
    if i==6:p+=[b(2,y,13,14,y+1,15) for y in range(2,15,2)]
    unit(n,r,*p)
for i,(n,r) in enumerate([('tank','Резервуар'),('capsule','Капсула наблюдения'),('rupture','Разбитая капсула')]):
    p=[b(1,0,1,15,3,15),b(2,3,2,14,13 if i!=2 else 6,14,['steel','frost','organ'][i]),b(1,13,1,15,16,15,'steel')]
    p += [b(x,3,z,x+1,13,z+1,'yellow' if i==2 else 'pad') for x,z in [(1,1),(14,1),(1,14),(14,14)]]
    if i==1:p+=[b(5,5,14,11,11,14.4,'culture'),b(4,1,15,12,2,16,'led_g')]
    if i==2:p+=[b(3,6,3,6,10,11,'frost'),b(8,6,6,12,8,14,'tissue')]
    unit(n,r,*p)
unit('broken','Сорванная панель',b(1,0,2,15,5,13),b(2,5,3,6,12,10,'steel'),b(8,5,4,10,8,11,'red'),b(11,5,5,13,7,10,'yellow'))
unit('spool','Кабельный барабан',b(2,0,2,14,2,14,'wood'),b(4,2,4,12,9,12,'rubber'),b(2,9,2,14,11,14,'wood'),b(7,11,7,9,12,9))
unit('fan','Вентилятор',b(1,0,1,15,15,10),b(6,6,10,10,10,13,'steel'),b(2,7,10,6,10,12,'enamel'),b(10,6,10,14,9,12,'enamel'),b(7,10,10,10,14,12,'enamel'),b(6,2,10,9,6,12,'enamel'))
for i,(n,r) in enumerate([('motor','Электродвигатель'),('alternator','Генератор'),('pump','Насос')]):
    p=[b(0,0,1,16,2,15),b(2,2,3,14,11,13,'steel'),b(4,4,13,12,10,15,'yellow' if i==1 else 'pad')]
    if i==0:p += [b(x,11,3,x+1,12,13) for x in range(3,14,2)]
    if i==1:p += [b(3,11,4,13,15,12,'orange'),b(6,5,15,10,9,16)]
    if i==2:p += [b(6,11,6,10,16,10,'cyan'),b(0,5,6,2,9,10,'cyan'),b(14,5,6,16,9,10,'cyan')]
    unit(n,r,*p)

furniture('sofa','Диван',b(1,0,2,15,4,14),b(1,4,3,15,7,14,'pad'),b(1,4,1,15,12,3,'pad'),
          b(0,4,3,2,9,14,'steel'),b(14,4,3,16,9,14,'steel'),b(3,7,3,7,10,5,'cyan'))
furniture('visitor','Стул посетителя',*legs(6,3),b(2,6,2,14,7,14,'wood'),b(3,7,2,4,14,3,'steel'),b(12,7,2,13,14,3,'steel'),b(3,11,3,13,14,4,'wood'))
furniture('coffee_table','Журнальный столик',*legs(6,2),b(1,6,1,15,7,15,'wood'),b(3,7,3,10,7.3,12,'paper'),b(4,7.3,5,9,7.5,9,'cyan'))
furniture('pedestal','Подставка прибора',b(1,0,1,15,2,15),b(4,2,4,12,14,12,'enamel'),b(1,14,1,15,16,15,'steel'),b(5,8,12,11,9,13,'cyan'))
furniture('island','Лабораторный остров',b(0,14,0,16,16,16,'white'),b(1,0,1,15,2,15),b(2,2,2,14,14,14,'steel'),*[b(3,y,14,13,y+3,15,'enamel') for y in [3,7,11]],*[b(6,y,15,10,y+1,16) for y in [4,8,12]])
furniture('supply','Тележка расходников',*legs(3,2,'rubber'),b(2,3,2,14,10,14,'white'),b(1,10,1,15,11,15,'enamel'),b(3,11,3,10,14,9,'pad'),b(4,5,14,12,6,15,'cyan'))
furniture('crate_shelf','Грузовой стеллаж',*legs(16),b(3,0,1,13,1,15,'yellow'),b(3,10,1,13,11,15,'orange'),b(3,1,2,13,8,14,'folder'),b(4,11,2,11,15,14,'pad'))
furniture('workseat','Стул мастера',*legs(7,3,'steel'),b(2,7,2,14,9,14,'rubber'),b(3,9,2,13,11,4,'yellow'))
unit('server_bank','Верхняя секция стойки',b(1,0,1,15,15,12,'black'),b(1,15,1,15,16,14,'steel'),
     *[b(x,1,12,x+1,10,14,'steel') for x in range(2,15,2)],*display(2,10,12,12,5,'bars'))
unit('notebook','Ноутбук',b(2,0,4,14,1,13,'steel'),b(3,1,7,13,1.2,11,'black',('up','bars',4)),*display(2,1,4,12,8,'bars'))
unit('radio','Радиостанция',b(2,0,3,13,5,11,'pad'),b(3,1,11,9,4,12,'black'),b(11,2,11,12,3,12,'led_a'),b(3,5,4,4,13,5,'steel'),b(13,0,5,15,6,9,'rubber'))
unit('centrifuge','Роторный модуль',b(2,0,2,14,6,14,'white'),b(3,6,3,13,7,13,'pad'),b(4,7,4,12,8,12,'frost'),b(5,2,14,10,4,15,'cyan'),b(11,2,14,13,4,15,'led_g'))
unit('quench','Криоблок',b(2,0,2,14,10,14,'enamel'),b(3,10,3,13,12,13,'steel'),b(4,12,4,12,13,12,'frost'),b(3,4,14,7,6,15,'black'),b(10,4,14,12,6,15,'led_a'))
unit('defib','Реанимационный модуль',b(2,0,2,14,4,13,'yellow'),*display(3,4,4,10,6,'bars'),b(3,4,8,6,5,12,'steel'),b(10,4,8,13,5,12,'steel'))
unit('sterilizer','Медицинский бокс',b(1,0,2,15,11,13,'white'),b(2,2,13,11,10,14,'pad'),b(3,3,14,10,9,15,'frost'),b(12,4,13,14,7,14,'cyan'))
prop('lamp','Переносная лампа',b(3,0,4,13,2,12,'yellow'),b(4,2,6,12,9,10),b(5,3,10,11,8,11,'lens'),b(6,9,7,10,11,9,'orange'))
prop('phone','Телефон',b(3,0,3,13,2,13,'pad'),b(4,2,4,12,4,6,'black'),b(6,2,7,11,2.4,12,'enamel',('up','bars',2)))
prop('water','Запас воды',b(3,0,4,7,7,8,'frost'),b(4,7,5,6,9,7,'cyan'),b(9,0,8,12,4,11,'white'))
prop('folder','Папка с пропуском',b(1,0,2,12,1,13,'folder'),b(2,1,3,11,1.3,12,'paper'),b(7,1.3,8,11,1.7,11,'cyan'),b(8,1.7,9,10,1.9,10,'white'))
prop('mask','Забытая маска',b(3,0,4,13,3,11,'rubber'),b(4,3,5,12,4,8,'frost'),b(6,1,11,10,3,14,'yellow'))

unit('capsule_crown','Головка капсулы',b(2,0,2,14,9,14,'frost'),b(1,9,1,15,12,15,'steel'),b(4,12,4,12,15,12),b(6,15,6,10,16,10,'cyan'),
     *[b(x,0,z,x+1,9,z+1,'pad') for x in [1,14] for z in [1,14]],b(6,2,14,10,7,15,'culture'),b(3,10,15,13,11,16,'led_g'))
unit('tank_cap','Крышка резервуара',b(2,0,2,14,7,14,'steel'),b(3,7,3,13,9,13),b(6,9,6,10,12,10,'cyan'),b(4,12,4,12,13,12,'red'),b(7,13,7,9,14,9))
unit('locker_top','Верхняя секция шкафчика',b(1,0,1,15,13,12,'steel'),b(2,0,12,14,12,13,'enamel'),*[b(4,y,13,12,y+.6,13.2) for y in (7,9,11)],b(3,2,13,5,5,14,'pad'))
unit('med_top','Секция медикаментов',b(1,0,1,15,12,3,'white'),b(1,12,1,15,13,13,'enamel'),b(1,0,3,2,12,13,'white'),b(14,0,3,15,12,13,'white'),b(2,6,3,14,7,13,'cyan'),
     *[b(x,0,5,x+2,4,8,'frost') for x in (3,6,9)],b(4,7,5,12,10,11,'white'),b(7,8,11,9,9,12,'red'))
unit('cold_top','Криосекция',b(1,0,1,15,11,13,'white'),b(2,0,13,14,9,14,'cyan'),b(3,1,14,13,8,15,'frost'),b(1,11,1,15,13,13,'steel'))
unit('archive_top','Антресоль',b(1,0,1,15,13,2),b(1,0,2,2,13,12,'steel'),b(14,0,2,15,13,12,'steel'),b(2,12,2,14,13,12,'steel'),b(2,0,3,8,8,11,'folder'),b(8,0,3,13,9,11,'paper'),b(3,4,11,6,6,11.3,'white'))
unit('transducer','Измерительный модуль',b(3,0,3,13,6,13,'steel'),b(4,6,5,12,8,11),b(5,8,6,7,13,8,'orange'),b(9,8,6,11,13,8,'orange'),*display(4,1,13,8,4,'bars'))
unit('open_panel','Открытый электрощит',b(1,0,1,15,15,4),b(1,0,4,2,15,14,'steel'),b(14,0,4,15,15,10,'yellow'),*[b(x,2,4,x+1,14,6,m) for x,m in [(3,'orange'),(6,'cyan'),(9,'red'),(12,'white')]],b(4,6,6,12,9,10,'steel'))
unit('exhaust','Вытяжной колпак',b(0,0,0,16,3,16,'steel'),b(2,3,2,14,6,14),b(4,6,4,12,16,12,'enamel'),b(3,9,3,13,11,13,'cyan'))

def service(n,r,*parts):emit(n,r,parts,'service')
service('riser','Вертикальный короб',b(4,0,4,12,16,12,'enamel'),b(3,6,3,13,8,13,'steel'))
service('collar','Муфта резервуара',b(6,0,6,10,16,10,'cyan'),b(5,3,5,11,6,11,'steel'),b(5,10,5,11,12,11,'rubber'))
service('duct_cap','Потолочная вытяжка',b(4,0,4,12,14,12,'enamel'),b(1,14,1,15,16,15),b(3,11,3,13,14,13,'steel'))
service('socket','Потолочный ввод',b(6,0,6,10,12,10,'cyan'),b(4,12,4,12,15,12,'yellow'),b(2,15,2,14,16,14))
service('conduit','Пучок силовых кабелей',*[b(x,0,6,x+2,16,9,m) for x,m in [(4,'black'),(7,'red'),(10,'orange')]],b(3,6,5,13,8,10,'steel'))
service('junction','Соединительная коробка',b(3,6,4,13,16,12),b(4,8,12,12,14,13,'steel'),b(6,9,13,10,12,14,'yellow'),*[b(x,0,6,x+2,6,9,'black') for x in (4,7,10)])
service('loom','Кабели стойки',b(2,0,2,14,2,14,'steel'),*[b(x,2,6,x+2,16,9,m) for x,m in [(4,'black'),(7,'red'),(10,'orange')]])
service('valve','Клапан',b(6,0,6,10,16,10,'cyan'),b(5,6,5,11,11,12,'steel'),b(7,7,12,9,9,15),b(4,7,15,12,9,16,'red'),b(7,4,14,9,12,15,'red'))
service('hanger','Подвес трассы',b(3,11,0,6,14,16,'steel'),b(9,11,0,12,14,16,'cyan'),b(1,9,5,15,11,11),b(1,11,5,3,16,11,'yellow'),b(13,11,5,15,16,11,'yellow'))
service('wire_drop','Обрыв проводки',b(2,14,2,14,16,14),b(6,5,6,7,14,7,'red'),b(9,2,7,10,14,8,'rubber'),b(9,1,7,10,2,8,'orange'),b(4,8,5,5,14,6,'yellow'))
service('fan_grate','Потолочная решётка',b(1,14,1,15,16,15),*[b(2,13,z,14,14,z+1,'steel') for z in range(2,15,2)])
service('hatch','Монтажный люк',b(1,14,1,15,16,15,'steel'),b(2,13,2,14,14,14),b(6,12,10,10,13,12,'orange'))
service('pipe_joint','Фланцы труб',b(3,11,0,6,14,16,'steel'),b(9,11,0,12,14,16,'cyan'),*[b(x,10,6,x+5,15,9,'rubber') for x in (2,8)])
service('trunk_joint','Стык кабельных лотков',b(2,12,0,14,13,16,'steel'),b(2,13,0,3,16,16),b(13,13,0,14,16,16),*[b(x,13,0,x+2,15,16,m) for x,m in [(4,'orange'),(7,'black'),(10,'red')]],b(1,11,5,15,12,11,'yellow'))
service('duct_run','Вентиляционный канал',b(2,9,0,14,16,16,'steel'),b(1,8,7,15,9,10,'rubber'),b(1,9,7,2,16,10),b(14,9,7,15,16,10))
service('duct_intake','Приточная решётка',b(2,9,0,14,16,16,'steel'),b(3,8,2,13,9,14),*[b(4,7,z,12,8,z+1,'enamel') for z in range(3,14,2)])
service('strap','Подвес лотка',b(2,12,0,14,13,16,'steel'),b(2,13,0,3,16,16),b(13,13,0,14,16,16),*[b(x,13,0,x+2,15,16,m) for x,m in [(4,'orange'),(7,'black'),(10,'red')]],b(0,10,6,16,12,9,'steel'),b(0,12,6,2,16,9),b(14,12,6,16,16,9))
service('bio_pipe','Заражённая труба',b(3,11,0,6,14,16,'steel'),b(9,11,0,12,14,16,'cyan'),b(2,9,3,10,11,12,'organ'),b(7,6,8,12,9,14,'tissue'),b(8,3,9,9,6,11,'blood'))

prop('pencils','Карандаши',b(4,0,5,8,5,9,'pad'),*[b(x,5,z,x+.6,h,z+.6,m) for x,z,h,m in [(5,6,8,'yellow'),(6,7,9,'orange'),(7,6,7,'white')]],b(10,0,3,11,.7,12,'red'))
prop('badge','Пропуск сотрудника',b(5,0,8,11,.4,13,'white'),b(6,.4,9,8,.5,12,'cyan'),b(9,.4,9,10,.5,11,'pad'),b(7,0,2,8,.3,8,'red'),b(9,0,2,10,.3,8,'red'),b(8,0,2,9,.3,3,'red'))
prop('keys','Связка ключей',b(4,0,3,10,.6,5,'steel'),b(4,0,5,5,.6,7,'steel'),b(9,0,5,10,.6,7,'steel'),b(4,0,7,10,.6,8,'steel'),b(6,0,8,7,.6,14,'yellow'),b(7,0,12,9,.6,14,'yellow'),b(10,0,6,13,.5,11,'cyan'))
prop('tipped','Пролитый кофе',b(3,0,5,8,4,9,'enamel'),b(4,1,9,7,3,10,'steel'),b(8,0,5,12,.2,9,'wood'),b(10,0,9,14,.2,11,'wood'))
prop('flask','Термос',b(4,0,5,8,1,9),b(4,1,5,8,9,9,'steel'),b(4,9,5,8,11,9,'rubber'),b(10,0,9,13,3,12,'steel'))
prop('pad','Планшет смены',b(2,0,3,14,.7,12),b(3,.7,4,13,.9,11,'screen',('up','bars',3)),b(3,0,13,12,.6,14,'steel'))
prop('clipboard','Протокол осмотра',b(3,0,1,13,.7,15,'folder'),b(4,.7,2,12,.9,14,'white'),b(6,.9,2,10,1.4,4,'steel'),*[b(5,.9,z,11,1,z+.4,'pad') for z in (6,8,10)])
prop('binders','Папки на подпорке',b(2,0,3,13,.6,13,'steel'),b(2,.6,3,3,10,13),*[b(x,.6,4,x+2,10,12,m) for x,m in [(3,'cyan'),(6,'paper'),(9,'folder')]],b(12,.6,3,13,7,13))
prop('dispatch','Открытая посылка',b(3,0,3,13,1,13,'folder'),b(3,1,3,4,6,13,'folder'),b(12,1,3,13,6,13,'folder'),b(4,1,3,12,6,4,'folder'),b(4,1,12,12,6,13,'folder'),b(4,1,4,10,7,10,'paper'),b(0,6,3,4,7,13,'wood'))
prop('tape','Упаковочная лента',b(2,0,5,4,2,11,'orange'),b(8,0,5,10,2,11,'orange'),b(4,0,5,8,2,7,'orange'),b(4,0,9,8,2,11,'orange'),b(12,0,2,14,1,13,'steel'))
prop('wrap','Свёрток',b(2,0,4,14,4,13,'paper'),b(4,4,4,6,4.3,13,'rubber'),b(10,4,4,12,4.3,13,'rubber'),b(6,4,6,10,4.2,9,'red'))
prop('gauze','Бинты',*[b(x,0,4,x+3,4,8,'white') for x in (2,6,10)],b(4,0,9,13,1,13,'enamel'),b(6,1,10,11,1.3,12,'red'))
prop('gloves','Перчатки',*[b(x,0,7,x+4,1,12,'cyan') for x in (2,9)],*[b(x+f,0,3+(f%2),x+f+.8,.8,7,'cyan') for x in (2,9) for f in range(4)])
prop('packs','Стерильные упаковки',b(2,0,4,7,1,13,'white'),b(3,1,6,6,1.2,7,'cyan'),b(9,0,2,13,.8,11,'enamel'),b(10,.8,3,12,1,5,'red'))
prop('cups','Стаканчики',b(3,0,4,6,5,7,'white'),b(2.8,5,3.8,6.2,5.5,7.2,'enamel'),b(9,0,8,13,4,12,'paper'),b(10,4,9,12,4.2,11,'wood'))
prop('lunch','Ланч-бокс',b(1,0,3,10,3,12,'pad'),b(1,3,3,10,4,12,'cyan'),b(4,2,12,7,4,13,'white'),*mug(12,5))
prop('spanner','Рожковые ключи',*[b(x,0,4,x+1,1,13,'steel') for x in (4,10)],*[b(x,0,3,x+3,1,5,'steel') for x in (3,9)],b(2,0,12,4,1,14,'yellow'))
prop('battery','Аккумулятор',b(3,0,4,13,6,12,'rubber'),b(3,6,4,13,7,12,'steel'),b(4,7,6,6,8,8,'red'),b(10,7,6,12,8,8,'black'),b(5,2,12,11,5,12.2,'yellow'))
prop('circuit','Плата управления',b(2,0,2,14,.6,13,'screen'),b(4,.6,3,8,2,8,'black'),*[b(x,.6,10,x+1,1.2,13,'yellow') for x in range(3,13,2)],b(10,.6,4,12,3,6,'steel'))
prop('stationery','Настольный органайзер',b(2,0,3,14,1,13,'pad'),b(3,1,4,8,4,12,'paper'),b(9,1,4,13,6,8,'steel'),b(10,6,5,11,9,6,'yellow'))
prop('calendar','Календарь',b(3,0,4,13,1,10,'wood'),b(4,1,6,12,7,7,'paper'),b(4,6,7,12,7,7.3,'red'),*[b(x,3,7,x+1,4,7.2,'pad') for x in (5,7,9)])

# Finishes use a 32 px grid, matching cpgen's two texels per model unit.
zones={'adm':('Администрация','#939ca9','#deac62'),'lab':('Лаборатория','#d1dcdf','#279ab7'),
       'med':('Медицина','#dfe7e8','#51b6a8'),'tec':('Инженерный сектор','#505967','#efa344'),
       'bio':('Содержание','#55535b','#e36548'),'log':('Логистика','#888983','#e7c960')}
def tint(c,k):
    return tuple(min(255,int(int(c[i:i+2],16)*k)) for i in (1,3,5))
for zone,(title,base,accent) in zones.items():
    for typ,ru in [('wall','панель'),('stripe','пояс'),('base','цоколь'),('tile','плитка'),('track','маршрут'),
                   ('roof','потолок'),('vent','решётка'),('frame','наличник'),('crack','разлом'),('hazard','разметка')]:
        name=zone+'_'+typ
        k={'base':.54,'frame':.48,'tile':.73,'track':.73,'hazard':.73,'roof':.91,'vent':.8}.get(typ,1)
        img=Image.new('RGB',(32,32),tint(base,k))
        d=ImageDraw.Draw(img)
        dark=tint(base,k*.57)
        d.rectangle((0,0,31,31),outline=dark)
        d.line([(1,30),(1,1),(30,1)],fill=tint(base,k*1.12))
        for x in [3,28]:
            for y in [3,28]:d.point((x,y),fill=dark)
        if typ=='stripe':
            d.rectangle((0,10,31,19),fill=accent)
            d.line((0,22,31,22),fill=dark)
        if typ=='base':
            for y in (6,25,27):d.line((0,y,31,y),fill=dark)
        if typ=='frame':
            for x in (4,24):d.rectangle((x,0,x+2,31),fill=accent)
        if typ=='track':
            d.rectangle((10,10,21,21),outline=accent,width=2)
        if typ=='vent':
            for y in range(5,28,4):d.rectangle((5,y,26,y+1),fill='#202630')
        if typ=='roof':d.rectangle((4,4,27,27),outline=tint(base,k*.88))
        if typ=='hazard':
            d.rectangle((0,9,31,22),fill='#27282d')
            for x in range(-16,32,16):d.polygon([(x,22),(x+7,22),(x+19,9),(x+12,9)],fill=accent)
        if typ=='crack':
            d.line([(0,5),(12,13),(10,16),(20,20),(24,31)],fill=dark,width=2)
            d.line([(12,13),(19,10),(17,6),(24,1)],fill=dark)
        img.save(A/f'textures/block/env_{name}.png')
        emit(name,title+' • '+ru,[],'architecture')
for i,(n,ru) in enumerate([('strip','Линейная лампа'),('twin','Двойная лампа'),('surgical','Операционная лампа'),('cage','Промышленный светильник'),('signal','Сигнальная лампа'),('cold','Холодная панель'),('failed','Перегоревшая лампа'),('reserve','Резервная лампа'),('pendant','Подвесной светильник'),('grid','Растровый светильник')]):
    y=8 if i in (2,8) else 14
    p=[b(6,y,6,10,16,10,'steel')]
    if i==1:
        p += [b(2,13,3,14,14,13),b(2,12,4,14,13,6,'lens'),b(2,12,10,14,13,12,'lens')]
    elif i in (2,9):
        p += [b(1,y-1,1,15,y,15,'steel')]
        p += [b(x,y-2,z,x+3,y-1,z+3,'lens') for x in (2,6,10) for z in (2,6,10) if i==9 or (x,z)!=(6,6)]
    else:
        x,z=[(0,6),(1,1),(1,1),(3,3),(5,5),(1,1),(1,5),(2,6),(4,4)][i]
        p += [b(x,y-1,z,16-x,y,16-z),b(x+1,y-3,z+1,15-x,y-1,15-z,{4:'led_r',6:'lens_off',7:'led_a'}.get(i,'lens'))]
        if i==3:p += [b(x,10,3,x+1,11,13) for x in (4,7,10)]
    emit(n,ru,p,'light',[13,14,15,12,7,15,0,8,12,15][i])
emit('pipe','Парная магистраль',[b(3,11,0,6,14,16,'steel'),b(9,11,0,12,14,16,'cyan'),b(2,10,6,13,11,9),b(2,11,6,3,16,9),b(12,11,6,13,16,9)],'service')
emit('cable','Кабельный лоток',[b(2,12,0,14,13,16,'steel'),b(2,13,0,3,16,16),b(13,13,0,14,16,16),*[b(x,13,0,x+2,15,16,m) for x,m in [(4,'orange'),(7,'black'),(10,'red')]]],'service')
emit('window','Смотровое окно',[b(0,0,6,16,1,10),b(0,15,6,16,16,10),b(0,1,6,1,15,10,'steel'),b(15,1,6,16,15,10,'steel'),b(1,1,7,15,15,9,'glass')],'glass')
for k,v in langs.items():write(A/f'lang/{k}.json',v)
write(ROOT/'environment.json',registry)
from collections import Counter
print(Counter(v['group'] for v in registry.values()))
