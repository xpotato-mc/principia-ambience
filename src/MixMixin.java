package net.xpotato.ambience.mixin;

import static net.xpotato.ambience.Visuals.Feature.*;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.xpotato.ambience.Mix;
import net.xpotato.ambience.Fire;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSoundInstance.class)
abstract class MixMixin {
    @Inject(method="getVolume()F",at=@At("RETURN"),cancellable=true)
    private void ambience$gain(CallbackInfoReturnable<Float> result) {
        SoundInstance sound=(SoundInstance)(Object)this;
        var id=sound.getLocation();
        if(!"minecraft".equals(id.getNamespace())) return;
        var bus=sound.getSource();
        boolean burn=Fire.ENABLED && BURN.on();
        float factor=Mix.vanilla(id.getPath(),bus==SoundSource.PLAYERS,bus==SoundSource.BLOCKS,burn);
        if(!DAMPING.on() && !Mix.appliance(id.getPath()) && !id.getPath().equals("block.fire.ambient") && !id.getPath().equals("block.campfire.crackle"))return;
        if(burn && bus==SoundSource.BLOCKS && Mix.appliance(id.getPath()) && !sound.isRelative()){
            var eye=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double dx=eye.x-sound.getX(),dy=eye.y-sound.getY(),dz=eye.z-sound.getZ();
            factor*=Mix.distance(dx*dx+dy*dy+dz*dz);
        }
        if(factor!=1) {
            result.setReturnValue(result.getReturnValueF()*factor);
            if(Boolean.getBoolean("ambience.trace")) System.out.println("Ambience gain "+id+" factor="+factor);
        }
    }
}
