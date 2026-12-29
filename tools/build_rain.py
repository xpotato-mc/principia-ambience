"""Run python tools/build_rain.py /path/to/584268.mp3 with 399281.mp3 beside it."""
from pathlib import Path
import hashlib,sys,subprocess as sp
import numpy as np
from scipy import signal,ndimage

rate=44100
def load(path,digest):
    if hashlib.sha256(path.read_bytes()).hexdigest()!=digest:
        raise ValueError(f"Unexpected input {path}")
    raw=sp.check_output(['ffmpeg','-v','error','-i',str(path),'-ac','2','-ar',str(rate),'-f','f32le','-'])
    return np.frombuffer(raw,'<f4').reshape(-1,2)

def band(x,lo,hi):
    sos=signal.butter(2,[lo,hi],fs=rate,btype='bandpass',output='sos')
    return signal.sosfiltfilt(sos,x,axis=0)

def soften(x,threshold,amount):
    # Shared envelope keeps stereo positions stable through close splashes.
    power=(x*x).mean(axis=1)
    fast=ndimage.uniform_filter1d(power,int(rate*.014))
    slow=ndimage.uniform_filter1d(power,int(rate*.85))
    relative=np.sqrt(np.maximum(0,fast)/(slow+1e-12))
    gain=np.maximum(1,relative/threshold)**(-amount)
    return x*ndimage.uniform_filter1d(gain,int(rate*.006))[:,None]

def save(name,x,target,side):
    mid=x.mean(axis=1,keepdims=True)
    x=mid+side*(x-mid)
    n=rate*3
    t=np.linspace(0,np.pi/2,n)[:,None]
    x=np.vstack((x[-n:]*np.cos(t)+x[:n]*np.sin(t),x[n:-n]))
    x*=target/x.std()
    assert np.max(abs(x))<.85
    sp.run(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(rate),'-ac','2','-i','-',
            '-c:a','libvorbis','-q:a','5','-map_metadata','-1','assets/ambience/sounds/'+name+'0.ogg'],
           input=x.astype('<f4').tobytes(),check=True)

path=Path(sys.argv[1])
grass=load(path,'b79f9077fe56b5ff84d1cf8de61da53a8f1469f76fdc27045805484a0a4c65f8')
# Two separate stretches of distant rain soften isolated drops without synthetic noise.
def distant(start):
    part=grass[start*rate:(start+48)*rate]
    return soften(band(part,145,2150)+.95*band(part,170,860),.98,1.1)
save('rain',distant(3)+.86*distant(53),.034,.72)
near=grass[104*rate:166*rate]
save('patter',soften(band(near,230,4200)+.18*band(near,900,10400),1.26,.8),.030,.89)
pond=load(path.with_name('399281.mp3'),'17cb406fdda26ad1f661d161ac564c3cd35924be3a86aac6ef8ed6317293d426')
water=pond[2*rate:36*rate]
save('pondrain',soften(band(water,225,6000)+.12*band(water,1300,10500),1.37,.67),.033,1)
