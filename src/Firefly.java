package net.xpotato.ambience;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import org.joml.Vector4f;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** Both the full-bright sprite and its water reflection use the same interpolated orbit. */
final class Firefly extends Particle {
    private static final ArrayList<WeakReference<Firefly>> live=new ArrayList<>();
    private static final ResourceLocation CORE=ResourceLocation.fromNamespaceAndPath("ambience","block/cinder");
    private static final ResourceLocation HALO=ResourceLocation.fromNamespaceAndPath("ambience","block/haze");
    private final ClientLevel world;
    private final double px,py,pz,vx,vz;
    private final int span;
    private int ticks;
    private final Vector4f sample=new Vector4f();

    private Firefly(ClientLevel w,double ax,double ay,double az,double dx,double dz,int duration){
        super(w,ax,ay,az);
        world=w;px=ax;py=ay;pz=az;vx=dx;vz=dz;span=duration;
    }
    static void spawn(ClientLevel w,double ax,double ay,double az,double dx,double dz,int duration){
        live.removeIf(ref->{var f=ref.get();return f==null || f.world!=w || !f.isAlive();});
        if(live.size()>=5)return;
        Firefly f=new Firefly(w,ax,ay,az,dx,dz,duration);
        Minecraft.getInstance().particleEngine.add(f);
        live.add(new WeakReference<>(f));
    }
    @Override public void tick(){
        if(++ticks>=span || !Visuals.Feature.FIREFLIES.on())super.remove();
    }
    private void position(Vector4f point,Camera camera,float partial){
        var eye=camera.getPosition();
        double t=ticks+partial;
        double pulse=Math.sin(Math.PI*Math.clamp(t/span,0.,1.));
        point.set((float)(px-eye.x+t*vx),(float)(py-eye.y+t*.003+.035*Math.sin(t*.17)),
                  (float)(pz-eye.z+t*vz),(float)(pulse*pulse));
    }
    static void lights(Vector4f[] slots){
        for(var s:slots)s.zero();
        if(!Visuals.Feature.FIREFLIES.on())return;
        var game=Minecraft.getInstance();
        var camera=game.gameRenderer.getMainCamera();
        float dt=game.getTimer().getGameTimeDeltaPartialTick(false);
        int i=0;
        for(var ref:live){
            var f=ref.get();
            if(f!=null && f.world==game.level && f.isAlive()){
                f.position(slots[i++],camera,dt);
                if(i==slots.length)break;
            }
        }
        if(i>0 && Boolean.getBoolean("ambience.trace") && game.level.getGameTime()%20==0)
            System.out.println("Ambience firefly uniforms "+i+" "+slots[0]);
    }
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.TERRAIN_SHEET;}
    @Override public void render(VertexConsumer out,Camera camera,float partial){
        if(!Visuals.Feature.FIREFLIES.on())return;
        position(sample,camera,partial);
        double cx=sample.x(),cy=sample.y(),cz=sample.z();
        double h=Math.hypot(cx,cz),d=Math.hypot(h,cy);
        if(d<.05 || sample.w()<.01)return;
        double ux=h<1e-6?1:-cz/h,uz=h<1e-6?0:cx/h;
        var atlas=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        for(int ring=0;ring<2;ring++){
            var sprite=atlas.apply(ring==0?CORE:HALO);
            double radius=(ring==0?.029:.113)*(.72+.28*sample.w());
            int opacity=(int)((ring==0?255:93)*sample.w());
            for(int j=0;j<4;j++){
                int side=j==0||j==3?-1:1,up=j<2?-1:1;
                out.addVertex((float)(cx+radius*(side*ux-up*uz*cy/d)),(float)(cy+radius*up*h/d),
                              (float)(cz+radius*(side*uz+up*ux*cy/d)))
                    .setUv(side<0?sprite.getU0():sprite.getU1(),up<0?sprite.getV1():sprite.getV0())
                    .setColor(203,255,68,opacity).setLight(0xf000f0);
            }
        }
    }
}
