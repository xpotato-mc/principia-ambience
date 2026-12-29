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
        axis = x + h*(.39*drift+.16*noise(5,3*h-5*t,5)) + .08*wide
        d = .73+.19*h-.85*h*h-abs(axis)+.06*fine
        rim = clamp(1-abs(d-.16)*5)**2
        fold = clamp(1-abs(axis-.18-.36*wide)*5)**2
        root = clamp(1-h*2)
        mask = clamp(d*6)*clamp((.99-h+.07*drift)*7)*clamp((1-abs(x))*7)
        return (clamp(.20+.43*rim+.32*fold+.48*root+.09*wide),
                mask*clamp(.25+.50*rim+.33*fold+.44*root))
    if kind == 'bed':
        # Opaque cutouts stay below the logs. The upper fire uses alpha blending.
        rim = .058-.34*x*x + .041*fine + .032*thread - h
        return clamp(.08+rim+.10*thread), float(rim>0 and fine>-.22)
    if kind == 'coal':
        radius = x*x + (2*h-1)**2
        c = noise(14+10*x, 18*h, 24)
        heat = clamp(.32+.18*wide+.08*fine+.19*c+.05*drift)
        return heat, clamp((.94-radius+.13*fine)*4)
    # Light is strongest along the tangents of a thin, folded flame sheet.
    # Warp the fold with the same rising field as the outside silhouette.
    axis = u + (.20+.17*h)*wide + .105*fine
    d = .92-.64*h-abs(axis)+.18*wide+.08*fine
    rim = clamp(1-abs(d-.13)*7)**2
    inner = clamp(1-abs(axis+.36*plume-.13)*8)**2
    root = clamp(1-2.4*h)
    mask = clamp(d*6)*clamp((1-h+.09*wide)*5)*clamp((1-abs(x))*8)
    heat = clamp(.15+.50*rim+.38*inner+.34*root+.15*wide+.055*fine)
    opacity = mask*clamp(.19+.62*rim+.44*inner+.23*root+.13*wide)
    return heat, opacity


def chunk(kind, data):
    return pack('>I', len(data))+kind+data+pack('>I', crc32(kind+data))


def generate(dest):
    for kind, size, names in [('column',64,('amber','azure')),
                              ('coal',16,('charcoal','soul_charcoal')),
                              ('wick',64,('wick','soul_wick')),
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
                    if kind=='coal':
                        warm.extend((round(78+174*heat),round(37+90*heat**2),round(19+24*heat**3),a))
                    else:
                        warm.extend((255, round(74+177*heat), round(6+148*heat**2), a))
                    cold.extend((round(24+186*heat**2), round(144+111*heat), 255, a))
        header = pack('>IIBBBBB',size,size*FRAMES,8,6,0,0,0)
        for name, pixels in zip(names, (warm, cold)):
            (out/(name+'.png')).write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',header)
                                            +chunk(b'IDAT',compress(pixels))+chunk(b'IEND',b''))
            (out/(name+'.png.mcmeta')).write_text('{"animation":{"frametime":1}}')
