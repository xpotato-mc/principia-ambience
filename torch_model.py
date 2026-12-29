"""Original block geometry and materials. Item icons are left to the active pack."""
import json
from struct import pack
from zlib import compress, crc32


def png(path, size, color):
    def chunk(tag, data):
        return pack('>I',len(data))+tag+data+pack('>I',crc32(tag+data))
    pixels=bytearray()
    for y in range(size):
        pixels.append(0)
        for x in range(size):
            pixels.extend(max(0,min(255,round(v))) for v in color(x,y))
            pixels.append(255)
    path.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',pack('>IIBBBBB',size,size,8,6,0,0,0))
                     +chunk(b'IDAT',compress(pixels))+chunk(b'IEND',b''))


def generate(dest):
    images=dest/'assets/ambience/textures/block'
    models=dest/'assets/minecraft/models/block'
    models.mkdir(parents=True,exist_ok=True)
    # Two broad pixels across the handle, one block pixel per row.
    palette=[(107,67,36),(145,94,46),(180,124,62),(205,153,85)]
    rows=[(0,1),(1,2),(2,3),(2,2),(1,2),(1,2),(0,1),(1,2),(1,2)]
    def wood(x,y):
        return palette[rows[min(y,8)][x%2]]
    png(images/'tinder_wood.png',16,wood)
    for soul in (False,True):
        prefix='soul_' if soul else ''
        def coal(x,y):
            warm=[(255,207,109),(227,134,53),(145,76,34),(86,49,30)]
            cold=[(175,244,242),(70,196,213),(46,112,134),(37,62,76)]
            return (cold if soul else warm)[min(3,y+int(x%4==1 and y==1))]
        png(images/(prefix+'tinder.png'),16,coal)
        for wall in (False,True):
            x,y=(0,3.5) if wall else (8,0)
            parts=[]
            def segment(lo,hi,r,key,uv,shade=True):
                faces={d:dict(texture='#'+key,uv=uv) for d in ('north','east','south','west','up','down')}
                if key=='coal': faces['up']['uv']=[0,0,4,1]
                part=dict(to=[x+r,y+hi,8+r],faces=faces,shade=shade)
                part['from']=[x-r,y+lo,8-r]
                if wall: part['rotation']=dict(origin=[0,3.5,8],axis='z',angle=-22.5)
                parts.append(part)
            segment(0,9,.90,'wood',[0,0,2,9])
            segment(9,10,.86,'coal',[0,0,4,4],False)
            tex=dict(wood='ambience:block/tinder_wood',
                     coal='ambience:block/'+prefix+'tinder',particle='#coal')
            name=prefix+('wall_torch' if wall else 'torch')
            (models/(name+'.json')).write_text(json.dumps(dict(ambientocclusion=False,textures=tex,elements=parts)))
    # A low animated footprint remains visible beyond the particle budget.
    # Keep a narrow animated footprint behind each wall flame and below ceilings.
    states=dest/'assets/minecraft/blockstates'
    states.mkdir(parents=True,exist_ok=True)
    for prefix in ('','soul_'):
        name=prefix+'fire'
        models2=dest/'assets/ambience/models/block'
        models2.mkdir(parents=True,exist_ok=True)
        pieces=[]
        for i,(cx,cz,h,angle) in enumerate([(8,8,6,45),(7,9,4,-45),(10,6,5,-22.5)]):
            face=dict(texture='#flame',uv=[0,0,16,16])
            pieces.append({'from':[cx-5,0,cz],'to':[cx+5,h,cz],
                'rotation':dict(origin=[cx,0,cz],axis='y',angle=angle),
                'shade':False,'faces':dict(north=face,south=face)})
        tex=dict(flame='minecraft:block/'+name+'_0',particle='#flame')
        (models2/(name+'_base.json')).write_text(json.dumps(dict(ambientocclusion=False,textures=tex,elements=pieces)))
        floor=dict(apply=dict(model='ambience:block/'+name+'_base'))
        rules=[floor]
        if not prefix:
            axes=['north','east','south','west','up']
            floor['when']=dict.fromkeys(axes,'false')
            for which in ('side','up'):
                tex=dict(flame='ambience:block/amber',particle='#flame')
                side=which=='side'
                face=dict(texture='#flame',uv=[0,0,16,16])
                plane={'from':[2,1,0.35] if side else [2,15.6,2],
                       'to':[14,6,0.35] if side else [14,15.6,14],
                       'shade':False,'faces':{'south' if side else 'down':face}}
                (models2/('fire_'+which+'.json')).write_text(json.dumps(
                    dict(ambientocclusion=False,textures=tex,elements=[plane])))
            for i,d in enumerate(axes):
                model='ambience:block/fire_'+('up' if d=='up' else 'side')
                rules.append(dict(when={d:'true'},apply=dict(model=model,y=(i%4)*90)))
        (states/(name+'.json')).write_text(json.dumps(dict(multipart=rules)))
