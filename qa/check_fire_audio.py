"""Regression check at the 10 ms scale. ffmpeg only, no new Python dependencies."""
from array import array
from math import log10
from pathlib import Path
from subprocess import check_output
import sys

def pcm(name):
    samples=array('f',check_output(['ffmpeg','-v','error','-i',str(Path('assets/ambience/sounds')/name),
                                   '-ar','32000','-ac','1','-f','f32le','-']))
    if sys.byteorder!='little': samples.byteswap()
    return samples

def levels(samples):
    return [10*log10(max(1e-15,sum(x*x for x in samples[i:i+320])/320))
            for i in range(0,len(samples)-319,320)]

bed=pcm('embers0.ogg')
assert len(bed)==37*32000
assert abs(bed[0]-bed[-1])<.01
assert min(levels(bed))>-39 and max(levels(bed))< -20
for n in range(3):
    snap=pcm('snap%d.ogg'%n)
    for moment in (6.16,6.87,9.54,12.17,37.0):
        pos=int(moment*32000)
        dry=[bed[(pos+i)%len(bed)]*.32 for i in range(len(snap))]
        mixed=[a+b*.082*.58 for a,b in zip(dry,snap)]
        diff=[a-b for a,b in zip(levels(mixed),levels(dry))]
        assert min(diff)>-1 and max(diff)<3,(n,moment,min(diff),max(diff))
        print(n,moment,round(min(diff),2),round(max(diff),2))
