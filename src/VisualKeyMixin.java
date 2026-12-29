package net.xpotato.ambience.mixin;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.xpotato.ambience.VisualScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class VisualKeyMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void ambience$settings(long window,int key,int code,int action,int mods,CallbackInfo ci){
        if(key==297 && action==1 && (mods&7)==1 && Minecraft.getInstance().screen==null){
            Minecraft.getInstance().setScreen(new VisualScreen(null));
            ci.cancel();
        }
    }
}
