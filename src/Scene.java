package net.xpotato.ambience;

import static net.xpotato.ambience.Visuals.Feature.*;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Scene {
    private static final boolean TRACE = Boolean.getBoolean("ambience.trace");
    private final Layer fire = new Layer("embers", SoundSource.BLOCKS, .32f*Mix.FIRE, false);
    private final Hearths<BlockPos> hearths=new Hearths<>();
    private final Layer[] camps=new Layer[Hearths.LIMIT];
    {
        for(int i=0;i<camps.length;i++)camps[i]=new Layer("camp"+i,1f,Hearths.rate(i));
    }
    // A single sustained voice per furnace type. Other kinds never steal its anchor.
    private final Layer furnace=new Layer("furnace",Mix.FURNACE,1f);
    private final Layer smoker=new Layer("smoker",Mix.SMOKER,.92f);
    private final Layer blast=new Layer("blast",Mix.BLAST,.84f);
    public final Horizon horizon=new Horizon();
    private final Layer front=new Layer("wind",SoundSource.WEATHER,.012f,true,"approach",.74f);
    private final Layer wash=new Layer("rain",SoundSource.WEATHER,.042f,true,"far-rain",.78f);
    private final Layer rain = new Layer("rain", SoundSource.WEATHER, .165f, true);
    private final Layer patter = new Layer("patter",SoundSource.WEATHER,.105f,true);
    private final Layer pondRain=new Layer("pondrain",SoundSource.WEATHER,.115f,true);
    private final RainField rainField=new RainField();
    private final Layer air = new Layer("still", SoundSource.AMBIENT,.0028f,true);
    public final Wind.Filter filter=new Wind.Filter();
    public Wind flow=Wind.CALM;
    private final Layer wind = new Layer("wind",SoundSource.WEATHER,.060f,true);
    private final SoundField canopy=new SoundField(), streams=new SoundField();
    private final Layer leafBed=new Layer("leaves",SoundSource.AMBIENT,.085f*Mix.LEAVES,true,"leaves",.973f);
    private final Layer waterBed=new Layer("stream",SoundSource.BLOCKS,.23f,true,"stream",.969f);
    private final Voices forest=new Voices(leafBed,"canopy",.42), river=new Voices(waterBed,"brook",.60);
    private final Layer[] layers = {leafBed,waterBed,fire,furnace,smoker,blast,rain,patter,pondRain,air,wind,front,wash};
    private final Caller[] insects = {
        new Caller("abura",.032f),new Caller("higurashi",.046f),new Caller("bell",.040f),
        new Caller("bush",.036f),new Caller("ash",.030f),new Caller("field",.041f)
    };
    private static final class Caller {
        final String species;
        final Layer[] pair;
        final int[] countdown={0,0};
        final boolean[] singing={false,false};
        boolean active;
        double bearing;
        int lead=-1;
        final float[] variation={1,1};
        Caller(String name,float gain) {
            species=name;
            if (Boolean.getBoolean("ambience.disable.insects") || Boolean.getBoolean("ambience.disable."+name)) gain=0;
            pair=new Layer[]{new Layer(name,SoundSource.AMBIENT,gain*1.13f,false),
                new Layer(name+"_far",SoundSource.AMBIENT,gain*.98f,false)};
        }
        void update(ClientLevel world,String selected,int cx,int cy,int cz) {
            var random=ThreadLocalRandom.current();
            boolean enabled=INSECTS.on() && species.equals(selected);
            if (enabled && !active) {
                bearing=random.nextDouble(2*Math.PI);
                lead=random.nextInt(2);
                countdown[lead]=0; countdown[1-lead]=random.nextInt(5,15);
                singing[0]=singing[1]=false;
            }
            active=enabled;
            for (int i=0;i<2;i++) {
                Layer layer=pair[i];
                if (active && --countdown[i]<=0) {
                    singing[i]=!singing[i];
                    if (singing[i]) {
                        // Each call stays at a fixed point in world space.
                        double angle=bearing+i*Math.PI+random.nextDouble(-.53,.53);
                        int lane=i==lead?0:1;
                        double d=random.nextDouble(3.4+lane*3,5.8+lane*3);
                        variation[i]=random.nextFloat(.79f,1.06f);
                        int height=switch(species){case "abura","higurashi","ash"->random.nextInt(2,5);default->0;};
                        layer.position=new BlockPos(cx+(int)Math.round(d*Math.cos(angle)),cy+height,cz+(int)Math.round(d*Math.sin(angle)));
                        countdown[i]=random.nextInt(10,25);
                        if (TRACE) System.out.println("Ambience caller "+layer.name+" "+layer.position);
                    } else countdown[i]=random.nextInt(6,17)+(random.nextInt(4)==0 ? random.nextInt(8,21) : 0);
                }
                if (enabled && singing[i] && (Math.hypot(layer.position.getX()-cx,layer.position.getZ()-cz)>12
                    || !world.hasChunkAt(layer.position.getX(),layer.position.getZ())
                    || cold(world,new BlockPos(layer.position.getX(),cy,layer.position.getZ())))) {
                    singing[i]=false; countdown[i]=3;
                }
                layer.multiplier*=variation[i];
                layer.distance=enabled && singing[i]?0:Integer.MAX_VALUE;
                layer.update(false);
            }
        }
    }
    private String current="-", candidate="-";
    private int stable;
    private int delay;

    public boolean replaces(SoundEvent event) {
        if(event==SoundEvents.CAMPFIRE_CRACKLE && BURN.on() && Fire.ENABLED){
            for(Layer camp:camps)if(camp.active())return true;
        }
        if (event==SoundEvents.FIRE_AMBIENT)
            return BURN.on() && Fire.ENABLED && fire.active();
        if (event==SoundEvents.FURNACE_FIRE_CRACKLE) return BURN.on() && Fire.ENABLED && furnace.active();
        if (event == SoundEvents.WATER_AMBIENT) return STREAM.on() && (river.active() || waterBed.active());
        return (event==SoundEvents.WEATHER_RAIN || event==SoundEvents.WEATHER_RAIN_ABOVE)
            && RAIN_AUDIO.on() && rain.level>0 && (submerged() || rain.active() || patter.active() || pondRain.active());
    }

    private int climateAge,afterRain;
    private double temp=Double.NaN, humidity=Double.NaN;
    public void climate(float c,float h) {
        if(!Float.isFinite(c) || !(h>=0 && h<=1)) return;
        temp=c; humidity=h; climateAge=100;
    }
    private final Repertoire clips=new Repertoire(ThreadLocalRandom.current());
    private final LocalVoices local=new LocalVoices();
    private String lastAnimal="-";
    private int pause=ThreadLocalRandom.current().nextInt(24,51);
    private void animal(ClientLevel world,BlockPos here,BlockPos bank,String id) {
        if (id.equals("-")) return;
        boolean frog=Ecology.frog(id) && !id.equals("coqui");
        boolean mammal=Ecology.mammal(id);
        int radius=mammal?10:7;
        var random=ThreadLocalRandom.current();
        double angle=random.nextDouble(2*Math.PI);
        int ax=frog?bank.getX():here.getX()+(int)Math.round(radius*Math.cos(angle));
        int az=frog?bank.getZ():here.getZ()+(int)Math.round(radius*Math.sin(angle));
        if(!world.hasChunkAt(ax,az) || (!Ecology.northern(id) && cold(world,new BlockPos(ax,here.getY(),az)))) return;
        boolean low=(mammal && !id.equals("howler")) || id.equals("matsu") || id.equals("kane") || id.equals("emma") || id.equals("coqui");
        double ay=frog?bank.getY()+1:here.getY()+(low?1:random.nextInt(3,6));
        String clip=clips.next(id);
        var call=SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("ambience",clip));
        world.playLocalSound(ax+.5,ay,az+.5,call,SoundSource.AMBIENT,Ecology.gain(id)*random.nextFloat(.88f,1.04f),1f,false);
        lastAnimal=id;
        pause=mammal?random.nextInt(300,601):id.equals("owl")?random.nextInt(150,301):random.nextInt(80,181);
        if(TRACE) System.out.println("Ambience wildlife "+clip+" cooldown="+pause);
    }
    private int calendarDay, remaining;
    public void date(int day) {
        calendarDay=day;
        remaining=100;
    }
    private static boolean snow(Block b) {
        return b==Blocks.SNOW || b==Blocks.SNOW_BLOCK || b==Blocks.POWDER_SNOW;
    }
    private static boolean cold(ClientLevel world,BlockPos pos) {
        return world.getBiome(pos).value().coldEnoughToSnow(pos)
            || snow(world.getBlockState(pos).getBlock())
            || snow(world.getBlockState(new BlockPos(pos.getX(),pos.getY()-1,pos.getZ())).getBlock());
    }

    private final FlameMesh.Sources flames = new FlameMesh.Sources();
    private static boolean submerged(){
        return Minecraft.getInstance().gameRenderer.getMainCamera().getFluidInCamera()==FogType.WATER;
    }

    private void rainfall(ClientLevel world,BlockPos here,boolean exposed){
        float intensity=world.getRainLevel(1f);
        if(!RAIN_AUDIO.on() || rain.level==0 || intensity<=0 || !world.dimensionType().hasSkyLight())return;
        if(submerged()){
            if(TRACE)System.out.println("Ambience rain submerged");
            return;
        }
        rainField.clear();
        for(int dx=-4;dx<=4;dx+=2)for(int dz=-4;dz<=4;dz+=2){
            int ax=here.getX()+dx,az=here.getZ()+dz;
            if(!world.hasChunkAt(ax,az))continue;
            int top=world.getHeight(Heightmap.Types.MOTION_BLOCKING,ax,az);
            int delta=top-here.getY();
            boolean receives=delta>-26 && delta<12 && world.isRainingAt(new BlockPos(ax,top,az));
            var receivingBlock=receives?world.getBlockState(new BlockPos(ax,top-1,az)).getBlock():null;
            rainField.add(dx*dx+dz*dz,delta,receivingBlock instanceof LeavesBlock,receives,receivingBlock==Blocks.WATER);
        }
        rain.multiplier=rainField.bed(exposed)*intensity;
        patter.multiplier=rainField.impacts()*intensity;
        pondRain.multiplier=rainField.waterHits()*intensity;
        if(pondRain.multiplier>.002f)pondRain.offer(0,here,false);
        if(rain.multiplier>.002f)rain.offer(0,here,false);
        if(patter.multiplier>.002f)patter.offer(0,here,false);
        if(TRACE)System.out.println("Ambience rain height="+here.getY()+" wash="+rain.multiplier+" hits="+patter.multiplier+" pond="+pondRain.multiplier);
    }

    public void sample(ClientLevel world,int cx,int cy,int cz) {
        VesperPack.discover();
        if (remaining>0 && --remaining==0) calendarDay=0;
        if(climateAge>0 && --climateAge==0) temp=humidity=Double.NaN;
        horizon.step();
        flow=filter.advance();
        if (FlameMesh.ACTIVE) flames.sample(world,cx,cy,cz);
        if (delay-- > 0) return;
        delay = 9;
        hearths.clear();
        for (Layer layer : layers) layer.distance = Integer.MAX_VALUE;
        var here = new BlockPos(cx,cy,cz);
        boolean surface=world.dimensionType().hasSkyLight() && !world.getBlockState(here).getFluidState().isSource()
            && world.getBlockState(here).getBlock()!=Blocks.WATER;
        boolean outside=surface && world.canSeeSky(here);
        // A canopy edge must not repeatedly mute outdoor sound.
        if (surface && !outside) {
            for (int i=-2; i<=2 && !outside; i+=4) {
                outside=(world.hasChunkAt(cx+i,cz) && world.canSeeSky(new BlockPos(cx+i,cy,cz)))
                    || (world.hasChunkAt(cx,cz+i) && world.canSeeSky(new BlockPos(cx,cy,cz+i)));
            }
        }
        boolean wet=world.isRainingAt(here);
        long hour=Math.floorMod(world.getDayTime(),24000L);
        rainfall(world,here,wet);
        float windLevel=WIND_AUDIO.on() ? flow.audioLevel(Visuals.windVolume) : 0;
        wind.multiplier=windLevel;
        front.multiplier=0;
        if(outside && !wet && !submerged() && world.getRainLevel(1f)<.05f && RAIN_AUDIO.on()){
            int sector=horizon.strongest();
            float approaching=horizon.sound(sector);
            if(approaching>.05f){
                wash.multiplier=approaching;
                front.multiplier=approaching*windLevel;
                if(front.multiplier>0)front.offer(0,here,false);
                wash.offer(0,here,false);
            }
        }
        String biome=world.getBiome(here).unwrapKey().map(key -> key.location().toString()).orElse("");
        if (outside && AIR.on()) air.offer(0,here,false);
        double strength=flow.strength();
        canopy.clear(); streams.clear();
        if (outside && strength>0) {
            if(windLevel>0 && !submerged())wind.offer(0,here,false);
            if (TRACE) System.out.println("Ambience flow "+flow+" wind gain "+wind.multiplier);
            var r=ThreadLocalRandom.current();
            if (DRIFT.on() && !Boolean.getBoolean("ambience.disable.drift") && strength>.09 && !wet) {
                for (int i=0;i<1+(int)(strength*4);i++) {
                    var dust=Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.WHITE_ASH,
                        cx+r.nextDouble(-4,4),cy+r.nextDouble(.5,3.3),cz+r.nextDouble(-4,4),0,0,0);
                    if (dust!=null) {
                        dust.setParticleSpeed(flow.dx(),-.005,flow.dz());
                        dust.setColor(.72f,.68f,.49f);
                    }
                }
            }
        }
        boolean frozen=!outside || cold(world,here);
        if(wet) afterRain=120;
        else if(afterRain>0) afterRain--;
        double moisture=afterRain>0 ? .88 : humidity;
        String next=wet ? "-" : Ecology.insect(biome,hour,calendarDay,frozen,temp,moisture);
        if(local.owns(world,cx,cy,cz,next))next="-";
        float density=switch(Ecology.zone(biome)) {
            case HUMID -> afterRain>0 ? .86f : .65f;
            case DRY -> afterRain>0 ? .72f : .52f;
            case COOL -> .48f;
            default -> calendarDay==0?.72f:1f;
        };
        for(Caller insect:insects) for(Layer layer:insect.pair) layer.multiplier=density;
        if (!next.equals(candidate)) { candidate=next; stable=0; }
        if ((++stable==3 || next.equals("-")) && !current.equals(next)) {
            current=next;
            if (TRACE) System.out.println("Ambience biome "+biome+" -> "+current);
        }
        for (Caller insect : insects) insect.update(world,current,cx,cy,cz);

        BlockPos bank=null;
        int surfaces=0;
        // One bounded search per half-second. Never request chunk loading.
        var probe=new BlockPos.MutableBlockPos();
        for (int dx=-9; dx<=9; dx++) for (int dz=-9; dz<=9; dz++) {
            int horizontal=dx*dx+dz*dz;
            if (horizontal>=81 || !world.hasChunkAt(cx+dx,cz+dz)) continue;
            for (int dy=-8; dy<=8; dy++) {
                int d=horizontal+dy*dy;
                if (d>=81) continue;
                probe.set(cx+dx,cy+dy,cz+dz);
                var state=world.getBlockState(probe);
                if(state.isAir()) continue;
                var b=state.getBlock();
                if(Fire.ENABLED && BURN.on()) {
                    Layer appliance=b==Blocks.FURNACE?furnace:b==Blocks.SMOKER?smoker:b==Blocks.BLAST_FURNACE?blast:null;
                    if(appliance!=null && d<appliance.distance && state.getValue(AbstractFurnaceBlock.LIT)){
                        appliance.offer(d,new BlockPos(cx+dx,cy+dy,cz+dz),false);
                        appliance.multiplier=Mix.distance(d);
                    } else if((b==Blocks.CAMPFIRE || b==Blocks.SOUL_CAMPFIRE) && state.getValue(CampfireBlock.LIT)){
                        hearths.offer(new BlockPos(cx+dx,cy+dy,cz+dz),d,b==Blocks.SOUL_CAMPFIRE);
                    } else if(d<fire.distance && (b==Blocks.FIRE || b==Blocks.SOUL_FIRE)){
                        fire.offer(d,new BlockPos(cx+dx,cy+dy,cz+dz),b==Blocks.SOUL_FIRE);
                        fire.multiplier=Mix.distance(d)*.75f;
                    }
                }
                if(d>36 || dy< -5 || (b!=Blocks.WATER && !(b instanceof LeavesBlock))) continue;
                var p=new BlockPos(cx+dx,cy+dy,cz+dz);
                if (b==Blocks.WATER && Math.abs(dy)<=2 && d>=9 && state.getFluidState().isSource()) {
                    var above=new BlockPos(cx+dx,cy+dy+1,cz+dz);
                    if(world.getBlockState(above).isAir() && world.canSeeSky(above) && ThreadLocalRandom.current().nextInt(++surfaces)==0)bank=p;
                }
                if (b==Blocks.WATER && !state.getFluidState().isSource()) streams.add(dx,dy,dz,state.getValue(LiquidBlock.LEVEL));
                else if (b instanceof LeavesBlock && world.dimensionType().hasSkyLight() && world.canSeeSky(new BlockPos(cx+dx,cy+dy+1,cz+dz)))
                    canopy.add(dx,dy,dz,0);
            }
        }
        canopy.advance(flow);
        forest.mix(world,here,canopy,LEAF.on(),wet,flow,filter.leafLevel());
        river.mix(world,here,streams,STREAM.on(),wet,flow,streams.river());
        mixCamps(wet);
        float trim=Mix.bankTrim(furnace.weight(),smoker.weight(),blast.weight());
        furnace.multiplier*=trim;smoker.multiplier*=trim;blast.multiplier*=trim;
        for (Layer layer : layers) layer.update(wet);
        if(FIREFLIES.on() && bank!=null && !Boolean.getBoolean("ambience.disable.fireflies")
            && Ecology.fireflies(biome,hour,calendarDay,!frozen,wet,temp,moisture,flow.speed())
            && !local.owns(world,cx,cy,cz,"firefly")) {
            var rng=ThreadLocalRandom.current();
            if(rng.nextDouble()<.58) {
                double px=bank.getX()+rng.nextDouble(.15,.85),py=bank.getY()+rng.nextDouble(1.24,1.87),pz=bank.getZ()+rng.nextDouble(.15,.85);
                Firefly.spawn(world,px,py,pz,rng.nextDouble(-.009,.009)+flow.dx()*.04,
                    rng.nextDouble(-.009,.009)+flow.dz()*.04,rng.nextInt(22,49));
                if(TRACE)System.out.println("Ambience firefly "+bank);
            }
        }
        if(!WILDLIFE.on())return;
        if(pause>0) pause--;
        else {
            String call=Ecology.pick(biome,hour,calendarDay,outside,frozen,bank!=null,temp,moisture,wet,lastAnimal,id -> local.owns(world,cx,cy,cz,id));
            animal(world,here,bank,call);
        }
    }

    private void mixCamps(boolean wet){
        hearths.assign();
        float trim=hearths.trim(fire.weight());
        fire.multiplier*=trim;
        for(Layer camp:camps)camp.distance=Integer.MAX_VALUE;
        for(int i=0;i<hearths.size();i++){
            Layer camp=camps[hearths.slot(i)];
            if(!hearths.key(i).equals(camp.position))camp.release();
            camp.offer(hearths.distance(i),hearths.key(i),hearths.blue(i));
            camp.multiplier=Mix.distance(camp.distance)*trim;
        }
        for(Layer camp:camps){
            if(camp.distance==Integer.MAX_VALUE)camp.release();
            else camp.update(wet);
        }
    }

    private static final class Voices {
        final Layer bed;
        final Layer[] directions=new Layer[8];
        final double limit;
        int cooldown=8;
        Voices(Layer bed,String prefix,double limit){
            this.bed=bed;this.limit=limit;
            for(int i=0;i<8;i++) directions[i]=new Layer(prefix+i,bed.bus,bed.level,false);
        }
        boolean active(){for(Layer layer:directions)if(layer.active())return true;return false;}
        void mix(ClientLevel world,BlockPos here,SoundField field,boolean enabled,boolean wet,Wind wind,double gain){
            boolean trees=bed.bus==SoundSource.AMBIENT;
            double power=enabled && bed.level>0?gain*field.level():0;
            // Hold across a gap in foliage only while wind is still driving it.
            if(trees && (!enabled || gain==0))bed.multiplier=0;
            double total=0;
            for(var s:field.sectors) total+=s.mass;
            double pan=total>0?limit:0;
            if(power>0){
                bed.offer(0,here,false);
                bed.multiplier=(float)(power*Math.sqrt(1-pan*pan));
            }
            var random=ThreadLocalRandom.current();
            SoundField.Sector point=null;
            int occupied=0;
            for(int i=0;i<8;i++){
                var s=field.sectors[i];
                Layer layer=directions[i];
                layer.distance=Integer.MAX_VALUE;
                if(power>0 && s.mass>0){
                    double swell=trees?.78+.22*field.gust(s,wind):1;
                    layer.multiplier=(float)(power*pan*Math.sqrt(s.mass/total)*swell);
                    layer.offer(0,new BlockPos(here.getX()+s.dx,here.getY()+s.dy,here.getZ()+s.dz),false);
                    if(random.nextInt(++occupied)==0)point=s;
                }
                layer.update(wet);
            }
            if(power<=0 || (trees && !wind.rustles())){cooldown=8;return;}
            if(--cooldown>0)return;
            boolean impact=!trees && field.fall()>0;
            if(impact){
                var below=world.getBlockState(new BlockPos(here.getX()+field.footX(),here.getY()+field.footY()-1,here.getZ()+field.footZ()));
                if(below.isAir() || (below.getBlock()==Blocks.WATER && below.getValue(LiquidBlock.LEVEL)>=8))
                    impact=false;
            }
            if(point==null && !impact){cooldown=8;return;}
            String id=trees?(random.nextDouble()<wind.creakChance()?"creak":"rustle")+random.nextInt(2)
                :impact?"splash0":"drop0";
            int ax=here.getX()+(impact?field.footX():point.dx);
            int ay=here.getY()+(impact?field.footY():point.dy);
            int az=here.getZ()+(impact?field.footZ():point.dz);
            var event=SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("ambience",id));
            float volume=(float)(bed.level*power*(trees?.74:.48)*(wet?.73:1));
            world.playLocalSound(ax+.5,ay+.5,az+.5,event,bed.bus,volume,random.nextFloat(.92f,1.06f),false);
            cooldown=random.nextInt(16,35)-(int)(trees?6*wind.strength():Math.min(6,field.fall()));
            if(TRACE)System.out.println("Ambience local "+id+" "+ax+","+ay+","+az+" sectors="+occupied+" fall="+field.fall());
        }
    }

    private static final class Layer {
        final String name;
        final SoundSource bus;
        final float level;
        final boolean centered;
        final SoundEvent event;
        Loop voice;
        int distance;
        BlockPos position;
        boolean blue;
        int missing;
        final boolean windBed,foliage;
        float multiplier=1;
        final float speed;
        Layer(String label,float gain,float speed){
            this("embers",SoundSource.BLOCKS,.32f*Mix.FIRE*gain,false,label,speed);
        }
        float weight(){return distance==Integer.MAX_VALUE || level==0 ? 0:multiplier;}
        Layer(String id,SoundSource bus,float gain,boolean centered) {
            this(id,bus,gain,centered,id,1f);
        }
        Layer(String id,SoundSource bus,float gain,boolean centered,String label,float speed) {
            windBed=id.equals("wind");
            foliage=id.equals("leaves") || id.startsWith("canopy");
            this.name=label; this.speed=speed; this.bus=bus; this.centered=centered;
            this.level=Boolean.getBoolean("ambience.disable."+id) ? 0 : gain;
            this.event=SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("ambience",id));
        }
        void offer(int d,BlockPos p,boolean soul) {
            if (d>=distance) return;
            distance=d; position=p; blue=soul;
        }
        boolean active() {
            return voice!=null && voice.goal>0 && !voice.isStopped() && Minecraft.getInstance().getSoundManager().isActive(voice);
        }
        void release(){
            if(voice!=null){
                if(TRACE)System.out.println("Ambience release "+name+" "+position);
                voice.goal=0;
                voice=null;
            }
            position=null;
        }
        void update(boolean wet) {
            float gain=distance==Integer.MAX_VALUE ? 0 : level*multiplier;
            if (wet && bus!=SoundSource.WEATHER) gain*=.73f;
            if (gain>0) missing=0;
            if (gain==0) {
                // Bridge a missed exposure sample or a brief lull, never a mute.
                if (windBed && WIND_AUDIO.on() && Visuals.windVolume>0 && !submerged()
                        && (name.equals("wind") || RAIN_AUDIO.on()) && missing++<1
                        && voice!=null && !voice.isStopped() && voice.goal>0) return;
                if (bus==SoundSource.BLOCKS && missing++<2 && voice!=null && voice.goal>0) { voice.goal=.0001f; return; }
                if ((name.equals("still") || (name.equals("leaves") && multiplier>0) || name.equals("stream")) && missing++<3) return;
                if (voice!=null && voice.goal>0) {
                    voice.goal=0;
                    if (TRACE) System.out.println("Ambience fade "+name);
                }
                return;
            }
            var manager=Minecraft.getInstance().getSoundManager();
            if (voice==null || voice.isStopped() || !manager.isActive(voice)) {
                voice=new Loop(this,gain);
                manager.play(voice);
                if (TRACE) System.out.println("Ambience start "+name);
            }
            voice.goal=gain;
            if (!centered) voice.anchor=position;
            voice.rate=blue ? .96f*speed : speed;
            if (TRACE && (bus==SoundSource.BLOCKS || windBed))
                System.out.println("Ambience bed "+name+" d2="+distance+" goal="+gain+" rate="+voice.rate+" pos="+position);
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        final boolean weatherBed, windBed, foliage;
        float goal,rate;
        BlockPos anchor;
        Loop(Layer layer,float gain) {
            super(layer.event,layer.bus,SoundInstance.createUnseededRandom());
            windBed=layer.windBed;
            foliage=layer.foliage;
            weatherBed=layer.bus==SoundSource.WEATHER && layer.centered;
            // A world anchor updated twice a second falls behind a flying listener.
            looping=true; relative=layer.centered;
            volume=Math.min(.001f,gain); goal=gain; anchor=relative ? null : layer.position;
            pitch=rate=layer.blue ? .96f*layer.speed : layer.speed;
            if (!relative) { x=anchor.getX()+.5; y=anchor.getY()+.5; z=anchor.getZ()+.5; }
        }
        @Override public void tick() {
            if(weatherBed && submerged()){volume=goal=0;stop();return;}
            float fade=weatherBed && goal==0 ? (windBed ? .16f : .33f) : relative ? .055f : .085f;
            if(foliage && goal==0)fade=.20f;
            volume+=(goal-volume)*fade;
            pitch+=(rate-pitch)*.08f;
            if (!relative) {
                x+=(anchor.getX()+.5-x)*.18;
                y+=(anchor.getY()+.5-y)*.18;
                z+=(anchor.getZ()+.5-z)*.18;
            }
            if (goal==0 && volume<(windBed || foliage ? .0001f : .002f)) stop();
        }
    }
}
