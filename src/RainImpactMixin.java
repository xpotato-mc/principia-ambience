package net.xpotato.ambience.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.xpotato.ambience.FlameMesh;
import net.xpotato.ambience.Visuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LevelRenderer.class)
abstract class RainImpactMixin {
    // Rain hits the campfire's partial-height collision box. Other hot surfaces keep vanilla smoke.
    @ModifyArgs(method="tickRain",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void ambience$impact(Args args){
        if(args.get(0)!=ParticleTypes.SMOKE || !FlameMesh.ACTIVE)return;
        var world=Minecraft.getInstance().level;
        if(world==null)return;
        var pos=new BlockPos((int)Math.floor((Double)args.get(1)),(int)Math.floor((Double)args.get(2)),(int)Math.floor((Double)args.get(3)));
        var state=world.getBlockState(pos);
        var block=state.getBlock();
        if((block!=Blocks.CAMPFIRE && block!=Blocks.SOUL_CAMPFIRE) || !state.getValue(CampfireBlock.LIT))return;
        boolean signal=state.getValue(CampfireBlock.SIGNAL_FIRE);
        if(!(signal?Visuals.Feature.SIGNAL_FX:Visuals.Feature.SMOKE_FX).on())return;
        args.set(0,ParticleTypes.RAIN);
        if(Boolean.getBoolean("ambience.trace"))System.out.println("Ambience rain impact "+pos+" signal="+signal);
    }
}
