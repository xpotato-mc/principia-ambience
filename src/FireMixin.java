package net.xpotato.ambience.mixin;
import net.xpotato.ambience.Fire;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({TorchBlock.class, WallTorchBlock.class, CampfireBlock.class})
abstract class FireMixin {
    @Inject(method="animateTick", at=@At("HEAD"), cancellable=true)
    private void ambience$fire(BlockState state, Level world, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (Fire.emit(state, world, pos)) ci.cancel();
    }
}
