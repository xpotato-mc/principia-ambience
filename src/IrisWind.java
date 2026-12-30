package net.xpotato.ambience;

import static net.xpotato.ambience.Visuals.Feature.*;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import net.irisshaders.iris.uniforms.SystemTimeUniforms;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Loaded only via the optional Iris hook. All passes see the same frame snapshot. */
public final class IrisWind {
    private static final boolean TRACE=Boolean.getBoolean("ambience.trace");
    private static WeakReference<Object> previous=new WeakReference<>(null);
    private static Drift drift=new Drift();
    private static int lastReport=-1;
    private static boolean seen;
    private static final Vector3f FLOW=new Vector3f(), OFFSET=new Vector3f();
    private static float frame=Float.NaN;

    public static void bind(Object holder) {
        UniformHolder uniforms=(UniformHolder)holder;
        SuspensionUniforms.bindLines(uniforms);
        for(int i=0;i<4;i++){
            final int base=4*i;
            Vector4f state=new Vector4f();
            uniforms.uniform4f(UniformUpdateFrequency.PER_FRAME,"vesperHorizon"+i,()->{
                Object world=Minecraft.getInstance().level;
                if(!(world instanceof Wind.Receiver r))return state.zero();
                Horizon h=r.ambience$horizon();
                return state.set(h.value(base),h.value(base+1),h.value(base+2),h.value(base+3));
            });
        }
        uniforms.uniform3f(UniformUpdateFrequency.PER_FRAME,"vesperAmbienceWind",()->snapshot(true));
        uniforms.uniform3f(UniformUpdateFrequency.PER_FRAME,"vesperAmbienceOffset",()->snapshot(false));
        Vector4f[] insects=new Vector4f[5];
        float[] insectFrame={Float.NaN};
        for(int i=0;i<insects.length;i++)insects[i]=new Vector4f();
        for(int i=0;i<insects.length;i++){
            final int index=i;
            uniforms.uniform4f(UniformUpdateFrequency.PER_FRAME,"vesperFirefly"+i,()->{
                float now=SystemTimeUniforms.TIMER.getFrameTimeCounter();
                if(insectFrame[0]!=now){Firefly.lights(insects);insectFrame[0]=now;}
                return insects[index];
            });
        }
        Vector4f flame=new Vector4f();
        uniforms.uniform4f(UniformUpdateFrequency.PER_FRAME,"vesperAmbienceFire",()->FlameMesh.light(flame));
        if(!Boolean.getBoolean("ambience.disableHeat")) {
            Vector4f[] heat={new Vector4f(),new Vector4f(),new Vector4f(),new Vector4f()};
            float[] last={Float.NaN};
            for(int i=0;i<heat.length;i++){
                final int slot=i;
                uniforms.uniform4f(UniformUpdateFrequency.PER_FRAME,"vesperHeat"+i,()->{
                    float now=SystemTimeUniforms.TIMER.getFrameTimeCounter();
                    if(last[0]!=now){ FlameMesh.heat(heat); last[0]=now; }
                    return heat[slot];
                });
            }
        }
        if(TRACE) System.out.println("Ambience Iris: uniforms registered");
    }

    private static Vector3f snapshot(boolean velocity) {
        if(!SHADER_WIND.on())return velocity?FLOW.zero():OFFSET.zero();
        Object scene=Minecraft.getInstance().level;
        float now=SystemTimeUniforms.TIMER.getFrameTimeCounter();
        if (scene!=previous.get()) {
            previous=new WeakReference<>(scene);
            drift=new Drift(); seen=false; frame=Float.NaN;
        }
        if (frame!=now) {
            frame=now;
            Wind.Receiver input=scene instanceof Wind.Receiver r ? r : null;
            boolean active=input!=null && input.ambience$connected();
            seen|=active;
            if (seen) {
                drift.advance(now,input==null?Wind.CALM:input.ambience$wind(),active);
                FLOW.set((float)drift.east,(float)drift.south,(float)drift.weight);
                OFFSET.set((float)drift.offsetX,(float)drift.offsetZ,1f);
            } else { FLOW.zero(); OFFSET.zero(); }
            if(TRACE && lastReport!=(int)now) {
                lastReport=(int)now;
                System.out.println("Ambience Iris frame "+now+" east="+FLOW.get(0)+" south="+FLOW.get(1)+" blend="+FLOW.get(2)+" dx="+OFFSET.get(0)+" dz="+OFFSET.get(1));
            }
        }
        return velocity ? FLOW : OFFSET;
    }
}
