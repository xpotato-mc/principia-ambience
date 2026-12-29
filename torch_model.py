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
