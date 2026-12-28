from scan import *
import json,pathlib
p=pathlib.Path('assets/ambience')
events=json.loads((p/'sounds.json').read_text());events.pop('insects',None)
langs={k:json.loads((p/'lang'/(k+'.json')).read_text()) for k in ('ja_jp','en_us')}
for l in langs.values():l.pop('ambience.subtitle.insects',None)
def save(id,a,ja,en,rms=.042,fade=.7):
 m=int(32000*fade);t=np.linspace(0,np.pi/2,m)
 a[:m]=a[:m]*np.sin(t)+a[-m:]*np.cos(t);a=a[:-m]
 a=.55*np.tanh(a*rms/a.std()/.55)
 subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar','32000','-ac','1','-i','-','-c:a','libvorbis','-q:a','7',str(p/'sounds'/(id+'0.ogg'))],input=a.astype('<f4').tobytes(),check=True)
 key='ambience.subtitle.'+id
 events[id]={'subtitle':key,'sounds':[{'name':'ambience:'+id+'0','attenuation_distance':12}]}
 langs['ja_jp'][key]=ja;langs['en_us'][key]=en
 print(id,len(a)/32000,levels(a,.1).min(),flush=True)
spec=[
 ('abura','Aburazemi_07z7315.ogg','アブラゼミ','Graptopsaltria nigrofuscata',.5,22,800,9400,'Cory (ISAKA Yoji)','by/2.1/jp'),
 ('higurashi','Higurashi_06c5856.ogg','ヒグラシ','Tanna japonensis',23,48,1800,7400,'Cory (ISAKA Yoji)','by/2.1/jp'),
 ('bell','Suzumushi_06z3286.ogg','スズムシ','Meloimorpha japonica',.2,15.7,1100,9400,'Cory (ISAKA Yoji)','by/2.1/jp'),
 ('bush','Tettigonia_cantans.ogg','キリギリスの仲間','Tettigonia cantans',.2,29.7,800,11000,'Vladimir Yu. Arkhipov (Arkhivov)','by/3.0'),
 ('ash','Cicada_orni.ogg','セミの仲間','Cicada orni',4,37,950,9000,'DavidDelon','PD'),
 ('field','Field_cricket_Gryllus_pennsylvanicus.ogg','コオロギの仲間','Gryllus pennsylvanicus',.25,10.15,1200,8800,'Thatcher','by-sa/3.0')]
credits=['Insect recordings • Principia: Ambience dev.4','', 'Original recordings from Wikimedia Commons. Edits: mono excerpts, filtering, gain, seam crossfade, Ogg Vorbis encoding. Each adapted recording retains its listed license. No endorsement implied. Other mod files are separate.','']
for id,f,ja,latin,start,end,lo,hi,author,license in spec:
 a=read('wildlife/'+f)[int(start*32000):int(end*32000)]
 a=signal.sosfilt(signal.butter(3,[lo,hi],fs=32000,btype='band',output='sos'),a)
 save(id,a,ja+'が鳴く',latin+' calls',fade=.25 if id=='field' else .7)
 credits.extend([id+'0.ogg | '+ja+' | '+latin,f.replace('_',' ')+' — '+author,'https://commons.wikimedia.org/wiki/File:'+f,'Public domain (author dedication)' if license=='PD' else 'CC '+license.upper().replace('/',' ')+' https://creativecommons.org/licenses/'+license+'/', ''])
pathlib.Path('INSECT-CREDITS.txt').write_text('\n'.join(credits))
rng=np.random.default_rng(427)
def bed(n,lo,hi):
 a=signal.sosfilt(signal.butter(2,[lo,hi],fs=32000,btype='band',output='sos'),rng.normal(size=n))
 return a/a.std()
n=32000*44
save('still',bed(n,190,580)*.48+bed(n,660,2300)*.31+bed(n,2400,5700)*.075,'野外の環境音','Outdoor ambience',.041,2)
n=32000*38;t=np.arange(n)/32000
a=bed(n,450,1600)*.55+bed(n,1900,5300)*.35
a*=.86+.11*np.sin(t*1.41)+.09*np.cos(t*.71)+.045*np.sin(t*4.76)
save('leaves',a,'木の葉がそよぐ','Leaves rustle',.052,2)
(p/'sounds'/'insects0.ogg').unlink(missing_ok=True)
(p/'sounds.json').write_text(json.dumps(events,indent=2)+'\n')
for k,l in langs.items():(p/'lang'/(k+'.json')).write_text(json.dumps(l,ensure_ascii=False,indent=2)+'\n')
