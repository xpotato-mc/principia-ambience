"""Run once against clean dev.13 assets. Keep the original tree as a reference."""
from pathlib import Path
import csv,hashlib,json,re,subprocess,sys
import numpy as np
from scipy import ndimage,signal
from scan import read
root=Path('assets/ambience')
base=Path(sys.argv[1])
assert base.resolve()!=(root/'sounds').resolve()
events=json.loads((root/'sounds.json').read_text())
langs={k:json.loads((root/'lang'/(k+'.json')).read_text()) for k in ('ja_jp','en_us')}
sources={r['sound']['id']:r for r in json.loads(Path('field-recordings.json').read_text())}
credits=Path('INSECT-CREDITS.txt')
note=credits.read_text().split('Audio RC1')[0].rstrip()+'''

Audio RC1
Selected existing wildlife clips: additional spectral filtering, gain adjustment and Vorbis encoding.
matsu, kane and emma: new excerpts from the credited originals. Existing licences retained.
New recordings: mono excerpts, bandpass, spectral noise reduction, gain, fades and Vorbis encoding.
'''
rate=32000
def filter_noise(x,strength,loop=False):
    # Smooth the noise estimate across time and adjacent frequencies. Never mute frames.
    pad=2048 if loop else 0
    a=np.pad(x,pad,mode='wrap') if pad else x
    kw=dict(fs=rate,nperseg=1024,noverlap=832)
    f,t,z=signal.stft(a,**kw)
    p=ndimage.gaussian_filter(abs(z)**2,(1.3,3.2))
    n=np.percentile(p,22,axis=1,keepdims=True)
    gain=.16+.84*p/(p+strength*n+1e-20)
    return signal.istft(z*gain,**kw)[1][pad:pad+len(x)]
def levels(x):
    a=x[:len(x)//640*640].reshape(-1,640).std(1)
    return np.percentile(a,[15,90])
def db(a):
    return round(20*np.log10(max(a,1e-10)),2)
def save(key,x):
    assert np.isfinite(x).all()
    x=x*min(1,.38/max(abs(x)))
    out=root/'sounds'/(key+'.ogg')
    subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','32000','-ac','1','-i','-','-c:a','libvorbis','-q:a','7',str(out)],input=x.astype('<f4').tobytes(),check=True)
    return read(str(out))
def original(sid):
    path=Path('wildlife')/str(sid)
    if isinstance(sid,int):
        row=sources[sid]
        assert hashlib.sha256(path.read_bytes()).hexdigest()==row['sha256']
    return read(str(path))
def render(sid,lo,hi,start,end,target):
    x=original(sid)
    x=signal.sosfiltfilt(signal.butter(6,[lo,hi],fs=rate,btype='bandpass',output='sos'),x)
    a=filter_noise(x,4.2)[round(start*rate):round(end*rate)].copy()
    ramp=np.sin(np.linspace(0,np.pi/2,3000))**2
    a[:len(ramp)]*=ramp
    a[-len(ramp):]*=ramp[::-1]
    return .23*np.tanh(a*target/levels(a)[1]/.23)
insects={
 'matsu':('matsumushi.mp3',4860,6190,[(.58,2.30),(4.43,5.68),(8.60,10.11)]),
 'kane':('kanetataki.mp3',5710,7060,[(.01,1.62),(1.63,3.51),(6.43,8.78)]),
 'emma':('enma-kourogi.mp3',2970,4430,[(.01,1.96),(7.24,8.46),(8.48,10.35)])}
birds={
 'oruri':('オオルリがさえずる','Blue-and-white flycatcher sings',[(214152,2820,4850,0,1.65),(214152,2670,4880,4.45,7.06),(214152,2890,4650,9.78,12.73)]),
 'kibitaki':('キビタキがさえずる','Narcissus flycatcher sings',[(1998114,2950,5500,3.53,5.13),(1998114,3030,5500,10.01,11.75),(1998114,3080,5480,16.58,18.23)]),
 'isohiyo':('イソヒヨドリがさえずる','Blue rock thrush sings',[(1849242,2010,4410,1.1,3.92),(1849242,2160,4610,14.92,18.17),(1682639,1800,5540,11.81,14.44)]),
 'mozu':('モズが鳴く','Bull-headed shrike calls',[(2220066,1700,6780,1.12,3.11),(2220066,1710,6750,11.39,13.27),(2220066,1700,6780,14.22,16.85)])}
report=[]
for path in sorted(base.glob('*.ogg')):
    stem=path.stem
    key=stem[:-1]
    x=read(str(path))
    lo,hi=levels(x)
    loop=key.removesuffix('_far') in 'field bell bush ash abura higurashi'.split()
    act='keep'
    y=x
    if key in insects:
        sid,l,h,spans=insects[key]
        y=save(stem,render(sid,l,h,*spans[int(stem[-1])],.036))
        act='recut'
    elif key in 'wind still leaves stream rain embers snap wick'.split():
        act='effect'
    elif key=='wolf' or key in ['umineko','yotaka','sankocho','toratsugumi']:
        act='keep'
    elif db(hi/lo)<21 or key in ['uguisu','coqui','mejiro']:
        b=filter_noise(x,1.15 if loop or key in ['howler','minmin','tsukutsuku','kuma'] else 3.8,loop)
        b*=min(1.7,hi/levels(b)[1])
        if db(levels(b)[0]/lo)<-.85:
            y=save(stem,b)
            act='spectral'
            assert abs(len(x)-len(y))<=256
    report.append([stem,act,db(lo),db(hi),*map(db,levels(y)),db(max(abs(y)))])
for key,(ja,en,parts) in birds.items():
    sub='ambience.subtitle.'+key
    langs['ja_jp'][sub]=ja
    langs['en_us'][sub]=en
    e=events[key]={'subtitle':sub,'sounds':[]}
    for i,part in enumerate(parts):
        stem=key+str(i)
        y=save(stem,render(*part,.041))
        report.append([stem,'new','','',*map(db,levels(y)),db(max(abs(y)))])
        e['sounds'].append({'name':'ambience:'+stem,'attenuation_distance':16})
    for sid in sorted(set(p[0] for p in parts)):
        row=sources[sid]
        s=row['sound']
        licence={'cc-by':'CC BY 4.0 https://creativecommons.org/licenses/by/4.0/','cc0':'CC0 https://creativecommons.org/publicdomain/zero/1.0/'}[s['license_code']]
        stems=', '.join(key+str(i) for i,p in enumerate(parts) if p[0]==sid)
        note+=f"{stems} — {row['species']} — {s['attribution']} ({row['recordist']}), {row['observed_on']}\n{licence}\n{row['source']}\n{s['file_url']}\n"
credits.write_text(note)
for f,data in [(root/'sounds.json',events)]+[(root/'lang'/(k+'.json'),v) for k,v in langs.items()]:
    f.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
with open('qa/audio-rc.csv','w',newline='') as f:
    w=csv.writer(f,lineterminator='\n')
    w.writerow(['clip','action','old_p15','old_p90','new_p15','new_p90','peak_dBFS'])
    w.writerows(report)
