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
    if kind == 'haze':
        r = (x+.16*wide)**2 + (2*h-1+.13*fine)**2
        return 0, clamp((1-r)*(.68+.35*wide+.22*fine+.12*thread))*clamp((1-abs(x))*6)*clamp(min(h,1-h)*10)
    if kind == 'cinder':
        return 0, clamp(1.9-2*(x*x+(2*h-1)**2))
    if kind == 'bed':
        # Opaque cutouts stay below the logs. The upper fire uses alpha blending.
        rim = .058-.34*x*x + .041*fine + .032*thread - h
        return clamp(.08+rim+.10*thread), float(rim>0 and fine>-.22)
    if kind == 'hearth':
        grain = noise(13+9*x, 8*h, 16)
        glow = clamp(.82-1.28*h+.19*grain+.09*wide+.07*fine)
        return glow, float(h<.8 or abs(x)<.81)
    if kind == 'coal':
        radius = x*x + (2*h-1)**2
        c = noise(14+10*x, 18*h, 24)
        heat = clamp(.32+.18*wide+.08*fine+.19*c+.05*drift)
        return heat, clamp((.94-radius+.13*fine)*4)
    # Advect folds at different speeds. Warping both coordinates lets
    # rising pockets shear, roll over and break up above the attached base.
    wick = kind == 'wick'
    shear = (.13+.46*h) if wick else (.19+.47*h)
    swirl = noise(5+2.4*u+.66*fine, 4*h-7*t+.68*wide, 7)
    axis = u + shear*(.71*wide+.56*swirl+.30*fine)
    roll = noise(11+4*axis+.43*thread, 6*h-10*t+.98*swirl, 10)
    eddy = .47*wide+.35*roll+.18*fine
    root = clamp(1-2.8*h)
    radius = (.74-.49*h if wick else .87-.56*h)
    density = radius-abs(axis)+(.22+.51*h)*eddy+.07*thread
    cap = clamp((.92-h+.20*eddy+.08*swirl)*6)
    mask = clamp(density*3.5)*cap*clamp((1-abs(x))*7)
    # Broad, broken highlights inside the plume, no silhouette stroke.
    fold = clamp(1-abs(axis+.42*roll-.19*wide)*3.6)*clamp(.49+.83*swirl+.31*fine)
    heat = clamp(.21+.28*root+.31*fold+.23*eddy+.12*roll+.06*thread+.08*density)
    opacity = mask*clamp((.47 if kind=="column" else .34)+.25*root+.32*fold+.23*eddy+.10*roll-.10*h)
    if wick:
        core = clamp(1-abs(axis)*2.1)*clamp(1.25-1.55*h)
        heat = clamp(heat+.11+.26*core)
        opacity = clamp(opacity+mask*(.055+.22*core))
    return heat, opacity


def chunk(kind, data):
    return pack('>I', len(data))+kind+data+pack('>I', crc32(kind+data))


def generate(dest):
    for kind, size, names in [('column',64,('amber','azure')),
                              ('haze',32,('haze',)), ('cinder',16,('cinder',)),
                              ('hearth',32,('hearth',)),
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
                    if kind in ('haze','cinder'):
                        warm.extend((255,255,255,a))
                    elif kind=='hearth':
                        warm.extend((round(28+222*heat),round(18+103*heat**2),round(14+18*heat),a))
                    elif kind=='coal':
                        warm.extend((round(78+174*heat),round(37+90*heat**2),round(19+24*heat**3),a))
                    else:
                        warm.extend((255, round(74+177*heat), round(6+148*heat**2), a))
                    cold.extend((round(24+186*heat**2), round(144+111*heat), 255, a))
        header = pack('>IIBBBBB',size,size*FRAMES,8,6,0,0,0)
        for name, pixels in zip(names, (warm, cold)):
            (out/(name+'.png')).write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',header)
                                            +chunk(b'IDAT',compress(pixels))+chunk(b'IEND',b''))
            (out/(name+'.png.mcmeta')).write_text('{"animation":{"frametime":1}}')
