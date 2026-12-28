"""Original environmental effects. Render extra audio and overlap the seam."""
import numpy as np, subprocess,json
from scipy.signal import butter,sosfilt
from pathlib import Path
root=Path('assets/ambience')
events={};lang={'ja_jp':{},'en_us':{}}
sr=32000
def noise(lo,hi,size):
    a=sosfilt(butter(2,[lo,hi],fs=sr,btype='bandpass',output='sos'),r.normal(size=size))
    return a/a.std()
def drift(f):
    return np.interp(t,np.linspace(0,t[-1],max(3,int(t[-1]*f))),r.uniform(.36,1.15,max(3,int(t[-1]*f))))
def pulse(s,amp,low,high,tau):
    i=int(s*sr)
    if i>=n:return
    u=t[:min(int(sr*tau*7),n-i)]
    if len(u)<20 or i<0:return
    a=noise(low,high,len(u))
    x[i:i+len(u)]+=amp*(1-np.exp(-u/.0016))*a*np.exp(-u/tau)
spec=[
 ('embers',37,11,'熾火が燃える','Embers burn'),
 ('leaves',31,10,'木の葉がそよぐ','Leaves rustle'),
 ('stream',29,10,'水が流れる','Water burbles'),
 ('rain',41,16,'雨が降る','Rain falls'),
 ('insects',43,15,'虫が鳴く','Insects chirp'),
 ('snap',.59,10,'薪が爆ぜる','Log pops'),
 ('wick',.53,4,'松明がかすかに燃える','Torch sputters')]
for index,(name,length,radius,ja,en) in enumerate(spec):
    files=[];key='ambience.subtitle.'+name
    lang['ja_jp'][key]=ja;lang['en_us'][key]=en
    for v in range(3 if length<1 else 1):
        r=np.random.default_rng(309+index*17+v)
        fade=sr*2 if length>1 else 0
        n=int(length*sr)+fade;t=np.arange(n)/sr
        if name in ('embers','wick','snap'):
            x=(noise(115,420,n)*.46*drift(1.3)+noise(380,1450,n)*.21*drift(3)+noise(1300,4800,n)*.049*drift(6))*drift(.27)
            for s in r.uniform(0,t[-1],int(length*2.1)):
                for j in range(r.integers(1,5)):
                    pulse(s+j*r.uniform(.016,.05),r.uniform(.09,.59),620,3400,r.uniform(.009,.033))
            if name=='snap':
                x*=.12
                for s,a in [(.048,2.1),(.09,.92),(.17,.4)]:
                    pulse(s,a,470,2900,.025);pulse(s,a*.5,160,720,.046)
        elif name=='leaves':
            x=(noise(280,1050,n)*.42+noise(1200,5500,n)*.23*drift(7)+noise(3900,7800,n)*.038)*drift(.31)**2*drift(1.5)
            for s in r.uniform(0,t[-1],210):pulse(s,.12,1300,4900,.072)
        elif name=='rain':
            x=(noise(150,760,n)*.37+noise(570,3600,n)*.28+noise(3500,8200,n)*.09)*(.68+.32*drift(.27))
            for s in r.uniform(0,t[-1],2300):
                f=r.uniform(390,2100);pulse(s,r.uniform(.15,1.4),f,f*1.8,r.uniform(.007,.032))
        elif name=='stream':
            x=(noise(170,820,n)*.41+noise(780,3300,n)*.21)*(.65+.35*drift(1))
            for s in r.uniform(0,t[-1]-.1,1350):
                i=int(s*sr);u=t[:2400];f=r.uniform(320,1470)
                x[i:i+len(u)]+=r.uniform(.12,1.18)*np.sin(2*np.pi*f*(u+u*u*3))*np.exp(-u*80)*(1-np.exp(-u*1400))
        else:
            x=noise(800,3400,n)*.013
            for f in (2780,3460,3970):
                s=r.uniform(0,3)
                while s<t[-1]-1.6:
                    a=r.uniform(.08,.31);dt=r.uniform(.058,.094)
                    for j in range(r.integers(3,10)):
                        i=int((s+j*dt)*sr);u=t[:int(dt*sr*.69)]
                        x[i:i+len(u)]+=a*np.sin(np.pi*u/u[-1])**2*(np.sin(2*np.pi*(f+r.normal()*25)*u+.38*np.sin(2*np.pi*105*u))+.19*noise(f-220,f+220,len(u)))
                    s+=r.uniform(1.6,5.8)
        if fade:
            ramp=np.linspace(0,np.pi/2,fade)
            x[:fade]=x[:fade]*np.sin(ramp)+x[-fade:]*np.cos(ramp);x=x[:-fade]
        else:x*=np.clip(np.minimum(t,t[-1]-t)/.04,0,1)
        x=.38*np.tanh(x*.064/x.std()/.38)
        fname=name+str(v)
        subprocess.run(['ffmpeg','-y','-loglevel','error','-f','f32le','-ar',str(sr),'-ac','1','-i','-','-c:a','libvorbis','-q:a','5',str(root/'sounds'/(fname+'.ogg'))],input=x.astype('<f4').tobytes(),check=True)
        files.append(dict(name='ambience:'+fname,attenuation_distance=radius))
    events[name]=dict(subtitle=key,sounds=files)
(root/'sounds.json').write_text(json.dumps(events,indent=2)+'\n')
for locale,labels in lang.items():(root/'lang'/(locale+'.json')).write_text(json.dumps(labels,ensure_ascii=False,indent=2)+'\n')
