package net.xpotato.ambience.mixin;

import static net.xpotato.ambience.Visuals.Feature.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.xpotato.ambience.FlameMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseFireBlock.class)
abstract class OpenFireMixin {
    // Keep the vanilla audio decision. The rest of animateTick only emits LARGE_SMOKE.
    @Inject(method="animateTick", at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),
        cancellable=true)
    private void ambience$smoke(BlockState state, Level world, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (SMOKE_FX.on() && FlameMesh.covers(world,pos)) ci.cancel();
    }
}
