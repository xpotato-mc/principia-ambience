package net.xpotato.ambience;

import static net.xpotato.ambience.Visuals.Feature.*;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public final class Fire {
    private static final SoundEvent TICK = sound("wick");
    private static final SoundEvent SNAP = sound("snap");

    public static final boolean ENABLED = !Boolean.getBoolean("ambience.disableFire");
    private static long lastTick = Long.MIN_VALUE;
    private static long nextSnap, nextTick;
    private static int levelId;

    private static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("ambience", id));
    }

    // animateTick runs on the client thread. Never retain levels or mutable positions.
    public static boolean emit(BlockState state, Level world, BlockPos pos) {
        if (!ENABLED) return false;
        var b = state.getBlock();
        boolean wall = b == Blocks.WALL_TORCH || b == Blocks.SOUL_WALL_TORCH;
        boolean camp = b == Blocks.CAMPFIRE || b == Blocks.SOUL_CAMPFIRE;
        if (!camp && !wall && b != Blocks.TORCH && b != Blocks.SOUL_TORCH) return false;
        if (camp && !state.getValue(CampfireBlock.LIT)) return false;
        boolean soul = b == Blocks.SOUL_CAMPFIRE || b == Blocks.SOUL_TORCH || b == Blocks.SOUL_WALL_TORCH;
        double x = pos.getX() + .5, z = pos.getZ() + .5;
        double y = pos.getY() + (camp ? .46 : wall ? FlameMotion.WALL_TOP+.044 : .67);
        if (wall) {
            var face = state.getValue(WallTorchBlock.FACING);
            x -= FlameMotion.WALL_INSET * face.getStepX();
            z -= FlameMotion.WALL_INSET * face.getStepZ();
        }
        long time = world.getGameTime();
        var rng = ThreadLocalRandom.current();
        Wind wind = world instanceof Wind.Receiver receiver && world.canSeeSky(new BlockPos(pos.getX(),pos.getY()+1,pos.getZ()))
            ? receiver.ambience$wind() : Wind.CALM;
        double gust = wind.dx(), cross = wind.dz();
        double sway = .008 * Math.sin(time * .31 + x * 11 + z * 7 + y * 3);
        if (camp) {
            // Only change sparks and sound. Block entity owns cooking and signal smoke.
            x += rng.nextDouble(-.21, .21);
            z += rng.nextDouble(-.21, .21);
        } else if ((!SMOKE_FX.on() || !FlameMesh.covers(world,pos)) && (FIRE_MESH.on() || SMOKE_FX.on()) && (!SMOKE_FX.on() || rng.nextInt(3) == 0) && (!wall || world.getBlockState(new BlockPos(pos.getX(),pos.getY()+1,pos.getZ())).isAir())) {
            world.addParticle(ParticleTypes.SMOKE, x, y+.05, z, gust*.5+sway, .018, cross*.5+sway*.6);
        }
        if (levelId!=System.identityHashCode(world) || time<lastTick) {
            levelId=System.identityHashCode(world);
            nextSnap=time+80; nextTick=time+40;
        }
        lastTick=time;
        boolean tracked=camp && FlameMesh.covers(world,pos);
        boolean pop = camp && (tracked ? FlameMesh.tryBurst(world,pos,time,rng) :
                time>=nextSnap && rng.nextInt(4)==0);
        if (pop) {
            if(!tracked) nextSnap=time+rng.nextInt(230,540);
            if(Boolean.getBoolean("ambience.trace")) System.out.println("Ambience snap "+pos+" time="+time);
        }
        if ((!camp && !FIRE_MESH.on() && SMOKE_FX.on()) || (FIRE_MESH.on() && !FlameMesh.covers(world,pos)))
            world.addParticle(soul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                x, y, z, gust*.12+sway, pop ? .031 : .009, cross*.12+sway*.55);
        if (pop && SPARKS.on() && !FlameMesh.covers(world,pos)) {
            for (int i=0; i<3; i++) {
                world.addParticle(soul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME,
                    x, y, z, gust*.4+rng.nextDouble(-.035,.035), rng.nextDouble(.035,.085), cross*.4+rng.nextDouble(-.035,.035));
            }
        }
        if ((pop && SNAP_FX.on()) || (!camp && WICK_FX.on() && time>=nextTick && rng.nextInt(7)==0)) {
            if (!pop) nextTick=time+rng.nextInt(110,240);
            world.playLocalSound(x,y,z,pop ? SNAP : TICK,SoundSource.BLOCKS,
                Mix.FIRE*(pop ? .082f*Mix.SNAP : .034f),(soul ? .8f : .95f)+rng.nextFloat()*.1f,false);
        }
        return camp ? BURN.on() : FIRE_MESH.on() || SMOKE_FX.on();
    }
}
