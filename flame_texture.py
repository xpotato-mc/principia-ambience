"""Generate a white-hot core and two coloured falloffs for the particle mesh."""
import struct
import zlib

def chunk(kind, data):
    return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))

def generate(dest):
    out = dest / 'assets/ambience/textures/block'
    out.mkdir(parents=True, exist_ok=True)
    for soul in (False, True):
        palette = ([(253,255,255),(145,255,250),(14,223,244),(13,91,237),(55,38,136)] if soul else
                   [(255,255,223),(255,238,124),(255,171,41),(249,81,9),(197,34,4)])
        pixels = bytearray()
        for row in range(32):
            pixels.append(0)
            for col in range(32):
                edge = abs((col + .5)/16 - 1)
                tip = 1 - (row + .5)/32
                heat = min(3.999, (edge**1.6 + tip**1.65 * .85) * 3.5)
                i = int(heat)
                pixels.extend(round(a+(b-a)*(heat-i)) for a,b in zip(palette[i],palette[i+1]))
                pixels.append(round(255 * min(1,(1-edge)*4) * min(1,(1-tip)*7)))
        header = struct.pack('>IIBBBBB',32,32,8,6,0,0,0)
        (out / ('azure.png' if soul else 'amber.png')).write_bytes(
            b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR',header) + chunk(b'IDAT',zlib.compress(pixels)) + chunk(b'IEND',b''))
        bed(dest, soul, palette)

def bed(dest, soul, palette):
    """Animated cutout for the crossed campfire planes, below the moving tips."""
    from math import sin, tau
    out = dest / 'assets/minecraft/textures/block'
    out.mkdir(parents=True, exist_ok=True)
    name = ('soul_' if soul else '') + 'campfire_fire.png'
    pixels = bytearray()
    frames = 32
    for frame in range(frames):
        t = frame*tau/frames
        for row in range(32):
            pixels.append(0)
            for col in range(32):
                x, h = (col-15.5)/16, (31.5-row)/32
                density = -1
                for n in range(-2,3):
                    phase = n*2.33
                    top = .58 - abs(n)*.076 + .064*sin(3*t+phase) + .044*sin(5*t-phase)
                    u = h/top
                    center = n*.183 + u*u*(.066*sin(2*t+phase-4*u)+.047*sin(3*t-phase))
                    density = max(density, 1-u*u-abs(x-center)/.26)
                if density<=0:
                    pixels.extend((0,0,0,0))
                else:
                    idx = min(3.99,max(0,3.3*(1-density)+h-.2))
                    i = int(idx)
                    pixels.extend(round(a+(b-a)*(idx-i)) for a,b in zip(palette[i],palette[i+1]))
                    pixels.append(255)
    header = struct.pack('>IIBBBBB',32,32*frames,8,6,0,0,0)
    (out/name).write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',header)+chunk(b'IDAT',zlib.compress(pixels))+chunk(b'IEND',b''))
    (out/(name+'.mcmeta')).write_text('{"animation":{"frametime":1,"interpolate":true}}')
