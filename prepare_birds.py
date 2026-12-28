"""Run after prepare_coast.py. Input files in wildlife/ named by sound ID."""
from pathlib import Path
import hashlib,json,subprocess
import numpy as np
from scipy import signal,ndimage
from scan import read

root=Path('assets/ambience')
sources={r['sound']['id']:r for r in json.loads(Path('field-recordings.json').read_text())}
events=json.loads((root/'sounds.json').read_text())
langs={k:json.loads((root/'lang'/(k+'.json')).read_text()) for k in ('ja_jp','en_us')}
credits=Path('INSECT-CREDITS.txt')
note=credits.read_text().split('Field edits dev.13')[0].rstrip()+"""

Field edits dev.13
umineko0–2 above: additional time-frequency noise reduction and foreground level matching.
New excerpts below: bandpass, spectral noise reduction, mono, level adjustment, fades, Vorbis.
CC BY 4.0 https://creativecommons.org/licenses/by/4.0/
"""
rate=32000
def band(x,lo,hi):
    return signal.sosfiltfilt(signal.butter(8,[lo,hi],fs=rate,btype='bandpass',output='sos'),x)

# Times in the original recording, with the dominant partial in Hz.
tracks=[
 [(0,1020),(.24,1040),(.32,880)],
 [(.42,980),(.58,950),(.75,800)],
 [(1.04,1040),(1.13,950)],
 [(5.46,860),(5.58,1120),(5.62,1070)],
 [(5.68,930),(5.82,880)],[(5.96,850),(6.11,820)],
 [(6.56,840),(6.62,980),(6.68,890)],
 [(6.73,990),(6.81,1110),(6.93,930)],
 [(7.44,890),(7.55,1090),(7.71,850)],
 [(9.48,910),(9.54,1220),(9.63,1150),(9.73,1200),(9.77,1120)],
 [(10,890),(10.19,850)],[(10.5,848),(10.64,815)],
 [(11.53,900),(11.64,1000),(11.78,940),(11.85,820)]]

def clean(x,gull):
    kw=dict(fs=rate,nperseg=1536,noverlap=1408,nfft=2048)
    f,t,z=signal.stft(x,**kw)
    power=ndimage.gaussian_filter(abs(z)**2,(1.6,3))
    noise=np.percentile(power,35,axis=1,keepdims=True)
    gain=power/(power+3.5*noise+1e-18)
    if gull:
        mask=np.zeros_like(power)
        for curve in tracks:
            times,hz=zip(*curve)
            idx=np.where((t>times[0]-.12)&(t<times[-1]+.17))[0]
            u=t[idx]
            env=np.exp(-np.maximum.reduce([(times[0]-u)/.044,(u-times[-1])/.065,u*0])**2)
            center=np.interp(u,times,hz)
            for ratio,width,scale in [(.5,75,.48),(1,145,1),(1.5,110,.43),(2,162,.62),(2.5,140,.32),(3,155,.32)]:
                w=(f[:,None]-ratio*center)/width
                mask[:,idx]=np.maximum(mask[:,idx],scale*env*np.exp(-.5*w*w))
        gain=(.025+.975*mask)*(.12+.88*gain)
    else:
        gain=.10+.90*gain
    return signal.istft(z*gain,**kw)[1][:len(x)]

def cut(x,start,end):
    return x[round(start*rate):round(end*rate)].copy()
def fade(x):
    ramp=np.sin(np.linspace(0,np.pi/2,4200))**2
    x[:len(ramp)]*=ramp
    x[-len(ramp):]*=ramp[::-1]
    return x
for key,sid,ja,en,lo,hi,parts in [
 ('umineko',1610639,'ウミネコが鳴く','Black-tailed gull calls',400,3200,[(.04,1.12),(5.42,7.97),(9.48,12.21)]),
 ('toratsugumi',777883,'トラツグミが鳴く',"White’s thrush whistles",2850,3490,[(1.28,2.92),(6.85,8.22),(11.97,13.42)]),
 ('yotaka',2054978,'ヨタカが鳴く','Grey nightjar calls',620,2120,[(.36,2.56),(6.13,8.31),(9.56,12.31)]),
 ('sankocho',1481622,'サンコウチョウがさえずる','Japanese paradise flycatcher sings',1550,4950,[(.21,1.99),(2,3.94),(12.56,14.93)])]:
    gull=key=='umineko'
    src=Path('wildlife')/(str(sid)+('.wav' if gull else ''))
    row=sources[sid]
    assert hashlib.sha256(src.read_bytes()).hexdigest()==row['sha256']
    if not gull:
        s=row['sound']
        assert s['license_code']=='cc-by'
        note+=f"{key}0–2: {row['species']} — {s['attribution']} ({row['recordist']}), {row['observed_on']}\n{row['source']}\n{s['file_url']}\n"
    x=read(str(src))
    y=clean(band(x,lo,hi),gull)
    sub='ambience.subtitle.'+key
    langs['ja_jp'][sub]=ja
    langs['en_us'][sub]=en
    e=events[key]={'subtitle':sub,'sounds':[]}
    for i,(start,end) in enumerate(parts):
        b=cut(y,start,end)
        b=fade(.19*np.tanh(b*.03/b.std()/.19))
        if gull:
            old=cut(band(x,640,2660),start,end)
            old=fade(.19*np.tanh(old*.03/old.std()/.19))
            u,v=[(.4,.68),(2.03,2.29),(2.08,2.36)][i]
            b*=cut(old,u,v).std()/cut(b,u,v).std()
        name=key+str(i)
        subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','32000','-ac','1','-i','-','-c:a','libvorbis','-q:a','6',str(root/'sounds'/(name+'.ogg'))],input=b.astype('<f4').tobytes(),check=True)
        e['sounds'].append({'name':'ambience:'+name,'attenuation_distance':16})
credits.write_text(note)
for f,data in [(root/'sounds.json',events)]+[(root/'lang'/(k+'.json'),v) for k,v in langs.items()]:
    f.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
