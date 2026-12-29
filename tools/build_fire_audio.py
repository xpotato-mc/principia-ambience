"""Rebuild from two CC0 field recordings. Run at repo root with originals/ populated."""
import hashlib
import subprocess as sp
from pathlib import Path
import numpy as np
from scipy import signal as s, ndimage as nd
from scipy.io.wavfile import write
R = 32000
output = Path('assets/ambience/sounds')
output.mkdir(exist_ok=True,parents=True)
scratch = Path('fire-review')
scratch.mkdir(exist_ok=True)
def decode(file):
    return np.frombuffer(sp.check_output(['ffmpeg','-v','error','-i',str(file),'-ac','1','-ar',str(R),'-f','f32le','-']),'<f4').astype(float)
def load(name, digest):
    file=Path('originals')/(name+'.mp3')
    assert hashlib.sha256(file.read_bytes()).hexdigest()==digest
    return decode(file)
def render(name,x):
    assert max(abs(x))<.98
    write(scratch/(name+'.wav'),R,x.astype('float32'))
    dest = output/(name+'.ogg')
    sp.run(['ffmpeg','-y','-loglevel','error','-i',str(scratch/(name+'.wav')),'-c:a','libvorbis','-q:a','6','-map_metadata','-1',str(dest)],check=True)
    return decode(dest)
def band(x,low,high):
    return s.sosfiltfilt(s.butter(3,[low,high],btype='bandpass',fs=R,output='sos'),x)
def rms(x,size):
    return np.sqrt(np.maximum(1e-14,nd.uniform_filter1d(x*x,size)))
def loop(x):
    n = 37*R
    overlap = len(x)-n
    t = np.linspace(0,np.pi/2,overlap)
    return np.r_[x[n:]*np.cos(t)+x[:overlap]*np.sin(t),x[overlap:n]]
def db(x):
    return 20*np.log10(x+1e-12)
def stats(x):
    return np.round(np.percentile(db(np.mean(x[:len(x)//320*320].reshape(-1,320)**2,axis=1)**.5),[0,10,50,90,100]),2)
air=load('350757','53814d6715e9ed901cad254b7977ca8756112fe68a20f1c1641e5ec3a3dc80cb')
# Drop large overloaded pops with short equal-power edits taken from the same recording.
for event,source in zip([3.22,3.45,6.70,10.12,17.52,18.60,21.23,28.40,35.51],
                        [1.6,5.45,8.5,12.6,14.05,19.85,22.8,27.5,36.6]):
    start=int((event-.04)*R)
    width=int(.14*R)
    t=np.minimum(1,s.windows.tukey(width,.42))*np.pi/2
    air[start:start+width]=air[start:start+width]*np.cos(t)+air[int(source*R):int(source*R)+width]*np.sin(t)
assert np.max(np.abs(air))<.89
air=air[R//2:R//2+38*R]
# Use one phase-coherent crossover. Keep only a little sub-bass.
full=band(air,159,12100)
lo=s.sosfiltfilt(s.butter(2,650,fs=R,output='sos'),full)
hi=full-lo
def compress(x,target,power,limit):
    local=rms(x,350)
    floor=np.maximum(.00001,rms(x,4700))
    env=nd.maximum_filter1d(local,275)
    g=np.minimum((np.median(floor)/floor)**power,limit*np.median(floor)/(env+1e-8))
    return x*nd.uniform_filter1d(g,125)*target/np.median(floor)
lo=compress(lo,.022,.60,1.7)
hi=compress(hi,.026,.35,2.2)
mix=lo+hi
g=np.clip(.031/(rms(mix,3100)+1e-8),.6,1.7)**.4
g=np.minimum(g,.074/np.maximum(nd.maximum_filter1d(rms(mix,320),450),1e-8))
g=np.maximum(g,.0205/np.maximum(nd.minimum_filter1d(rms(mix,320),125),1e-8))
g=nd.uniform_filter1d(g,137)
g *= np.minimum(1,.47/(nd.maximum_filter1d(np.abs(mix*g),20)+1e-9))
warm=loop(lo*g)
crackle=loop(hi*g)
mix=warm+crackle
# Position loop boundary in a quiet patch after the crossfade.
d=np.abs(np.diff(mix,prepend=mix[-1]))
index=np.argmin((d+np.abs(mix)*.1+rms(mix,120)*.1)[R:2*R])+R
warm,crackle,mix=[np.roll(v,-index) for v in (warm,crackle,mix)]
# Preserve the original loop phase and the upper-band transients.
# Reduce steady rumble below the crossover and damp low-end swells.
floor=rms(warm,3800)
warm*=.48*np.minimum(1,(np.median(floor)/(floor+1e-10))**.65)
warm=s.sosfiltfilt(s.butter(2,235,fs=R,btype='highpass',output='sos'),np.tile(warm,3))[len(warm):2*len(warm)]
# Retain a continuous floor between pops. The gain is shared so it never
# changes the bass/treble ratio, and the transient guard keeps attacks intact.
for _ in range(3):
    mixed=warm+crackle
    level=np.sqrt(nd.uniform_filter1d(mixed*mixed,320,mode='wrap').clip(1e-12))
    soft=nd.minimum_filter1d(level,190,mode='wrap')
    gain=nd.uniform_filter1d(np.clip(.0127/(soft+1e-9),1,1.55),140,mode="wrap")
    guard=nd.maximum_filter1d(np.abs(mixed),130,mode="wrap")
    gain=np.maximum(1,np.minimum(gain,.46/(guard+1e-9)))
    warm*=gain
    crackle*=gain
mix=warm+crackle
for name,a in [('low',warm),('detail',crackle)]:
    write(scratch/(name+'.wav'),R,a.astype('float32'))
bed=render('embers0',mix)
print('bed',stats(bed),max(abs(bed)),abs(bed[0]-bed[-1]))
pops=load('459703','ab6b60a68fc92981a061b58fffaed2e475a2609e7487138fbb2f09c9b9fdbf75')
snaps=[]
for i,t in enumerate([3.19,16.11,22.89]):
    start=int((t-.025)*R)
    sample=band(pops[start:start+int(.28*R)],310,11500)
    sample*=s.windows.tukey(len(sample),.15)
    sample*=.089/max(rms(sample,320))
    sample=.52*np.tanh(sample/.52)
    snap=render('snap'+str(i),sample)
    print('snap',i,stats(snap),max(abs(snap)))
    snaps.append(snap)
mix=bed.copy()
for i,t in enumerate([2,7,12,19,24,32]):
    snap=snaps[i%3]
    mix[R*t:R*t+len(snap)]+=snap*(.082*.58/.32)
def audition(name,x):
    assert max(abs(x))<.99
    write(scratch/(name+'.wav'),R,np.int16(np.rint(x*32767)))
audition('Ambience-Fire-Mix',mix*(.86/np.max(np.abs(mix))))
parts=[warm[:5*R],crackle[:5*R],bed[:5*R],np.concatenate([np.r_[x,np.zeros(R-len(x))] for x in snaps]),mix[:10*R]]
audition('Ambience-Fire-Stems',np.concatenate([np.r_[a*s.windows.tukey(len(a),.01)*1.6,np.zeros(R)] for a in parts]))
