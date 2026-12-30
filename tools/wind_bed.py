"""Create a balanced stereo bed from the existing seamless mono wind loop."""
import subprocess
from array import array
from functools import lru_cache
from pathlib import Path

def decode(data):
    raw=subprocess.check_output(['ffmpeg','-v','error','-i','-','-f','f32le','-'],input=data)
    return array('f',raw)

@lru_cache(maxsize=1)
def stereo_wind():
    mono=decode(Path('assets/ambience/sounds/wind0.ogg').read_bytes())
    # Circular offsets preserve the seam. The common component keeps the
    # centre stable; neither ear is a delayed copy of the other.
    n=len(mono)
    left=mono[n//3:]+mono[:n//3]
    right=mono[2*n//3:]+mono[:2*n//3]
    pcm=array('f')
    for mid,a,b in zip(mono,left,right):
        pcm.append(.78*mid+.62*a)
        pcm.append(.78*mid+.62*b)
    return subprocess.check_output(['ffmpeg','-v','error','-f','f32le','-ar','32000',
        '-ac','2','-i','-','-fflags','+bitexact','-flags:a','+bitexact','-c:a','libvorbis','-q:a','6','-f','ogg','-'],input=pcm.tobytes())

def check(data):
    pcm=decode(data)
    assert len(pcm)>=34*32000*2
    left,right=pcm[::2],pcm[1::2]
    power=lambda v:sum(x*x for x in v)
    l,r=power(left),power(right)
    corr=sum(a*b for a,b in zip(left,right))/(l*r)**.5
    assert .98<l/r<1.02 and .4<corr<.8,(l/r,corr)
    print('Wind L/R power ratio %.4f, correlation %.3f'%(l/r,corr))

if __name__=='__main__':
    check(stereo_wind())
