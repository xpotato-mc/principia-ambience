package net.xpotato.ambience;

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
    private static final SoundEvent BED = sound("embers");
    private static final boolean ENABLED = !Boolean.getBoolean("ambience.disableFire");
    private static long lastTick = Long.MIN_VALUE;
    private static int voices;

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
        double y = pos.getY() + (camp ? .46 : wall ? .92 : .70);
        if (wall) {
            var face = state.getValue(WallTorchBlock.FACING);
            x -= .27 * face.getStepX();
            z -= .27 * face.getStepZ();
        }
        long time = world.getGameTime();
        var rng = ThreadLocalRandom.current();
        double gust = Math.sin(time * .073) * .005;
        double sway = .008 * Math.sin(time * .31 + x * 11 + z * 7 + y * 3);
        if (camp) {
            // Only change sparks and sound. Block entity owns cooking and signal smoke.
            x += rng.nextDouble(-.21, .21);
            z += rng.nextDouble(-.21, .21);
        } else if (rng.nextInt(3) != 0) {
            world.addParticle(ParticleTypes.SMOKE, x, y+.05, z, gust+sway, .018, sway*.6);
        }
        boolean pop = camp && rng.nextInt(6)==0;
        world.addParticle(soul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
            x, y, z, gust+sway, pop ? .031 : .009, sway*.55);
        if (pop) {
            for (int i=0; i<3; i++) {
                world.addParticle(soul ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME,
                    x, y, z, rng.nextDouble(-.035,.035), rng.nextDouble(.035,.085), rng.nextDouble(-.035,.035));
            }
        }
        if (time != lastTick) { lastTick = time; voices = 0; }
        if (voices < 3 && (pop || rng.nextInt(camp ? 3 : 14)==0)) {
            voices++;
            float pitch = (soul ? .76f : .94f) + rng.nextFloat()*.14f;
            world.playLocalSound(x,y,z,pop ? SNAP : camp ? BED : TICK,
                SoundSource.BLOCKS, pop ? .62f : camp ? .44f : .105f, pitch, false);
        }
        return true;
    }
}
