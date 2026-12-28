"""Run after prepare_fauna.py. Commons originals or their official MP3 transcodes."""
from scan import read
import pathlib,json,subprocess as sp,numpy as np
from scipy import signal
p=pathlib.Path('assets/ambience')
events=json.loads((p/'sounds.json').read_text())
langs={k:json.loads((p/'lang'/(k+'.json')).read_text()) for k in ('ja_jp','en_us')}
credits=pathlib.Path('INSECT-CREDITS.txt')
base=credits.read_text().split('Additional recordings dev.11')[0].rstrip()+'\n\nAdditional recordings dev.11\nMono excerpts, band filtering, level changes, fades and Vorbis encoding. CC adaptations retain the indicated licenses.\n'
rows=[
('wolf','オオカミが遠吠えする','Wolf howls','Wolf_howls.ogg','U.S. Fish and Wildlife Service','PD',210,1700,[(1,5.8),(7.1,11.9),(14.3,19.3)]),
('fox','キツネが遠くで鳴く','Fox barks in the distance','Bellender_Fuchs.ogg','Jugrü','by-sa/3.0',370,2600,[(.12,1.83),(3.56,5.21),(7.7,9.54)]),
('deer','アカシカが鳴く','Red deer calls','Red_Deer_(Cervus_elaphus)_(W1CDR0001424_BD3).ogg.mp3','Lawrence Shove © The British Library Board','by-sa/4.0',105,1650,[(.01,1.64),(14.08,16.1),(32.58,35.94)]),
('uguisu','ウグイスがさえずる','Japanese bush warbler sings','SND_4458a.ogg.mp3','Fg2','PD',1040,4800,[(5.88,8.24),(16.41,18.91),(29.28,31.92)]),
('lessercuckoo','ホトトギスが鳴く','Lesser cuckoo calls','Hototogisu_07b8051.ogg','ISAKA Yoji (Cory)','by/2.1/jp',550,4400,[(.2,2.06),(2.31,4.37),(4.43,6.5)]),
('turtledove','キジバトが鳴く','Oriental turtle dove coos','Streptopelia_orientalis.ogg','boppochan','by-sa/3.0',240,1440,[(.28,2.55),(4.34,6.3),(7.99,10.83)]),
('crossbill','イスカが鳴く','Crossbill calls','Fichtenkreuzschnabel_(Loxia_curvirostra).ogg','_artbird_','by-sa/3.0',1400,5000,[(4.35,7.37),(17.35,19.7),(25.8,28.11)]),
('nuthatch','ゴジュウカラが鳴く','Nuthatch calls','Sitta_europaea.ogg.mp3','Vladimir Yu. Arkhipov (Arkhivov)','by-sa/3.0',950,4800,[(0,2.07),(2.08,3.45),(3.46,6.06)]),
('drum','アカゲラが木を叩く','Woodpecker drums','Dendrocopos_major.ogg','Vladimir Yu. Arkhipov (Arkhivov)','by-sa/3.0',240,3700,[(.04,1.33),(2.96,4.4),(7.89,9.43)]),
('toucan','オオハシの仲間が鳴く','Toucan calls','Chesnut-mandibled_toucan.ogg','soundbytez','by/3.0',380,3000,[(.12,1.7),(4.85,6.52),(12.03,13.56)]),
('coqui','コキーの仲間が鳴く','Coquí frogs call','Coquíes1.ogg','ValWey','by-sa/3.0',740,3700,[(1.8,4.76),(8.21,11.02),(15.9,18.7)]),
('howler','ホエザルが遠くで鳴く','Howler monkey calls','Howler_monkey.ogg',"David O'Hara",'by/3.0',140,1680,[(4.15,8.82),(16.11,18.68),(18.75,21.55)]),
('gull','セグロカモメの仲間が鳴く','Herring gull calls','Gull_1.ogg','avphillips (PDSounds 241)','PD',380,2650,[(.01,1.84),(6.05,7.75),(10.5,11.96)]),
('tern','アジサシが鳴く','Common tern calls','Sterna-hirundo-002.ogg','Mdf (presumed, Wikimedia Commons)','by-sa/3.0',740,4250,[(2.64,5.25),(8.04,10.35),(32.22,34.52)]),
('scops','コノハズクが鳴く','Oriental scops owl calls','Otus_sunia.ogg','Raghu','PD',380,2500,[(.45,2.23),(3.63,5.44),(6.59,8.47)]),
('nightjar','ヨーロッパヨタカが鳴く','European nightjar calls','European_Nightjar_(Caprimulgus_europaeus)_(W1CDR0001526_BD23).ogg.mp3','Aubrey John Williams © The British Library Board','by-sa/4.0',420,3800,[(.28,2.95),(6.35,10.22),(17.84,21.14)]),
('minmin','ミンミンゼミが鳴く','Minmin cicada calls','Hyalessa_maculaticollis_v01.ogg','Σ64','by/3.0',1120,7400,[(1.8,6.81),(18.7,23.97),(28.9,34.21)]),
('tsukutsuku','ツクツクボウシが鳴く','Meimuna cicada calls','Noise_of_Meimuna_opalifera.ogg','Koba-chan','by-sa/3.0',1180,7200,[(.27,2.79),(2.8,5.24),(5.25,8.09)]),
('kuma','クマゼミが鳴く','Kuma cicada calls','kumazemi.mp3','Yoshihiro Tokue','by/4.0',1050,7100,[(1.92,5.23),(8.02,12.67),(19.8,24.75)],127183141),
('matsu','マツムシが鳴く','Pine cricket calls','matsumushi.mp3','岸本年郎','by/4.0',1340,8300,[(.16,3.95),(4.7,8.71),(9.72,13.89)],189562879),
('kane','カネタタキが鳴く','Bell-ring cricket calls','kanetataki.mp3','岸本年郎','by/4.0',1210,7300,[(.05,2.88),(3.07,5.89),(6.03,9.07)],183143089),
('emma','エンマコオロギが鳴く','Emma cricket calls','enma-kourogi.mp3','岸本年郎','by/4.0',960,5500,[(.04,2.38),(2.42,5.28),(5.3,8.67)],189568266)]
for key,ja,en,name,author,lic,low,high,parts,*obs in rows:
 a=signal.sosfilt(signal.butter(4,[low,high],fs=32000,btype='bandpass',output='sos'),read('wildlife/'+name))
 sub='ambience.subtitle.'+key
 langs['ja_jp'][sub]=ja
 langs['en_us'][sub]=en
 e=events[key]={'subtitle':sub,'sounds':[]}
 for i,(start,end) in enumerate(parts):
  assert end<=len(a)/32000+.02,(name,len(a)/32000)
  b=a[round(start*32000):round(end*32000)].copy()
  b=.18*np.tanh(b*.031/b.std()/.18)
  ramp=np.sin(np.linspace(0,np.pi/2,5100))**2
  b[:len(ramp)]*=ramp;b[-len(ramp):]*=ramp[::-1]
  stem=key+str(i)
  sp.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','32000','-ac','1','-i','-','-c:a','libvorbis','-q:a','6',str(p/'sounds'/(stem+'.ogg'))],input=b.astype('<f4').tobytes(),check=True)
  e['sounds'].append({'name':'ambience:'+stem,'attenuation_distance':16})
 url='https://commons.wikimedia.org/wiki/File:'+name.removesuffix('.mp3')
 if obs:url=f'https://www.inaturalist.org/observations/{obs[0]} via 虫さがしマップ (excerpt, level and MP3 conversion) https://insect.lb-product.com/index.php/sounds/'+name[:-4]
 base+=f'{key} — {author} — '+('Public domain' if lic=='PD' else 'CC '+lic.upper()+' https://creativecommons.org/licenses/'+lic+'/')+'\n'+url+'\n'
credits.write_text(base)
for f,data in [(p/'sounds.json',events)]+[(p/'lang'/(k+'.json'),v) for k,v in langs.items()]:
 f.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
