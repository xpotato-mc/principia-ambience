package net.xpotato.ambience.mixin;

import net.xpotato.ambience.IrisWind;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="net.irisshaders.iris.uniforms.CommonUniforms",remap=false)
abstract class IrisMixin {
    @Inject(method="addNonDynamicUniforms",at=@At("TAIL"),require=0,remap=false)
    private static void ambience$bind(@Coerce Object holder,@Coerce Object ids,@Coerce Object directives,
                                      @Coerce Object notifier,CallbackInfo ci) {
        if (!Boolean.getBoolean("ambience.disable.vesper")) {
            try { IrisWind.bind(holder); }
            catch (LinkageError incompatible) {
                System.err.println("Ambience Iris API mismatch: "+incompatible);
            }
        }
    }
}
