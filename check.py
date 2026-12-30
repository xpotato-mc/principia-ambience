"""Validate both Gradle-independent development artifacts and their audio."""
import json,pathlib,subprocess,zipfile
from distribution import LICENSE, NOTICES, VERSION, verify_credits
verify_credits()
for loader in ('fabric','neoforge'):
    jar=pathlib.Path('principia-ambience-'+loader+'-1.21.1-'+VERSION+'.jar')
    with zipfile.ZipFile(jar) as z:
        assert z.testzip() is None
        for name,size in [('haze',32),('cinder',16)]:
            path='assets/ambience/textures/block/'+name+'.png'
            assert int.from_bytes(z.read(path)[20:24],'big')==size*56
            assert json.loads(z.read(path+'.mcmeta'))['animation']['frametime']==1
        for snippet in ("heat","apply","light"):
            path="heat/"+snippet+".glsl"
            assert z.read(path)==pathlib.Path(path).read_bytes()
        for cls in ("VesperPack","SmokeRules","Plume","FlameMesh$Signal"):
            assert "net/xpotato/ambience/"+cls+".class" in z.namelist()
        hearth="assets/ambience/textures/block/hearth.png"
        assert int.from_bytes(z.read(hearth)[20:24],"big")==32*56
        assert json.loads(z.read(hearth+".mcmeta"))["animation"]["frametime"]==1
        for prefix in ('','soul_'):
            for model in ('torch','wall_torch'):
                obj=json.loads(z.read('fire-overlay/assets/minecraft/models/block/'+prefix+model+'.json'))
                assert len(obj['elements'])==2
                shaft,tip=obj['elements']
                assert tip['to'][0]-tip['from'][0] <= shaft['to'][0]-shaft['from'][0]
                assert tip['to'][1]-tip['from'][1] == 1 and shaft['to'][1]==tip['from'][1]
                for key in ('wood','coal'):
                    domain,path=obj['textures'][key].split(':')
                    assert z.read(f'assets/{domain}/textures/{path}.png').startswith(b'\x89PNG')
            for sprite,size in [('wick',64),('charcoal',16)]:
                name='assets/ambience/textures/block/'+prefix+sprite+'.png'
                png=z.read(name)
                assert int.from_bytes(png[16:20],'big')==size
                assert int.from_bytes(png[20:24],'big')==size*56
                assert json.loads(z.read(name+'.mcmeta'))['animation']['frametime']==1
        for notice in NOTICES:
            assert z.namelist().count(notice)==1
            assert z.read(notice)==pathlib.Path(notice).read_bytes()
        if loader=='fabric':
            mod=json.loads(z.read('fabric.mod.json'))
            assert 'modmenu' not in mod['depends']
            assert mod['entrypoints']['modmenu']==['net.xpotato.ambience.AmbienceMenu']
            assert 'net/xpotato/ambience/AmbienceMenu.class' in z.namelist()
            assert not any(n.startswith('com/terraformersmc/') for n in z.namelist())
            assert mod['license']==LICENSE and mod['version']==VERSION
        else:
            assert 'net/xpotato/ambience/AmbienceMenu.class' not in z.namelist()
            lines=z.read('META-INF/neoforge.mods.toml').decode().splitlines()
            assert f'license="{LICENSE}"' in lines and f'version="{VERSION}"' in lines
        assert all('principia-core' not in path and 'qa/' not in path for path in z.namelist())
        meta=json.loads(z.read('ambience.mixins.json'))
        assert 'OptionsMixin' in meta['client']
        for mixin in meta['client']:
            assert meta['package'].replace('.','/')+'/'+mixin+'.class' in z.namelist()
        base='assets/ambience/'
        events=json.loads(z.read(base+'sounds.json'))
        for key in 'blackbird dove treefrog plover willowtit woodpigeon cuckoo bluetit greattit warbler toad owl wolf fox deer uguisu lessercuckoo turtledove crossbill nuthatch drum toucan coqui howler gull tern scops nightjar minmin tsukutsuku kuma matsu kane emma mejiro umineko toratsugumi yotaka sankocho oruri kibitaki isohiyo mozu'.split():
            for i,sound in enumerate(events[key]['sounds']):
                assert events.pop(f'{key}_{i}')==dict(subtitle=events[key]['subtitle'],sounds=[sound])
        assert set(events)==set('embers leaves stream rain patter pondrain still abura higurashi bell bush ash field wick snap wind abura_far higurashi_far bell_far field_far ash_far bush_far blackbird dove treefrog plover willowtit woodpigeon cuckoo bluetit greattit warbler toad owl wolf fox deer uguisu lessercuckoo turtledove crossbill nuthatch drum toucan coqui howler gull tern scops nightjar minmin tsukutsuku kuma matsu kane emma mejiro umineko toratsugumi yotaka sankocho oruri kibitaki isohiyo mozu canopy0 canopy1 canopy2 canopy3 canopy4 canopy5 canopy6 canopy7 brook0 brook1 brook2 brook3 brook4 brook5 brook6 brook7 creak0 creak1 rustle0 rustle1 drop0 splash0'.split())
        for loc in ('ja_jp','en_us'):
            assert set(json.loads(z.read(base+'lang/'+loc+'.json')))=={v['subtitle'] for v in events.values()}
        from tools.wind_bed import check as check_wind, stereo_wind
        check_wind(z.read(base+'sounds/wind0.ogg'))
        for clip in ('rain0','patter0','pondrain0','wind0'):
            data=z.read(base+'sounds/'+clip+'.ogg')
            # Channels and sample rate in the first Vorbis identification packet.
            start=27+data[26]
            assert data[:4]==b'OggS' and data[start:start+7]==b'\x01vorbis'
            assert data[start+11]==2,clip
            assert int.from_bytes(data[start+12:start+16],'little')==(32000 if clip=='wind0' else 44100),clip
        count=0
        for event in events.values():
            for sound in event['sounds']:
                data=z.read(base+'sounds/'+sound['name'].split(':')[1]+'.ogg')
                subprocess.run(['ffmpeg','-v','error','-xerror','-i','-','-f','null','-'],input=data,check=True)
                count+=1
        assert count==178
        print(jar.name,'OK')
        for ns,n in [('minecraft',64),('strata',10)]:
            name=ns+'.csv'
            table=z.read('ambience-profiles/'+name)
            assert table==pathlib.Path(name).read_bytes()
            rows=[r.split(',') for r in table.decode().splitlines()[1:]]
            assert len(rows)==len({r[0] for r in rows})==n
            assert all(len(r)==5 and r[0].startswith(ns+':') and set(r[1:])<=set(events)|{'-'} for r in rows)
        for p in pathlib.Path('assets').rglob('*.ogg'):
            expected=stereo_wind() if str(p)==base+"sounds/wind0.ogg" else p.read_bytes()
            assert z.read(str(p))==expected,p

# Verify floor fallback and wall / ceiling routing in both release archives.
for loader in ('fabric','neoforge'):
    with zipfile.ZipFile(f'principia-ambience-{loader}-1.21.1-{VERSION}.jar') as z:
        assert not any(n.startswith('assets/minecraft/') for n in z.namelist())
        assert z.read('fire-original/embers0.ogg')==pathlib.Path('fire-original/embers0.ogg').read_bytes()
        for name in ('fire','soul_fire'):
            parts=json.loads(z.read('fire-overlay/assets/minecraft/blockstates/'+name+'.json'))['multipart']
            assert len(parts)==(6 if name=='fire' else 1)
            assert parts[0]['apply']['model']=='ambience:block/'+name+'_base'
            assert len(json.loads(z.read('assets/ambience/models/block/'+name+'_base.json'))['elements'])==3
        assert 'OpenFireMixin' in json.loads(z.read('ambience.mixins.json'))['client']
        assert 'RainImpactMixin' in json.loads(z.read('ambience.mixins.json'))['client']
        for stem in ['embers0','snap0','snap1','snap2']:
            key='assets/ambience/sounds/'+stem+'.ogg'
            assert z.read(key)==pathlib.Path(key).read_bytes()
