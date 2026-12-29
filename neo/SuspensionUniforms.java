package net.xpotato.ambience;

import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import net.irisshaders.iris.uniforms.SystemTimeUniforms;
import org.joml.Vector4f;

final class SuspensionUniforms {
    static void bindLines(UniformHolder uniforms){
        var slots=new SuspensionUniforms();
        for(int i=0;i<8;i++){
            final int j=i;
            slots.anchor[i]=new Vector4f();
            slots.tilt[i]=new Vector4f();
            uniforms.uniform4f(UniformUpdateFrequency.PER_FRAME,"vesperAnchor"+i,()->slots.read(slots.anchor,j));
            uniforms.uniform4f(UniformUpdateFrequency.PER_FRAME,"vesperTilt"+i,()->slots.read(slots.tilt,j));
        }
    }
    private final Vector4f[] anchor=new Vector4f[8],tilt=new Vector4f[8];
    private float frame=Float.NaN;
    private Vector4f read(Vector4f[] values,int i){
        float now=SystemTimeUniforms.TIMER.getFrameTimeCounter();
        if(frame!=now){Suspension.fill(anchor,tilt);frame=now;}
        return values[i];
    }
}
