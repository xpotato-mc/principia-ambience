package net.xpotato.ambience;

import java.util.*;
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

public final class Scene {
    private static final boolean TRACE = Boolean.getBoolean("ambience.trace");
    private final Layer fire = new Layer("embers", SoundSource.BLOCKS, .32f, false);
    private final Layer leaves = new Layer("leaves", SoundSource.AMBIENT, .085f, false);
    private final Layer water = new Layer("stream", SoundSource.BLOCKS, .23f, false);
    private final Layer rain = new Layer("rain", SoundSource.WEATHER, .21f, true);
    private final Layer air = new Layer("still", SoundSource.AMBIENT,.014f,true);
    private final Layer[] insects = {
        insect("abura",.032f),insect("higurashi",.046f),insect("bell",.040f),
        insect("bush",.036f),insect("ash",.030f),insect("field",.041f)
    };
    private static Layer insect(String id,float gain) {
        return new Layer(id,SoundSource.AMBIENT,Boolean.getBoolean("ambience.disable.insects") ? 0 : gain,true);
    }
    private final Layer[] layers = {fire,leaves,water,rain,air};
    private String current="-", candidate="-";
    private int stable;
    private int delay;

    public boolean replaces(SoundEvent event) {
        if (event == SoundEvents.WATER_AMBIENT) return water.active();
        return event == SoundEvents.WEATHER_RAIN && rain.active();
    }

    public void sample(ClientLevel world,int cx,int cy,int cz) {
        if (delay-- > 0) return;
        delay = 9;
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
        if (wet) rain.offer(0,here,false);
        String biome=world.getBiome(here).unwrapKey().map(key -> key.location().toString()).orElse("");
        if (outside) air.offer(0,here,false);
        String next=outside && !wet ? Habitat.select(biome,hour) : "-";
        if (!next.equals(candidate)) { candidate=next; stable=0; }
        if (++stable==3 && !current.equals(next)) {
            current=next;
            if (TRACE) System.out.println("Ambience biome "+biome+" -> "+current);
        }
        for (Layer insect : insects) {
            insect.distance=Integer.MAX_VALUE;
            if (insect.name.equals(current)) insect.offer(0,here,false);
            insect.update(false);
        }

        // One bounded search per half-second. Never request chunk loading.
        for (int dx=-6; dx<=6; dx++) for (int dz=-6; dz<=6; dz++) {
            if (dx*dx+dz*dz>36 || !world.hasChunkAt(cx+dx,cz+dz)) continue;
            for (int dy=-5; dy<=6; dy++) {
                int d=dx*dx+dy*dy+dz*dz;
                if (d>36) continue;
                var p=new BlockPos(cx+dx,cy+dy,cz+dz);
                var state=world.getBlockState(p);
                var b=state.getBlock();
                if (Fire.ENABLED && (b==Blocks.CAMPFIRE || b==Blocks.SOUL_CAMPFIRE) && state.getValue(CampfireBlock.LIT))
                    fire.offer(d,p,b==Blocks.SOUL_CAMPFIRE);
                else if (b==Blocks.WATER && !state.getFluidState().isSource()) water.offer(d,p,false);
                else if (b instanceof LeavesBlock && world.dimensionType().hasSkyLight() && world.canSeeSky(new BlockPos(cx+dx,cy+dy+1,cz+dz)))
                    leaves.offer(d,p,false);
            }
        }
        for (Layer layer : layers) layer.update(wet);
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
        Layer(String id,SoundSource bus,float gain,boolean centered) {
            this.name=id; this.bus=bus; this.centered=centered;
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
        void update(boolean wet) {
            float gain=distance==Integer.MAX_VALUE ? 0 : level;
            if (wet && bus!=SoundSource.WEATHER) gain*=.73f;
            if (gain>0) missing=0;
            if (gain==0) {
                if ((name.equals("still") || name.equals("leaves") || name.equals("stream")) && missing++<3) return;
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
            voice.anchor=position;
            voice.rate=blue ? .84f : 1f;
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        float goal,rate;
        BlockPos anchor;
        Loop(Layer layer,float gain) {
            super(layer.event,layer.bus,SoundInstance.createUnseededRandom());
            looping=true; relative=layer.centered;
            volume=.001f; goal=gain; anchor=layer.position;
            pitch=rate=layer.blue ? .84f : 1f;
            if (!relative) { x=anchor.getX()+.5; y=anchor.getY()+.5; z=anchor.getZ()+.5; }
        }
        @Override public void tick() {
            volume+=(goal-volume)*(relative ? .055f : .085f);
            pitch+=(rate-pitch)*.08f;
            if (!relative) {
                x+=(anchor.getX()+.5-x)*.18;
                y+=(anchor.getY()+.5-y)*.18;
                z+=(anchor.getZ()+.5-z)*.18;
            }
            if (goal==0 && volume<.002f) stop();
        }
    }
}
