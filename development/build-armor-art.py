from pathlib import Path
import json
import hashlib
import re
import struct
import zlib

assets = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/masterforge'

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
    core, plates, trim = {}, {}, {}
    for xy, pixel in base.items():
        gray = pixel[0]
        if xy in hardware or gray in (112, 116, 225):
            trim[xy] = (gray, gray, gray, 255)
        elif gray == 242 or (xy[0] % 4 == 2 and xy[1] % 8 in (2, 3, 4)):
            core[xy] = pixel
        else:
            plates[xy] = pixel
    for name, pixels in (('core', core), ('plate', plates), ('trim', trim)):
        png(root/f'forged_{name}.png',64,32,pixels)

layers = {layer: [
    {'texture': f'masterforge:forged_{name}', 'dyeable': {'color_when_undyed': color}}
    for name, color in (('core', 0xb8a392), ('plate', 0xc8ced8), ('trim', 0x77869e))
] for layer in atlases}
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
    masks = [{}, {}, {}]
    fracture = {}
    for (x, y), pixel in px.items():
        edge = any((x+dx,y+dy) not in shape for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)))
        layer = 2 if edge else 0 if (x + y) % 4 == 0 else 1
        masks[layer][x,y] = pixel
        if x == 6 + (y % 5) and 4 <= y <= 11:
            fracture[x,y] = (32, 20, 18, 255)
    textures = {}
    for index, (part, pixels) in enumerate(zip(('core', 'plate', 'trim'), masks)):
        png(assets/'textures/item'/f'{key}_{part}.png',16,16,pixels)
        textures[f'layer{index}'] = f'masterforge:item/{key}_{part}'
    png(assets/'textures/item'/f'{key}_fracture.png',16,16,fracture)
    for broken in (False, True):
        model = key + ('_broken' if broken else '')
        model_textures = dict(textures)
        if broken:
            model_textures['layer3'] = f'masterforge:item/{key}_fracture'
        (assets/'models/item'/f'{model}.json').write_text(json.dumps({
            'parent':'minecraft:item/generated', 'textures':model_textures},indent=2)+'\n')
    def model(path):
        return {'type':'minecraft:model', 'model':f'masterforge:item/{path}',
                'tints':[{'type':'masterforge:tool_material','layer':layer} for layer in (2,1,0)]}
    (assets/'items'/f'{key}.json').write_text(json.dumps({'model':{
        'type':'minecraft:condition','property':'masterforge:broken_tool',
        'on_true':model(key+'_broken'),'on_false':model(key)}},indent=2)+'\n')


project = assets.parents[4]
source = (project/'src/main/java/community/masterforge/tool/Material.java').read_text()
materials = dict(re.findall(r'new Material\("([^"]+)"[^\n]+?0x([0-9A-Fa-f]{6}),',source))
for folder in (project/'src/main/resources/data', project/'datapacks/ominiworld5-masterforge-materials/data'):
    for entry in folder.glob('*/masterforge/tool_material/**/*.json'):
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
            {'texture':'masterforge:'+rel,'dyeable':{'color_when_undyed':int(color,16)}},
            {'texture':'masterforge:'+rel+'_hardware'},
        ]
    out=assets/'equipment'/(rel+'.json')
    out.parent.mkdir(parents=True,exist_ok=True)
    out.write_text(json.dumps({'layers':variant},indent=2)+'\n')

ids=project/'src/main/resources/masterforge-armor-materials.txt'
ids.write_text('\n'.join(sorted(materials))+'\n')
print(f'{len(materials)} forged equipment material variants')
