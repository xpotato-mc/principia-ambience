"""Run with Python 3.10+, Java 21. See README for inputs."""
import json,os,subprocess,sys,zipfile,re,shutil
from pathlib import Path
from distribution import LICENSE, NOTICES, VERSION as version, verify_credits
verify_credits()
# 1.21.1 Mojang -> Fabric intermediary, limited to symbols referenced by this module.
names=dict(zip('BlockPos RandomSource Level TorchBlock WallTorchBlock CampfireBlock BlockState ParticleTypes ResourceLocation SoundEvent SoundSource Blocks'.split(),['class_'+x for x in '2338 5819 1937 2527 2555 3922 2680 2398 2960 3414 3419 2246'.split()]))
for prefix,keys,ids in [('field','WALL_TORCH SOUL_WALL_TORCH CAMPFIRE SOUL_CAMPFIRE TORCH SOUL_TORCH LIT FACING SMOKE SOUL_FIRE_FLAME FLAME SMALL_FLAME BLOCKS','10099 22093 17350 23860 10336 22092 17352 11731 11251 22246 11240 27783 15245'),('method','animateTick getBlock getValue getX getY getZ getStepX getStepZ getGameTime addParticle playLocalSound createVariableRangeEvent fromNamespaceAndPath','9496 26204 11654 10263 10264 10260 10148 10165 8510 8406 8486 47908 60655')]:
    names.update(dict(zip(keys.split(),[prefix+'_'+x for x in ids.split()],strict=True)))
for prefix,keys,ids in [
    ('class','ClientLevel Minecraft SoundInstance AbstractTickableSoundInstance SoundEvents LeavesBlock','638 310 1113 1101 3417 2397'),
    ('field','volume pitch x y z looping relative WEATHER AMBIENT WATER WATER_AMBIENT WEATHER_RAIN','5442 5441 5439 5450 5449 5446 18936 15252 15256 10382 15237 14946'),
    ('method','getInstance getSoundManager play isActive stop isStopped tick getDayTime isRainingAt canSeeSky dimensionType getFluidState isSource getBiome getBaseTemperature hasChunkAt createUnseededRandom getBlockState','1551 1483 4873 4877 24876 4793 16896 8532 8520 8311 8597 26227 15771 23753 8712 33598 43221 8320')]:
    names.update(dict(zip(keys.split(),[prefix+'_'+x for x in ids.split()],strict=True)))
names.update(WHITE_ASH='field_23956',particleEngine='field_1713',createParticle='method_3056',setParticleSpeed='method_34753',setColor='method_3084',makeParticles='method_17455',addAlwaysVisibleParticle='method_17452')
names.update(unwrapKey='method_40230', location='method_29177', hasSkyLight='comp_642')
names.update(Block='class_2248',SNOW='field_10477',SNOW_BLOCK='field_10491',POWDER_SNOW='field_27879',coldEnoughToSnow='method_33599')
names.update(TagKey='class_6862',Registries='class_7924',EntityType='class_1299',LivingEntity='class_1309',AABB='class_238',ENTITY_TYPE='field_41266',getEntitiesOfClass='method_8390',getType='method_5864',isAlive='method_5805',distanceToSqr='method_5649')
names.update(GLOW='field_28479',setLifetime='method_3077',scale='method_3087',isAir='method_26215',FOX='field_17943',WOLF='field_6055')
def convert(s):
    s=s.replace('TagKey.create(', 'TagKey.method_40092(').replace('.getType().is(tag)', '.getType().method_20210(tag)')
    s=s.replace('.value().coldEnoughToSnow(','.comp_349().coldEnoughToSnow(')
    s=s.replace('Minecraft.getInstance().level','Minecraft.getInstance().field_1687')
    s=s.replace('Lnet/minecraft/world/level/Level;', 'Lnet/minecraft/class_1937;').replace('Lnet/minecraft/core/particles/ParticleOptions;', 'Lnet/minecraft/class_2394;')
    if 'class SceneMixin' in s:
        s=s.replace('animateTick','method_2941').replace('net/minecraft/sounds/SoundEvent;', 'net/minecraft/class_3414;').replace('net/minecraft/sounds/SoundSource;', 'net/minecraft/class_3419;')


    s=re.sub(r'import net.minecraft.*?;','',s).replace('package net.xpotato.ambience;','package net.xpotato.ambience;\nimport net.minecraft.*;')
    s=s.replace('package net.xpotato.ambience.mixin;', 'package net.xpotato.ambience.mixin;\nimport net.minecraft.*;')
    return re.sub(r'\b\w+\b',lambda m:names.get(m[0],m[0]),s)
for loader in sys.argv[1:] or ['fabric','neoforge']:
    assert loader in ('fabric','neoforge')
    out=Path('build')/loader
    if out.exists():shutil.rmtree(out)
    src=out/'src';dest=out/'jar'
    src.mkdir(parents=True);dest.mkdir()
    shutil.copytree('assets',dest/'assets')
    soundfile=dest/'assets/ambience/sounds.json'
    events=json.loads(soundfile.read_text())
    for key in 'blackbird dove treefrog plover willowtit woodpigeon cuckoo bluetit greattit warbler toad owl wolf fox deer uguisu lessercuckoo turtledove crossbill nuthatch drum toucan coqui howler gull tern scops nightjar minmin tsukutsuku kuma matsu kane emma mejiro umineko toratsugumi yotaka sankocho oruri kibitaki isohiyo mozu'.split():
        variants=events[key]['sounds']
        assert len(variants)==(4 if key=='owl' else 3)
        for i,sound in enumerate(variants):
            events[f'{key}_{i}']=dict(subtitle=events[key]['subtitle'],sounds=[sound])
    soundfile.write_text(json.dumps(events,indent=2))
    for notice in NOTICES: shutil.copy(notice,dest)
    (dest/'ambience-profiles').mkdir()
    for table in ['minecraft.csv','strata.csv']:
        shutil.copy(table,dest/'ambience-profiles')
    for p in Path('src').glob('*.java'):
        s=p.read_text()
        (src/p.name).write_text(convert(s) if loader=='fabric' else s)
    if loader=='neoforge': shutil.copy('neo/WeatherLink.java',src)
    cp=os.environ[loader.upper()+'_JAR']+os.pathsep+os.environ['LIBS']
    subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-proc:none','-source','21','-target','21','-sourcepath',str(src),'-classpath',cp,'-d',str(dest),*map(str,src.glob('*.java'))],check=True)
    (dest/'ambience.mixins.json').write_text(json.dumps({'required':True,'minVersion':'0.8','package':'net.xpotato.ambience.mixin','compatibilityLevel':'JAVA_21','client':['FireMixin','SceneMixin','SmokeMixin','IrisMixin'],'injectors':{'defaultRequire':1}}))
    if loader=='fabric':
        (dest/'fabric.mod.json').write_text(json.dumps(dict(schemaVersion=1,id='principia_ambience',version=version,name='Principia: Ambience',license=LICENSE,environment='client',mixins=['ambience.mixins.json'],depends=dict({'fabric-resource-loader-v0':'*'},minecraft='1.21.1',fabricloader='>=0.16.0',java='>=21'))))
    else:
        (dest/'META-INF').mkdir()
        (dest/'META-INF/neoforge.mods.toml').write_text(f'''modLoader="javafml"
loaderVersion="[4,)"
license="{LICENSE}"
[[mods]]
modId="principia_ambience"
version="{version}"
displayName="Principia: Ambience"
description="Quiet client sounds for fire, weather and nature"
[[mixins]]
config="ambience.mixins.json"
[[dependencies.principia_ambience]]
modId="minecraft"
type="required"
versionRange="[1.21.1]"
side="BOTH"
''')
    (dest/'pack.mcmeta').write_text(json.dumps(dict(pack=dict(pack_format=34,description='Principia: Ambience'))))
    with zipfile.ZipFile(f'principia-ambience-{loader}-1.21.1-{version}.jar','w',8) as z:
        for p in sorted(dest.rglob('*')):
            if p.is_file():z.write(p,p.relative_to(dest))
