"""Check recurring narrow peaks in the decoded fire bed, independently of its gain."""
from pathlib import Path
import subprocess
import sys
import numpy as np
from scipy.ndimage import median_filter

source = Path(sys.argv[1]) if len(sys.argv)>1 else Path('assets/ambience/sounds/embers0.ogg')
pcm = np.frombuffer(subprocess.check_output(['ffmpeg','-v','error','-i',str(source),
                     '-ar','32000','-ac','1','-f','f32le','-']),'<f4')
assert len(pcm)==37*32000
assert np.all(np.isfinite(pcm)) and np.max(np.abs(pcm))<.97
frames = pcm.reshape(-1,32000)*np.hanning(32000)
db = 20*np.log10(1e-10+np.abs(np.fft.rfft(frames)))
delta = np.median(db-median_filter(db,size=(1,31)),axis=0)
peak = np.argmax(delta[100:11001])+100
print('Largest persistent narrow peak (100–11000 Hz): %.2f dB at %d Hz'%(delta[peak],peak))
for freq in [320,480,640,1080,1600,4600,6800]:
    print('%d Hz: %+.2f dB'%(freq,delta[freq]))
assert delta[peak]<9, 'check source for ringing or periodic artefacts'
