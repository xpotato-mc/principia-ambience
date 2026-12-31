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
names.update(BaseFireBlock='class_4770', WHITE_ASH='field_23956',particleEngine='field_1713',createParticle='method_3056',setParticleSpeed='method_34753',setColor='method_3084',makeParticles='method_17455',addAlwaysVisibleParticle='method_17452')
names.update(unwrapKey='method_40230', location='method_29177', hasSkyLight='comp_642')
names.update(Block='class_2248',SNOW='field_10477',SNOW_BLOCK='field_10491',POWDER_SNOW='field_27879',coldEnoughToSnow='method_33599')
names.update(TagKey='class_6862',Registries='class_7924',EntityType='class_1299',LivingEntity='class_1309',AABB='class_238',ENTITY_TYPE='field_41266',getEntitiesOfClass='method_8390',getType='method_5864',isAlive='method_5805',distanceToSqr='method_5649')
names.update(GLOW='field_28479',setLifetime='method_3077',scale='method_3087',isAir='method_26215',FOX='field_17943',WOLF='field_6055')
flame_names = dict(getChunkSource='method_2935',getChunkNow='method_21730',getSections='method_12006',getSectionIndexFromSectionY='method_31603',maybeHas='method_19523',SMOKER='field_16334',BLAST_FURNACE='field_16333',dimension="method_27983",COAL_BLOCK="field_10381",SIGNAL_FIRE='field_17353',isAlive='method_3086',Particle='class_703',ParticleRenderType='class_3999',Camera='class_4184',VertexConsumer='class_4588',
    AbstractFurnaceBlock='class_2363',TextureAtlas='class_1059',MutableBlockPos='class_2339',
    TERRAIN_SHEET='field_17827', LOCATION_BLOCKS='field_5275', FIRE='field_10036', SOUL_FIRE='field_22089', FURNACE='field_10181',
    getPosition='method_19326',getTextureAtlas='method_1549',getRenderType='method_18122',render='method_3074',
    getU0='method_4594',getU1='method_4577',getV0='method_4593',getV1='method_4575',
    addVertex='method_22912',setUv='method_22913',setLight='method_60803')
names.update(SmokerBlock='class_3716',BlastFurnaceBlock='class_3710',FurnaceBlock='class_3865',AbstractSoundInstance='class_1102',getVolume='method_4781',getLocation='method_4775',getSource='method_4774',
             getNamespace='method_12836',getPath='method_12832',PLAYERS='field_15248',FIRE_AMBIENT='field_14993',
             FURNACE_FIRE_CRACKLE='field_15006',CAMPFIRE_CRACKLE='field_17483')
names.update(KeyboardHandler='class_309',keyPress='method_1466',screen='field_1755',setScreen='method_1507',Screen='class_437',Button='class_4185',GuiGraphics='class_332',Component='class_2561',literal='method_43470',setBoundingBox='method_3067')
names.update(FireBlock='class_2358',LiquidBlock='class_2404')
names.update(PackLocationInfo='class_9224',PackResources='class_3262',PackType='class_3264',
             AbstractPackResources='class_3255',PackRepository='class_3283',PackSource='class_5352',
             IoSupplier='class_7367',ResourceOutput='class_7664',BUILT_IN='field_25348',CLIENT_RESOURCES='field_14188',
             getRootResource='method_14410',getResource='method_14405',listResources='method_14408',
             getNamespaces='method_14406',packId='method_14409',openAllSelected='method_29211',
             getResourcePackRepository='method_1520',reloadResourcePacks='method_1521',
             ParticleOptions='class_2394')
def convert(s):
    if 'class OptionsMixin ' in s:
        s=s.replace('Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;', 'Lnet/minecraft/class_8132;').replace('Lnet/minecraft/client/gui/layouts/LayoutElement;', 'Lnet/minecraft/class_8021;')
        ui=dict(OptionsScreen='class_429',init='method_25426',addToFooter='method_48996',
                LayoutElement='class_8021',LinearLayout='class_8667',horizontal='method_52742',spacing='method_52735',
                addChild='method_52736',builder='method_46430',width='method_46432',build='method_46431')
        s=re.sub(r'\b\w+\b',lambda m:ui.get(m[0],m[0]),s)
    if 'class VisualScreen ' in s:
        s=s.replace(",SWAY,SHADER_WIND}", "}")  # NeoForge suspension and Weather bridge only
        s=s.replace('Component.translatable("ambience.visual.flames",','Component.method_43469("ambience.visual.flames",').replace('Component.translatable("ambience.visual.signal",','Component.method_43469("ambience.visual.signal",')
        s=s.replace('Component.translatable("ambience.visual.wind_volume",','Component.method_43469("ambience.visual.wind_volume",')
        s=s.replace('Component.translatable("ambience.toggle",','Component.method_43469("ambience.toggle",')
        gui=dict(rebuildWidgets='method_41843',setMessage='method_25355',translatable='method_43471',render='method_25394',width='field_22789',height='field_22790',init='method_25426',font='field_22793',title='field_22785',onClose='method_25419',builder='method_46430',bounds='method_46434',build='method_46431',drawCenteredString='method_27534',addRenderableWidget='method_37063')
        s=re.sub(r'\b\w+\b',lambda m:gui.get(m[0],m[0]),s)
    if "class IrisWind " in s: s=s.replace("SuspensionUniforms.bindLines(uniforms);","")
    if "class VesperPack " in s or "class SmokeRules " in s: return s
    s=s.replace('AbstractFurnaceBlock.LIT','AbstractFurnaceBlock.field_11105')
    if 'class MixMixin ' in s:
        s=s.replace('.gameRenderer.getMainCamera().getPosition()', '.field_1773.method_19418().method_19326()')
        s=s.replace('sound.isRelative()', 'sound.method_4787()')
        for axis,method,field in zip('xyz',(4784,4779,4778),(1352,1351,1350)):
            s=s.replace('sound.get'+axis.upper()+'()', 'sound.method_'+str(method)+'()')
            s=s.replace('eye.'+axis,'eye.field_'+str(field))
    if 'class Scene ' in s:
        s=s.replace('Heightmap.Types.MOTION_BLOCKING','class_2902.class_2903.field_13197')
        s=s.replace('world.getHeight(', 'world.method_8624(').replace('world.getRainLevel(', 'world.method_8430(')
        s=s.replace('.gameRenderer.getMainCamera().getFluidInCamera()', '.field_1773.method_19418().method_19334()')
        s=s.replace('FogType.WATER','class_5636.field_27886').replace('SoundEvents.WEATHER_RAIN_ABOVE','SoundEvents.field_15020')
        s=s.replace('LiquidBlock.LEVEL','LiquidBlock.field_11278')
        s=s.replace('MutableBlockPos','class_2339').replace('probe.set(', 'probe.method_10103(')
        for k,v in [('FIRE','field_10036'),('SOUL_FIRE','field_22089'),('FURNACE','field_10181'),('SMOKER','field_16334'),('BLAST_FURNACE','field_16333'),('AbstractFurnaceBlock','class_2363')]:
            s=re.sub(r'\b'+k+r'\b',v,s) if k!='FIRE' else s.replace('Blocks.FIRE','Blocks.field_10036')
        s=s.replace('Mix.field_10181','Mix.FURNACE').replace('Mix.field_16334','Mix.SMOKER')
    if 'class FlameMesh ' in s or 'class Firefly ' in s:
        s=s.replace('import com.mojang.blaze3d.vertex.VertexConsumer;','')
        for axis in 'xyz':s=s.replace('sample.'+axis+'()', 'sample.get('+str('xyz'.index(axis))+')')
        for side,num in zip(('NORTH','EAST','SOUTH','WEST','UP'),(11096,11094,11089,11088,11093)):
            s=s.replace('FireBlock.'+side,'FireBlock.field_'+str(num))
        s=s.replace('CampfireBlock.FACING' ,'CampfireBlock.field_17564')
        s=s.replace('AbstractFurnaceBlock.FACING','AbstractFurnaceBlock.field_11104')
        s=s.replace('part.getBlockState(', 'part.method_12254(')
        s=s.replace('cursor.set(', 'cursor.method_10103(').replace('game.level','game.field_1687')
        s=s.replace('game.gameRenderer.getMainCamera()', 'game.field_1773.method_19418()')
        s=s.replace('game.getTimer().getGameTimeDeltaPartialTick(', 'game.method_60646().method_60637(')
        s=s.replace('particleEngine.add(', 'particleEngine.method_3058(').replace('super.remove()', 'super.method_3085()')
        s=s.replace('.setColor(','.method_1336(').replace('void tick()', 'void method_3070()')
        for axis,field in zip('xyz',(1352,1351,1350)):
            s=s.replace('eye.'+axis,'eye.field_'+str(field))
        s=re.sub(r'\b\w+\b',lambda m:flame_names.get(m[0],m[0]),s)
    s=s.replace('TagKey.create(', 'TagKey.method_40092(').replace('.getType().is(tag)', '.getType().method_20210(tag)')
    s=s.replace('.value().coldEnoughToSnow(','.comp_349().coldEnoughToSnow(')
    s=s.replace('Minecraft.getInstance().level','Minecraft.getInstance().field_1687')
    s=s.replace('Lnet/minecraft/world/level/Level;', 'Lnet/minecraft/class_1937;').replace('Lnet/minecraft/core/particles/ParticleOptions;', 'Lnet/minecraft/class_2394;')
    if 'class RainImpactMixin' in s:
        s=s.replace('LevelRenderer','class_761').replace('tickRain','method_22713')
        s=s.replace('Lnet/minecraft/client/multiplayer/ClientLevel;', 'Lnet/minecraft/class_638;')
        s=s.replace('ParticleTypes.RAIN','ParticleTypes.field_11242').replace('CampfireBlock.SIGNAL_FIRE','CampfireBlock.'+flame_names['SIGNAL_FIRE'])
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
    from tools.wind_bed import stereo_wind
    (dest/'assets/ambience/sounds/wind0.ogg').write_bytes(stereo_wind())
    shutil.copytree('heat',dest/'heat')
    import flame_texture
    flame_texture.generate(dest)
    import torch_model
    torch_model.generate(dest)
    (dest/'fire-overlay/assets').mkdir(parents=True)
    shutil.move(dest/'assets/minecraft',dest/'fire-overlay/assets/minecraft')
    shutil.copytree('fire-original',dest/'fire-original')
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
    if loader=='neoforge':
        for file in Path('neo').glob('*.java'): shutil.copy(file,src)
    if loader=='fabric': shutil.copy('fabric/AmbienceMenu.java',src)
    cp=os.environ[loader.upper()+'_JAR']+os.pathsep+os.environ['LIBS']
    subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-proc:none','-source','21','-target','21','-sourcepath',str(src),'-classpath',cp,'-d',str(dest),*map(str,src.glob('*.java'))],check=True)
    (dest/'ambience.mixins.json').write_text(json.dumps({'required':True,'minVersion':'0.8','package':'net.xpotato.ambience.mixin','compatibilityLevel':'JAVA_21','client':['FirePackMixin','FireMixin','OpenFireMixin','RainImpactMixin','FurnaceMixin','SceneMixin','SmokeMixin','IrisMixin','MixMixin','VisualKeyMixin','OptionsMixin']+(['SignWindMixin'] if loader=='neoforge' else []),'injectors':{'defaultRequire':1}}))
    if loader=='fabric':
        (dest/'fabric.mod.json').write_text(json.dumps(dict(schemaVersion=1,id='principia_ambience',version=version,name='Principia: Ambience',license=LICENSE,environment='client',entrypoints={'modmenu':['net.xpotato.ambience.AmbienceMenu']},mixins=['ambience.mixins.json'],depends=dict({'fabric-resource-loader-v0':'*'},minecraft='1.21.1',fabricloader='>=0.16.0',java='>=21'))))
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
    artifact = Path(f'principia-ambience-{loader}-1.21.1-{version}.jar')
    with zipfile.ZipFile(artifact,'w',8) as z:
        for p in sorted(dest.rglob('*')):
            if p.is_file():z.write(p,p.relative_to(dest))
    from tools.check_jar import validate
    validate([artifact], loader=loader)
