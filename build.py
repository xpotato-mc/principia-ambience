"""Run with Python 3.10+, Java 21. See README for inputs."""
import json,os,subprocess,sys,zipfile,re,shutil
from pathlib import Path
version='0.1.0-dev.1'
# 1.21.1 Mojang -> Fabric intermediary, limited to symbols referenced by this module.
names=dict(zip('BlockPos RandomSource Level TorchBlock WallTorchBlock CampfireBlock BlockState ParticleTypes ResourceLocation SoundEvent SoundSource Blocks'.split(),['class_'+x for x in '2338 5819 1937 2527 2555 3922 2680 2398 2960 3414 3419 2246'.split()]))
for prefix,keys,ids in [('field','WALL_TORCH SOUL_WALL_TORCH CAMPFIRE SOUL_CAMPFIRE TORCH SOUL_TORCH LIT FACING SMOKE SOUL_FIRE_FLAME FLAME SMALL_FLAME BLOCKS','10099 22093 17350 23860 10336 22092 17352 11731 11251 22246 11240 27783 15245'),('method','animateTick getBlock getValue getX getY getZ getStepX getStepZ getGameTime addParticle playLocalSound createVariableRangeEvent fromNamespaceAndPath','9496 26204 11654 10263 10264 10260 10148 10165 8510 8406 8486 47908 60655')]:
    names.update(dict(zip(keys.split(),[prefix+'_'+x for x in ids.split()],strict=True)))
def convert(s):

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
    for p in Path('src').glob('*.java'):
        s=p.read_text()
        (src/p.name).write_text(convert(s) if loader=='fabric' else s)
    cp=os.environ[loader.upper()+'_JAR']+os.pathsep+os.environ['LIBS']
    subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-proc:none','-source','21','-target','21','-sourcepath',str(src),'-classpath',cp,'-d',str(dest),*map(str,src.glob('*.java'))],check=True)
    (dest/'ambience.mixins.json').write_text(json.dumps({'required':True,'minVersion':'0.8','package':'net.xpotato.ambience.mixin','compatibilityLevel':'JAVA_21','client':['FireMixin'],'injectors':{'defaultRequire':1}}))
    if loader=='fabric':
        (dest/'fabric.mod.json').write_text(json.dumps(dict(schemaVersion=1,id='principia_ambience',version=version,name='Principia: Ambience',environment='client',mixins=['ambience.mixins.json'],depends=dict({'fabric-resource-loader-v0':'*'},minecraft='1.21.1',fabricloader='>=0.16.0',java='>=21'))))
    else:
        (dest/'META-INF').mkdir()
        (dest/'META-INF/neoforge.mods.toml').write_text(f'''modLoader="lowcodefml"
loaderVersion="[4,)"
license="All Rights Reserved"
[[mods]]
modId="principia_ambience"
version="{version}"
displayName="Principia: Ambience"
description="Client fire effects for vanilla torches and campfires"
[[mixins]]
config="ambience.mixins.json"
[[dependencies.principia_ambience]]
modId="minecraft"
type="required"
versionRange="[1.21.1]"
side="CLIENT"
''')
    (dest/'pack.mcmeta').write_text(json.dumps(dict(pack=dict(pack_format=34,description='Principia: Ambience'))))
    with zipfile.ZipFile(f'principia-ambience-{loader}-1.21.1-{version}.jar','w',8) as z:
        for p in sorted(dest.rglob('*')):
            if p.is_file():z.write(p,p.relative_to(dest))
