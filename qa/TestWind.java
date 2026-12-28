package qa.ambience;
import net.minecraft.class_638;
import dev.xpotato.mc.weather.WeatherGrid;
import net.xpotato.ambience.Wind;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(class_638.class)
abstract class TestWind {
    @Unique private int testAge;
    @Unique private final WeatherGrid gridQA=new WeatherGrid(42,"minecraft:overworld");
    @Inject(method="method_2941",at=@At("TAIL"))
    private void qa$probe(int x,int y,int z,CallbackInfo ci) {
        int t=testAge++;
        if (t%10!=0 || t<180 || t>=940) return;
        Wind.Receiver r=(Wind.Receiver)(Object)this;
        if (t<580) {
            var sample=gridQA.sample(x,z,t);
            r.ambience$receive((float)sample.east(),(float)sample.south());
            System.out.println("Grid sample "+sample);
        } else r.ambience$receive(t<760?6:-6,0);
    }
}
