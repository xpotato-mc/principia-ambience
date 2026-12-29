"""Original block geometry and materials. Item icons are left to the active pack."""
import json
from random import Random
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
    rng=Random(84)
    grain=[rng.uniform(.66,1.22) for _ in range(16)]
    def wood(x,y):
        f=grain[x]*rng.uniform(.85,1.15)*(.42+.58*min(1,y/4))
        return (121*f,74*f,42*f)
    png(images/'tinder_wood.png',16,wood)
    def iron(x,y):
        f=rng.uniform(.85,1.15)*(.5 if x in (0,15) else 1)
        return (84*f,66*f,55*f)
    png(images/'tinder_band.png',16,iron)
    for soul in (False,True):
        prefix='soul_' if soul else ''
        def coal(x,y):
            # Layered strips of carbonised wrapping with narrow incandescent seams.
            seam=(y+(x//4)+int(x%4==0 and y%5==2))%5
            a=rng.uniform(.6,1.1)*max(0,1-y/17)**1.45
            if seam==0: a*=.2
            if seam==1: a*=1.32
            if rng.random()<.17: a*=.25
            if soul: return (29+55*a*a,24+219*a,27+327*a)
            return (35+345*a,24+103*a*a,21+13*a*a)
        png(images/(prefix+'tinder.png'),16,coal)
        for wall in (False,True):
            x,y=(0,3.5) if wall else (8,0)
            parts=[]
            def segment(lo,hi,r,key,uv,shade=True):
                faces={d:dict(texture='#'+key,uv=uv) for d in ('north','east','south','west','up','down')}
                if key=='coal': faces['up']['uv']=[2,0,14,4]
                part=dict(to=[x+r,y+hi,8+r],faces=faces,shade=shade)
                part['from']=[x-r,y+lo,8-r]
                if wall: part['rotation']=dict(origin=[0,3.5,8],axis='z',angle=-22.5)
                parts.append(part)
            segment(0,6.95,.78,'wood',[0,0,16,16])
            segment(6.95,7.48,1.02,'band',[0,0,16,4])
            segment(7.48,9.28,1.09,'coal',[0,4,16,16],False)
            segment(9.28,9.74,.92,'coal',[0,1,16,5],False)
            segment(9.74,10,.68,'coal',[0,0,16,3],False)
            tex=dict(wood='ambience:block/tinder_wood',band='ambience:block/tinder_band',
                     coal='ambience:block/'+prefix+'tinder',particle='#coal')
            name=prefix+('wall_torch' if wall else 'torch')
            (models/(name+'.json')).write_text(json.dumps(dict(ambientocclusion=False,textures=tex,elements=parts)))
