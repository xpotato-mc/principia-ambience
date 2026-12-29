package net.xpotato.ambience.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.xpotato.ambience.FlameMesh;
import net.xpotato.ambience.Visuals.Feature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({FurnaceBlock.class, SmokerBlock.class, BlastFurnaceBlock.class})
abstract class FurnaceMixin {
    @Redirect(method="animateTick",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),
        require=0)
    private void ambience$particle(Level level, ParticleOptions effect,double px,double py,double pz,
            double vx,double vy,double vz,BlockState block,Level world,BlockPos pos,RandomSource rng) {
        if(FlameMesh.covers(world,pos) && ((effect==ParticleTypes.SMOKE && Feature.SMOKE_FX.on())
                || (effect==ParticleTypes.FLAME && Feature.FIRE_MESH.on())))return;
        level.addParticle(effect,px,py,pz,vx,vy,vz);
    }
}
