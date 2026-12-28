"""Run after prepare_more.py with credited original WAVs in wildlife/."""
import pathlib,json,subprocess as sp,numpy as np
from scipy import signal
from scan import read
p=pathlib.Path('assets/ambience')
events=json.loads((p/'sounds.json').read_text())
langs={k:json.loads((p/'lang'/(k+'.json')).read_text()) for k in ('ja_jp','en_us')}
credits=pathlib.Path('INSECT-CREDITS.txt')
base=credits.read_text().split('Japanese field recordings dev.12')[0].rstrip()+"""

Japanese field recordings dev.12
Each WAV was excerpted, filtered, levelled, faded, mixed to mono and encoded as Vorbis.
mejiro0 and mejiro1: 1915707.wav. mejiro2: 1915711.wav.
Zosterops japonicus — quercus_e, Shinjuku, Tokyo, Japan, 2026-04-19
CC0 https://creativecommons.org/publicdomain/zero/1.0/
https://www.inaturalist.org/observations/356956047
https://static.inaturalist.org/sounds/1915707.wav?1777580662
https://static.inaturalist.org/sounds/1915711.wav?1777580777
umineko0–2: 1610639.wav. Larus crassirostris — © Jono (spint), Notsuke, Betsukai, Hokkaido, Japan, 2025-08-21
CC BY https://creativecommons.org/licenses/by/4.0/
https://www.inaturalist.org/observations/307839762
https://static.inaturalist.org/sounds/1610639.wav?1755727775
"""
for key,ja,en,parts in [
 ('mejiro','メジロがさえずる','Japanese white-eye sings',[(1915707,0,1.96),(1915707,1.98,4.33),(1915711,3.06,7.52)]),
 ('umineko','ウミネコが鳴く','Black-tailed gull calls',[(1610639,.04,1.12),(1610639,5.42,7.97),(1610639,9.48,12.21)])]:
 sub='ambience.subtitle.'+key
 langs['ja_jp'][sub]=ja
 langs['en_us'][sub]=en
 e=events[key]={'subtitle':sub,'sounds':[]}
 for i,(src,start,end) in enumerate(parts):
  a=read('wildlife/'+str(src)+'.wav')
  if key=='umineko':
   a=signal.sosfiltfilt(signal.butter(8,[640,2660],fs=32000,btype='bandpass',output='sos'),a)
  else:
   a=signal.sosfiltfilt(signal.butter(4,[2440,6900],fs=32000,btype='bandpass',output='sos'),a)
  b=a[round(start*32000):round(end*32000)].copy()
  b=.19*np.tanh(b*.03/b.std()/.19)
  ramp=np.sin(np.linspace(0,np.pi/2,4200))**2
  b[:len(ramp)]*=ramp;b[-len(ramp):]*=ramp[::-1]
  stem=key+str(i)
  sp.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','32000','-ac','1','-i','-','-c:a','libvorbis','-q:a','6',str(p/'sounds'/(stem+'.ogg'))],input=b.astype('<f4').tobytes(),check=True)
  e['sounds'].append({'name':'ambience:'+stem,'attenuation_distance':16})
credits.write_text(base)
for f,data in [(p/'sounds.json',events)]+[(p/'lang'/(k+'.json'),v) for k,v in langs.items()]:
 f.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
