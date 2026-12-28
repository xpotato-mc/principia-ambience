"""Validate both Gradle-independent development artifacts and their audio."""
import json,pathlib,subprocess,zipfile
for loader in ('fabric','neoforge'):
    jar=pathlib.Path('principia-ambience-'+loader+'-1.21.1-0.1.0-dev.3.jar')
    with zipfile.ZipFile(jar) as z:
        assert z.testzip() is None
        assert all('principia-core' not in path and 'qa/' not in path for path in z.namelist())
        meta=json.loads(z.read('ambience.mixins.json'))
        for mixin in meta['client']:
            assert meta['package'].replace('.','/')+'/'+mixin+'.class' in z.namelist()
        base='assets/ambience/'
        events=json.loads(z.read(base+'sounds.json'))
        assert set(events)==set('embers leaves stream rain insects wick snap'.split())
        for loc in ('ja_jp','en_us'):
            assert set(json.loads(z.read(base+'lang/'+loc+'.json')))=={v['subtitle'] for v in events.values()}
        count=0
        for event in events.values():
            for sound in event['sounds']:
                data=z.read(base+'sounds/'+sound['name'].split(':')[1]+'.ogg')
                subprocess.run(['ffmpeg','-v','error','-xerror','-i','-','-f','null','-'],input=data,check=True)
                count+=1
        assert count==11
        print(jar.name,'OK')
