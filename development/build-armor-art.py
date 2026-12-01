from pathlib import Path
import json
import hashlib
import re
import struct
import zlib

assets = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/tinkers2'

def png(path, width, height, pixels):
    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for x in range(width):
            raw.extend(pixels.get((x, y), (0, 0, 0, 0)))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
                     + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))

def plate(base, hardware, area, style, face):
    x, y, w, h = area
    for v in range(h):
        for u in range(w):
            if style == 'helm' and face == 'front' and 2 <= v <= 4 and 1 <= u < w - 1:
                continue
            if style == 'boot' and v < (3 if face not in ('top', 'bottom') else 0):
                continue
            if style == 'boot' and face == 'top':
                continue
            edge = u in (0, w-1) or v in (0, h-1)
            seam = (style == 'torso' and v in (4, 7, 9)) or (style == 'legging' and v in (4, 7)) or (style == 'boot' and v in (5, 8))
            shade = 174 + (20 if face in ('top','front') else 0) + (u + v*2) % 4 * 4
            if seam: shade = 112
            elif edge: shade = 225 if u == 0 or v == 0 else 116
            elif (style in ('torso','helm') and u in (w//2-1,w//2) and v < h//2): shade = 242
            base[x+u,y+v] = (shade,shade,shade,255)
            if face not in ('top','bottom') and ((v in (1,h-2) and u in (1,w-2)) or (style=='helm' and face=='front' and v==5 and u in (2,5))):
                hardware[x+u,y+v] = (201,187,153,255)

def cuboid(base, hardware, x, y, w, h, d, style):
    for side, area in {
        'top':(x+d,y,w,d), 'bottom':(x+d+w,y,w,d), 'left':(x,y+d,d,h),
        'front':(x+d,y+d,w,h), 'right':(x+d+w,y+d,d,h), 'back':(x+2*d+w,y+d,w,h)
    }.items():
        plate(base, hardware, area, style, side)

atlases = {}
for layer in ('humanoid', 'humanoid_baby', 'humanoid_leggings'):
    base, hardware = {}, {}
    if layer != 'humanoid_leggings':
        cuboid(base,hardware,0,0,8,8,8,'helm')
        cuboid(base,hardware,16,16,8,12,4,'torso')
        cuboid(base,hardware,40,16,4,12,4,'arm')
        cuboid(base,hardware,0,16,4,12,4,'boot')
    else:
        cuboid(base,hardware,16,16,8,12,4,'torso')
        cuboid(base,hardware,0,16,4,12,4,'legging')
    atlases[layer] = (base, hardware)
    root = assets / 'textures/entity/equipment' / layer
    png(root/'forged_plate.png',64,32,base)
    png(root/'forged_hardware.png',64,32,hardware)

dye = {'color_when_undyed': -3617064}
layers = {k:[{'texture':'tinkers2:forged_plate','dyeable':dye},{'texture':'tinkers2:forged_hardware'}]
          for k in ('humanoid','humanoid_baby','humanoid_leggings')}
(assets/'equipment/forged_armor.json').write_text(json.dumps({'layers':layers},indent=2)+'\n')
rows = {
    'helmet': [(5,2,6,1),(3,3,10,3),(2,6,12,3),(2,9,3,4),(11,9,3,4),(5,11,6,2)],
    'chestplate':[(2,3,4,3),(10,3,4,3),(1,6,14,3),(4,4,8,9),(5,13,6,1)],
    'leggings':[(3,3,10,2),(3,5,10,4),(3,9,4,5),(9,9,4,5)],
    'boots':[(3,4,4,8),(9,4,4,8),(1,11,6,3),(9,11,6,3)]
}
for name, regions in rows.items():
    shape = {(x,y) for a,b,w,h in regions for x in range(a,a+w) for y in range(b,b+h)}
    px={}
    for x,y in shape:
        shade=230 if (x-1,y) not in shape or (x,y-1) not in shape else 120 if (x+1,y) not in shape or (x,y+1) not in shape or y in (7,10) else 190+(x+y)%4*10
        px[x,y]=(shade,shade,shade,255)
    key='forged_'+name
    png(assets/'textures/item'/f'{key}.png',16,16,px)
    (assets/'models/item'/f'{key}.json').write_text(json.dumps({'parent':'minecraft:item/generated','textures':{'layer0':f'tinkers2:item/{key}'}}, indent=2)+'\n')
    (assets/'items'/f'{key}.json').write_text(json.dumps({'model':{'type':'minecraft:model','model':f'tinkers2:item/{key}','tints':[{'type':'minecraft:dye','default':0xc8ced8}]}},indent=2)+'\n')

project = assets.parents[4]
source = (project/'src/main/java/community/tinkers2/tool/Material.java').read_text()
materials = dict(re.findall(r'new Material\("([^"]+)"[^\n]+?0x([0-9A-Fa-f]{6}),',source))
for folder in (project/'src/main/resources/data', project/'datapacks/ominiworld5-toolforge-materials/data'):
    for entry in folder.glob('*/tinkers2/tool_material/**/*.json'):
        ns,_,_,*path=entry.relative_to(folder).parts
        key=ns+':'+Path(*path).with_suffix('').as_posix()
        materials[key]=f'{json.loads(entry.read_text())["color"]:06x}'
assert len(materials)==121

def surface(material, x, y, gray, phase):
    if re.search('wood|plank|stick|bamboo|leather|cloth|vine|feather|hide|paper|reed|kelp', material):
        return gray + (14 if (x+((y+phase)//4)%2)%4==0 else -11 if (x+phase)%4==2 else 0)
    if re.search('crystal|diamond|amethyst|lapis|emerald|gem|quartz|slime|prismarine|fluorite|obsidian', material):
        return gray + (31 if (2*x+y+phase)%8<2 else -24 if (x+2*y+phase)%9<2 else 0)
    if re.search('ingot|alloy|iron|cobalt|ardite|manyullyn|bronze|heavy_core|steel|copper', material):
        return gray + (27 if (x+y+phase)%11<3 else -10 if (y+phase)%5==0 else 0)
    return gray + (19 if (x*11+y*17+x*y+phase)%13<3 else -25 if (x*7+y*3+phase)%17<3 else 0)

for material,color in sorted(materials.items()):
    ns,_,name=material.partition(':')
    rel=f'forged_materials/{ns}/{name}' if name else f'forged_materials/builtin/{ns}'
    phase=hashlib.sha256(material.encode()).digest()[0]
    rgb=bytes.fromhex(color)
    variant={}
    for layer,(base,hardware) in atlases.items():
        painted={}
        fasteners={}
        for (x,y),(gray,_,_,alpha) in base.items():
            shade=max(36,min(255,surface(material,x,y,gray,phase)))
            painted[x,y]=(shade,shade,shade,alpha)
        for xy,(r,g,b,a) in hardware.items():
            warmth=0.16 if (phase+xy[0]+xy[1])%3 else 0.28
            fasteners[xy]=tuple(round(base*(1-warmth)+tone*warmth) for base,tone in zip((r,g,b),rgb))+(a,)
        root=assets/'textures/entity/equipment'/layer
        png(root/(rel+'.png'),64,32,painted)
        png(root/(rel+'_hardware.png'),64,32,fasteners)
        variant[layer]=[
            {'texture':'tinkers2:'+rel,'dyeable':{'color_when_undyed':int(color,16)}},
            {'texture':'tinkers2:'+rel+'_hardware'},
        ]
    out=assets/'equipment'/(rel+'.json')
    out.parent.mkdir(parents=True,exist_ok=True)
    out.write_text(json.dumps({'layers':variant},indent=2)+'\n')

ids=project/'src/main/resources/toolforge-armor-materials.txt'
ids.write_text('\n'.join(sorted(materials))+'\n')
print(f'{len(materials)} forged equipment material variants')
