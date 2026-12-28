"""Run from source directory with wildlife/ containing the credited originals."""
import pathlib,json,subprocess as sp,numpy as np
from scipy import signal
from scan import read
p=pathlib.Path('assets/ambience')
events=json.loads((p/'sounds.json').read_text())
langs={k:json.loads((p/'lang'/(k+'.json')).read_text()) for k in ('ja_jp','en_us')}
credits=pathlib.Path('INSECT-CREDITS.txt')
base=credits.read_text().split('Birds and frogs (dev.8)')[0].rstrip()+'\n\nBirds and frogs (dev.8)\nShortened, filtered, levelled, faded and encoded as mono Vorbis. Adaptations of CC BY-SA recordings retain the respective licence.\n'
for key,ja,en,name,author,lic,low,high,parts in [
 ('blackbird','クロウタドリがさえずる','Blackbird sings','2020-06-22_Amsel_4_Uhr_früh_Wien.ogg','Hubertl','4.0',1100,4800,[(2.8,5.6),(7.6,9.5),(15.2,17.4)]),
 ('dove','シラコバトが鳴く','Collared dove coos','Streptopelia_decaocto_-_Eurasian_Collared_Dove_-_XC82758.ogg','Jonathon Jongsma (XC82758)','3.0',240,1120,[(.52,2.28),(5.45,7.2),(8.95,10.82)]),
 ('treefrog','ヨーロッパアマガエルが鳴く','European tree frog calls','Laubfrosch_Balzruf.OGG','Rabe19',None,720,3100,[(.02,1.88),(2.17,3.87)])]:
 a=signal.sosfilt(signal.butter(4,[low,high],fs=32000,btype='bandpass',output='sos'),read('wildlife/'+name))
 subtitle='ambience.subtitle.'+key
 langs['ja_jp'][subtitle]=ja
 langs['en_us'][subtitle]=en
 e=events[key]={'subtitle':subtitle,'sounds':[]}
 for i,(start,end) in enumerate(parts):
  b=a[round(start*32000):round(end*32000)].copy()
  b=.21*np.tanh(b*.034/b.std()/.21)
  ramp=np.sin(np.linspace(0,np.pi/2,5600))**2
  b[:len(ramp)]*=ramp;b[-len(ramp):]*=ramp[::-1]
  stem=key+str(i)
  sp.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','32000','-ac','1','-i','-','-c:a','libvorbis','-q:a','6',str(p/'sounds'/(stem+'.ogg'))],input=b.astype('<f4').tobytes(),check=True)
  e['sounds'].append({'name':'ambience:'+stem,'attenuation_distance':16})
 base+=key+' — '+author+' — '+('CC BY-SA '+lic+' https://creativecommons.org/licenses/by-sa/'+lic+'/' if lic else 'Public domain (released by author)')+'\nhttps://commons.wikimedia.org/wiki/File:'+name+'\n'
credits.write_text(base)
for f,data in [(p/'sounds.json',events)]+[(p/'lang'/(k+'.json'),v) for k,v in langs.items()]:
 f.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
