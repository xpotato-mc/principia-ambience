"""Additional spatial voices and an independent wind-only layer."""
from scan import *
import json,pathlib
p=pathlib.Path('assets/ambience')
events=json.loads((p/'sounds.json').read_text())
langs={k:json.loads((p/'lang'/(k+'.json')).read_text()) for k in ('ja_jp','en_us')}
credits=pathlib.Path('INSECT-CREDITS.txt')
base=credits.read_text().split('Additional voices')[0].replace('dev.4','dev.5').rstrip()+'\n\nAdditional voices\n'
def put(key,a,m,level=.043):
 w=np.linspace(0,np.pi/2,m)
 a[:m]=a[:m]*np.sin(w)+a[-m:]*np.cos(w);a=a[:-m]
 a=.42*np.tanh(a*level/a.std()/.42)
 subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar','32000','-ac','1','-i','-','-c:a','libvorbis','-q:a','6',str(p/'sounds'/(key+'0.ogg'))],input=a.astype('<f4').tobytes(),check=True)
 events[key]={'subtitle':'ambience.subtitle.'+key.split('_')[0],'sounds':[{'name':'ambience:'+key+'0','attenuation_distance':16}]}
for id,f,start,end,lo,hi,author,lic in [
 ('bell','Suzumushi_06z3310.ogg',.16,8.9,1200,9100,'Cory (ISAKA Yoji)','by/2.1/jp'),
 ('abura','Aburazemi_07z7315.ogg',48,78,1150,9300,'Cory (ISAKA Yoji)','by/2.1/jp'),
 ('field','Field_cricket_Gryllus_pennsylvanicus.ogg',5.23,10.12,1400,8200,'Thatcher','by-sa/3.0'),
 ('higurashi','Higurashi_20180728_1902.ogg',.4,21.9,1650,7900,'あおもりくま (aomorikuma)','by-sa/3.0'),
 ('bush','Tettigonia_cantans_-_sound.ogg',3,25,1300,11000,'Baudewijn Odé, Veldgids Sprinkhanen en Krekels (2014)','by-sa/4.0'),
 ('ash','Cicada_orni_(Singing).ogg',11.7,17.3,1750,8800,'Travus','by-sa/2.5')]:
 a=read('wildlife/'+f)
 def excerpt(k,begin,stop):
  b=signal.sosfilt(signal.butter(3,[lo,hi],fs=32000,btype='band',output='sos'),a[int(32000*begin):int(32000*stop)])
  put(k,b,6400 if stop-begin<6 else 16640,.035 if k.endswith('_far') else .042)
 if id=='field':excerpt(id,.15,5.1)
 excerpt(id+'_far',start,end)
 events[id]['sounds'][0]['attenuation_distance']=16
 base+=f'\n{id}_far0.ogg | {f.replace("_"," ")} — {author}\nhttps://commons.wikimedia.org/wiki/File:{f}\nCC {lic.upper().replace("/"," ")} https://creativecommons.org/licenses/{lic}/\n'
credits.write_text(base)
r=np.random.default_rng(526)
n=32000*37
def wind(lo,hi):
 a=signal.sosfilt(signal.butter(2,[lo,hi],fs=32000,btype='band',output='sos'),r.normal(size=n))
 return a/a.std()
w=wind(110,430)+.51*wind(380,1120)+.17*wind(1200,4100)
put('wind',w,64000,.058)
langs['ja_jp']['ambience.subtitle.wind']='風が吹く'
langs['en_us']['ambience.subtitle.wind']='Wind blows'
(p/'sounds.json').write_text(json.dumps(events,indent=2)+'\n')
for k,l in langs.items():(p/'lang'/(k+'.json')).write_text(json.dumps(l,ensure_ascii=False,indent=2)+'\n')
