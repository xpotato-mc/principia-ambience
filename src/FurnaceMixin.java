package net.xpotato.ambience.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.xpotato.ambience.FlameMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({FurnaceBlock.class, SmokerBlock.class, BlastFurnaceBlock.class})
abstract class FurnaceMixin {
    // Particle calls follow the sound in 1.21.1.
    @Inject(method="animateTick", at=@At(value="INVOKE", ordinal=0,
        target="Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),
        cancellable=true, require=0)
    private void ambience$flame(BlockState state, Level world, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (FlameMesh.covers(world,pos)) ci.cancel();
    }
}
