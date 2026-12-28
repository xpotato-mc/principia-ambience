"""Run from source directory with wildlife/ containing the credited originals."""
import pathlib,json,subprocess as sp,numpy as np
from scipy import signal
from scan import read
p=pathlib.Path('assets/ambience')
events=json.loads((p/'sounds.json').read_text())
langs={k:json.loads((p/'lang'/(k+'.json')).read_text()) for k in ('ja_jp','en_us')}
credits=pathlib.Path('INSECT-CREDITS.txt')
base=credits.read_text().split('Birds and frogs (dev.')[0].rstrip()+'\n\nBirds and frogs (dev.10)\nShortened, filtered, levelled, faded and encoded as mono Vorbis. Adaptations of CC BY-SA recordings retain the respective licence.\n'
seen=set()
for key,ja,en,name,author,lic,low,high,parts in [
 ('blackbird','クロウタドリがさえずる','Blackbird sings','2020-06-22_Amsel_4_Uhr_früh_Wien.ogg','Hubertl','4.0',1100,4800,[(2.8,5.6),(7.6,9.5),(15.2,17.4)]),
 ('dove','シラコバトが鳴く','Collared dove coos','Streptopelia_decaocto_-_Eurasian_Collared_Dove_-_XC82758.ogg','Jonathon Jongsma (XC82758)','3.0',240,1120,[(.52,2.28),(5.45,7.2),(8.95,10.82)]),
 ('treefrog','ヨーロッパアマガエルが鳴く','European tree frog calls','Laubfrosch_Balzruf.OGG','Rabe19',None,720,3100,[(.02,1.88),(2.17,3.87),(4.01,6.32)]),
 ('plover','ハジロコチドリが鳴く','Ringed plover calls','Corriol_gros_5.ogg','Vulcano','3.0',1400,4200,[(.12,2.47),(5.18,7.88),(9.64,11.36)]),
 ('willowtit','コガラが鳴く','Willow tit sings','Poecile_montanus.ogg','Vladimir Yu. Arkhipov (Arkhivov)','3.0',2300,4900,[(.22,2.72),(6.3,8.93),(11.84,14.11)]),
 ('woodpigeon','モリバトが鳴く','Wood pigeon coos','Columba_palumbus_birdsong.ogg','Oona Räisänen (Mysid)',None,240,970,[(1.25,4.06),(5.1,7.86),(7.92,10.26)]),
 ('cuckoo','カッコウが鳴く','Cuckoo calls','Cuculus_canorus.ogg','Vladimir Yu. Arkhipov (Arkhivov)','3.0',330,1450,[(.22,1.76),(3.68,5.04),(8.78,10.23)]),
 ('bluetit','アオガラが鳴く','Blue tit sings','Cyanistes_caeruleus_-_Eurasian_Blue_Tit_XC121562.ogg','Adrienne Eaton (XC121562)','3.0',2100,6450,[(.71,2.64),(5.44,7.31),(9.62,11.44)]),
 ('greattit','ヨーロッパシジュウカラが鳴く','Great tit sings','Parus_major_-_Great_Tit_XC129643.ogg','Gavin Vella (XC129643)','3.0',2300,5100,[(1.68,3.21),(9.62,11.53),(11.54,13.55)]),
 ('warbler','キタヤナギムシクイが鳴く','Willow warbler calls','OsloPhylloscopus.ogg','L. Shyamal','by/3.0',1600,4100,[(.12,1.32),(2.27,3.49),(4.94,6.05)]),
 ('toad','ヨーロッパスズガエルが鳴く','Fire-bellied toad calls','Bombina_bombina_call.ogg','Jakob Jilg','by/4.0',290,1120,[(.02,2.72),(3.18,5.49),(6.79,9.32)]),
 ('owl','モリフクロウが鳴く','Tawny owl hoots','Tawny_Owl_(Strix_aluco).ogg','Chris Taklis','4.0',300,1660,[(.03,1.86),(5.28,7.56)]),
 ('owl','モリフクロウが鳴く','Tawny owl hoots','Tawny_Owl_(Strix_aluco)_(W1CDR0001519_BD8).ogg','British Library, W1CDR0001519 BD8','4.0',370,1750,[(.92,2.68),(16.08,17.86)])]:
 a=signal.sosfilt(signal.butter(4,[low,high],fs=32000,btype='bandpass',output='sos'),read('wildlife/'+name))
 subtitle='ambience.subtitle.'+key
 langs['ja_jp'][subtitle]=ja
 langs['en_us'][subtitle]=en
 if key not in seen: events[key]={'subtitle':subtitle,'sounds':[]}
 seen.add(key)
 e=events[key]
 for i,(start,end) in enumerate(parts):
  b=a[round(start*32000):round(end*32000)].copy()
  b=.21*np.tanh(b*.034/b.std()/.21)
  ramp=np.sin(np.linspace(0,np.pi/2,5600))**2
  b[:len(ramp)]*=ramp;b[-len(ramp):]*=ramp[::-1]
  stem=key+str(len(e['sounds']))
  sp.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','32000','-ac','1','-i','-','-c:a','libvorbis','-q:a','6',str(p/'sounds'/(stem+'.ogg'))],input=b.astype('<f4').tobytes(),check=True)
  e['sounds'].append({'name':'ambience:'+stem,'attenuation_distance':16})
 if lic and lic.startswith('by/'):
  base+=key+' — '+author+' — CC BY '+lic[3:]+' https://creativecommons.org/licenses/'+lic+'/\nhttps://commons.wikimedia.org/wiki/File:'+name+'\n'
  continue
 base+=key+' — '+author+' — '+('CC BY-SA '+lic+' https://creativecommons.org/licenses/by-sa/'+lic+'/' if lic else 'Public domain (released by author)')+'\nhttps://commons.wikimedia.org/wiki/File:'+name+'\n'
credits.write_text(base)
for f,data in [(p/'sounds.json',events)]+[(p/'lang'/(k+'.json'),v) for k,v in langs.items()]:
 f.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
