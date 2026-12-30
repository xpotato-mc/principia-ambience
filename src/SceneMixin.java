package net.xpotato.ambience.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.xpotato.ambience.Scene;
import net.xpotato.ambience.Wind;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class SceneMixin implements Wind.Receiver {
    @Override public net.xpotato.ambience.Horizon ambience$horizon(){return ambience$scene.horizon;}
    @Override public void ambience$climate(float c,float h) { ambience$scene.climate(c,h); }
    @Override public void ambience$date(int day) { ambience$scene.date(day); }
    @Override public boolean ambience$connected() { return ambience$scene.filter.connected(); }
    @Override public void ambience$receive(float east,float south) { ambience$scene.filter.receive(east,south); }
    @Override public Wind ambience$wind() { return ambience$scene.flow; }
    @Unique private final Scene ambience$scene = new Scene();

    @Inject(method="animateTick", at=@At("HEAD"))
    private void ambience$sample(int cx, int cy, int cz, CallbackInfo ci) {
        ambience$scene.sample((ClientLevel)(Object)this, cx, cy, cz);
    }

    @Inject(method="playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V",
            at=@At("HEAD"), cancellable=true)
    private void ambience$replace(double px,double py,double pz,SoundEvent event,SoundSource bus,
                                  float gain,float rate,boolean delay,CallbackInfo ci) {
        if (ambience$scene.replaces(event)) ci.cancel();
    }
}
