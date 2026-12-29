package net.xpotato.ambience.mixin;

import static net.xpotato.ambience.Visuals.Feature.*;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.xpotato.ambience.Wind;
import net.xpotato.ambience.FlameMesh;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(CampfireBlock.class)
abstract class SmokeMixin {
    @Inject(method="makeParticles",at=@At("HEAD"),cancellable=true)
    private static void ambience$nearSmoke(Level world,BlockPos pos,boolean signal,boolean extra,CallbackInfo ci) {
        if (signal && !extra && FlameMesh.signal(world,pos)) ci.cancel();
        if (SMOKE_FX.on() && !signal && !extra && FlameMesh.covers(world,pos)) ci.cancel();
    }
    @ModifyArgs(method="makeParticles", at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/Level;addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V"))
    private static void ambience$drift(Args args,Level world,BlockPos pos,boolean signal,boolean extra) {
        if ((signal ? SIGNAL_FX.on() : SMOKE_FX.on()) && world instanceof Wind.Receiver receiver && world.canSeeSky(new BlockPos(pos.getX(),pos.getY()+1,pos.getZ()))) {
            Wind w=receiver.ambience$wind();
            args.set(5,(Double)args.get(5)+w.dx()*.34);
            args.set(7,(Double)args.get(7)+w.dz()*.34);
        }
    }
}
