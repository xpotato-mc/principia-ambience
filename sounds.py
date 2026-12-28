"""Build deterministic, original non-musical mono effects using filtered noise."""
import json, subprocess
from pathlib import Path
import numpy as np
from scipy.signal import butter,sosfilt
root=Path('assets/ambience')
r=np.random.default_rng(8126)
fs=44100
events={}
for name,duration,count,radius in [('wick',.47,4,5),('snap',.62,6,14),('embers',2.4,5,11)]:
    files=[]
    for v in range(count):
        t=np.arange(int(fs*duration))/fs
        def noise(lo,hi):
            a=sosfilt(butter(3,[lo,hi],fs=fs,btype='band',output='sos'),r.normal(size=len(t)))
            return a/a.std()
        a=(noise(85,380)*.28+noise(400,1700)*.12+noise(3100,8700)*.035)
        a*=np.interp(t,np.linspace(0,duration,16),r.uniform(.24,1,16))*np.sin(np.pi*t/duration)**1.6
        for i in range({'wick':5,'snap':9,'embers':51}[name]):
            u=np.maximum(0,t-(.045 if name=='snap' and i==0 else r.uniform(.015,duration*.92)))
            amp=2.5 if name=='snap' and i==0 else r.uniform(.05,.55)
            f=r.uniform(550,2100)
            a+=amp*(1-np.exp(-u*5000))*np.exp(-u*r.uniform(55,390))*(noise(1300,10500)*.55+np.sin(6.283*f*u)*.21)
        a*=np.minimum(1,(duration-t)*120)
        a=np.tanh(a/np.max(abs(a))*1.4)*.76
        path=f'{name}{v}'
        subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(fs),'-ac','1','-i','-','-c:a','libvorbis','-q:a','5',str(root/'sounds'/(path+'.ogg'))],input=a.astype('<f4').tobytes(),check=True)
        files.append(dict(name='ambience:'+path,attenuation_distance=radius))
    events[name]=dict(subtitle='ambience.subtitle.'+name,sounds=files)
(root/'sounds.json').write_text(json.dumps(events,indent=2)+'\n')
for lang,labels in [('ja_jp',['松明がかすかに燃える','薪が爆ぜる','焚き火が燃える']),('en_us',['Torch sputters','Log pops','Campfire burns'])]:
    (root/'lang'/(lang+'.json')).write_text(json.dumps(dict(zip([v['subtitle'] for v in events.values()],labels)),ensure_ascii=False,indent=2)+'\n')
