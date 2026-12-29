"""Run at the repository root. Point argv[1] to the CC0 HQ MP3s in FIELD-AUDIO.md."""
from pathlib import Path
import subprocess as sp,sys,hashlib,json
import numpy as np
from scipy import signal
src=Path(sys.argv[1])
root=Path('assets/ambience')
R=24000
manifest=json.loads(Path('field-sources.json').read_text())
def load(i):
    f=src/(str(i)+'.mp3')
    assert hashlib.sha256(f.read_bytes()).hexdigest()==manifest[str(i)]['sha256']
    return np.frombuffer(sp.check_output(['ffmpeg','-v','error','-i',str(f),'-ac','1','-ar',str(R),'-f','f32le','-']),'<f4')
def save(key,x,target,cut,repeat=False):
    x=signal.sosfiltfilt(signal.butter(3,[cut,10000],btype='bandpass',fs=R,output='sos'),x)
    if repeat:
        k=int(.55*R)
        a=np.linspace(0,np.pi/2,k)
        x=np.r_[x[-k:]*np.cos(a)+x[:k]*np.sin(a),x[k:-k]]
        q=np.argmin(np.abs(np.diff(x)[:R])+abs(x[:R])*.12)
        x=np.roll(x,-q-1)
    else:
        x*=signal.windows.tukey(len(x),.17)
    x*=min(target/x.std(),.72/np.max(abs(x)))
    sp.run(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(R),'-ac','1','-i','-','-c:a','libvorbis','-q:a','3','-map_metadata','-1',str(root/'sounds'/(key+'.ogg'))],input=x.astype('<f4').tobytes(),check=True)
for kind,i,cut,gain in [('canopy',403050,420,.048),('brook',584269,220,.060)]:
    field=load(i)
    for k in range(8):
        start=int((.6+8*k)*R)
        save(kind+str(k),field[start:start+int((7.05+.11*k)*R)],gain,cut,True)
for key,i,start,end,cut,gain in [
 ('creak0',554651,1.26,3.15,210,.039),('creak1',554651,10.8,12.2,210,.039),
 ('rustle0',336652,.15,1.5,490,.055),('rustle1',336652,4.3,6.4,490,.055),
 ('splash0',210427,0,1.75,280,.048),('drop0',451126,0,1,420,.032)]:
    save(key,load(i)[int(start*R):int(end*R)],gain,cut)
