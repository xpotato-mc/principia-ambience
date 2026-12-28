import numpy as np,subprocess,glob
from scipy import signal
def read(p):return np.frombuffer(subprocess.check_output(['ffmpeg','-loglevel','error','-i',p,'-ar','32000','-ac','1','-f','f32le','-']),'<f4').astype(float)
def levels(x,t=1):
 n=round(32000*t)
 return 20*np.log10(1e-9+x[:len(x)//n*n].reshape(-1,n).std(1))
