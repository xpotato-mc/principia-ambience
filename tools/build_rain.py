"""python tools/build_rain.py /path/to/584268.mp3 from the repository root."""
from pathlib import Path
import hashlib,sys,subprocess as sp
import numpy as np
from scipy import signal,ndimage
path=Path(sys.argv[1])
assert hashlib.sha256(path.read_bytes()).hexdigest()=='b79f9077fe56b5ff84d1cf8de61da53a8f1469f76fdc27045805484a0a4c65f8'
rate=24000
raw=np.frombuffer(sp.check_output(['ffmpeg','-v','error','-i',str(path),'-ac','1','-ar',str(rate),'-f','f32le','-']),'<f4')
def band(x,a,b):
    return signal.sosfiltfilt(signal.butter(3,[a,b],fs=rate,btype='bandpass',output='sos'),x)
def save(name,x,gain):
    n=rate*2
    a=np.linspace(0,np.pi/2,n)
    x=np.r_[x[-n:]*np.cos(a)+x[:n]*np.sin(a),x[n:-n]]
    x*=gain/x.std()
    sp.run(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(rate),'-ac','1','-i','-','-c:a','libvorbis','-q:a','3','-map_metadata','-1','assets/ambience/sounds/'+name+'0.ogg'],input=x.astype('<f4').tobytes(),check=True)
# Resynthesise only the long-term spectrum for distant rain, discarding individual impacts.
rng=np.random.default_rng(4139)
f,p=signal.welch(raw[rate*8:rate*61],rate,nperseg=2048)
n=rate*39
amp=np.sqrt(np.interp(np.fft.rfftfreq(n,1/rate),f,ndimage.gaussian_filter1d(p,3)))
wash=np.fft.irfft(amp*np.exp(2j*np.pi*rng.random(len(amp))))
wash=band(wash,160,2700)+.64*band(wash,180,840)
save('rain',wash*np.interp(np.arange(n),np.linspace(0,n,21),rng.uniform(.90,1.06,21)),.050)
# Keep the field recording's fine texture with a soft limit on close splashes.
hits=band(raw[rate*69:rate*114],280,4750)
env=np.sqrt(np.maximum(0,ndimage.uniform_filter1d(hits**2,480)))
hits/=np.maximum(1,env/np.median(env)/1.18)**.78
save('patter',hits,.041)
pond=path.with_name('399281.mp3')
assert hashlib.sha256(pond.read_bytes()).hexdigest()=='17cb406fdda26ad1f661d161ac564c3cd35924be3a86aac6ef8ed6317293d426'
water=np.frombuffer(sp.check_output(['ffmpeg','-v','error','-i',str(pond),'-ac','1','-ar',str(rate),'-f','f32le','-']),'<f4')
surface=band(water[rate*3:rate*37],230,5100)
env=np.sqrt(np.maximum(0,ndimage.uniform_filter1d(surface**2,600)))
save('pondrain',surface/np.maximum(1,env/np.median(env)/1.32)**.65,.046)
