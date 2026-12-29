"""Bake rising, tileable flame detail using only the Python standard library."""
from math import floor
from random import Random
from struct import pack
from zlib import compress, crc32

FRAMES = 56
_rng = Random(131)
_grid = [_rng.uniform(-1, 1) for _ in range(1024)]


def noise(x, y, period):
    # The vertical coordinate wraps at the loop seam, including its derivative.
    i, j = floor(x), floor(y)
    u, v = x-i, y-j
    u, v = u*u*(3-2*u), v*v*(3-2*v)
    a, b = (j % period)*32 + i, ((j+1) % period)*32 + i
    return ((_grid[a]*(1-u)+_grid[a+1]*u)*(1-v)
            + (_grid[b]*(1-u)+_grid[b+1]*u)*v)


def clamp(x):
    return min(1., max(0., x))


def field(x, h, t, kind):
    # Faster small-scale eddies move upward through a slower column.
    drift = noise(4+x, 2.7*h-4*t, 4)
    u = x + (.045+.15*h)*drift
    wide = noise(9+u*3, 3*h-5*t, 5)
    fine = noise(12+u*7+.42*wide, 6*h-12*t, 12)
    thread = noise(16+u*12+fine*.7, 12*h-23*t, 23)
    plume = .58*wide + .29*fine + .13*thread
    if kind == 'wick':
        # A small steady wick feeds a single, translucent plume.
        u = x + h*h*(.19*drift+.11*wide) + h*.05*fine
        radius = (.86-.54*h-.21*h*h) * (.91+.12*wide)
        density = 1-abs(u)/radius + h*(.17*fine+.07*thread)
        opacity = clamp(density*1.8)*clamp((.97-h+.044*wide)*3.1)
        return clamp(.23+.70*density-.42*h+.08*fine), opacity
    if kind == 'bed':
        # Keep the crossed block planes low so they never outline the tips.
        rim = .485-.68*u*u + .127*plume + .068*fine - h
        return clamp(.41+rim*1.45+.17*thread), float(rim>0)
    edge = abs(u+.05*fine)
    density = .84-.78*h-.85*edge + (.19+.36*h)*plume
    opacity = clamp((density+.10)*2.5)*clamp((1-h)*6)*clamp((1-abs(x))*8)
    heat = clamp(.23+.86*density+.16*fine+.085*thread-.14*h)
    return heat, opacity


def chunk(kind, data):
    return pack('>I', len(data))+kind+data+pack('>I', crc32(kind+data))


def generate(dest):
    for kind, size, names in [('column',64,('amber','azure')),
                              ('wick',32,('wick','soul_wick')),
                              ('bed',32,('campfire_fire','soul_campfire_fire'))]:
        out = dest / 'assets' / ('minecraft' if kind=='bed' else 'ambience') / 'textures/block'
        out.mkdir(parents=True, exist_ok=True)
        warm, cold = bytearray(), bytearray()
        for frame in range(FRAMES):
            for row in range(size):
                warm.append(0)
                cold.append(0)
                for col in range(size):
                    heat, alpha = field((col+.5)*2/size-1, 1-(row+.5)/size, frame/FRAMES, kind)
                    a = round(alpha*255)
                    warm.extend((255, round(112+143*heat), round(22+181*heat**2), a))
                    cold.extend((round(24+186*heat**2), round(144+111*heat), 255, a))
        header = pack('>IIBBBBB',size,size*FRAMES,8,6,0,0,0)
        for name, pixels in zip(names, (warm, cold)):
            (out/(name+'.png')).write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',header)
                                            +chunk(b'IDAT',compress(pixels))+chunk(b'IEND',b''))
            (out/(name+'.png.mcmeta')).write_text('{"animation":{"frametime":1}}')
