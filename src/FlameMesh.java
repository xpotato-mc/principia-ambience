package net.xpotato.ambience;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import org.joml.Vector4f;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** A stationary particle batches all ribbons of one source in the existing terrain pass. */
public final class FlameMesh extends Particle {
    static final boolean ACTIVE=Fire.ENABLED && !Boolean.getBoolean("ambience.disableFlames");
    private static final ResourceLocation WARM=texture("amber"), COOL=texture("azure");
    private static final ResourceLocation WICK=texture("wick"), SOUL_WICK=texture("soul_wick");
    private static final ResourceLocation HAZE=texture("haze"), CINDER=texture("cinder");
    private static final ResourceLocation HEARTH=texture("hearth");
    private static final ResourceLocation COAL=texture("charcoal"), BLUE_COAL=texture("soul_charcoal");
    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("ambience","block/"+name);
    }

    private static WeakReference<Level> lastWorld=new WeakReference<>(null);
    private static BlockPos burst;
    private static WeakReference<Sources> current=new WeakReference<>(null);
    public static boolean covers(Level w,BlockPos p) {
        Sources group=current.get();
        FlameMesh f=group==null?null:group.live.get(p);
        return f!=null && f.world==w && f.isAlive() && f.lease>0;
    }

    // Camera-relative coordinates avoid losing precision near the world border.
    // Use the nearest campfire only, with priority for a nearby active burst.
    static Vector4f light(Vector4f output) {
        output.zero();
        Sources group=current.get();
        var game=Minecraft.getInstance();
        ClientLevel w=game.level;
        if(group==null || w==null) return output;
        var eye=game.gameRenderer.getMainCamera().getPosition();
        double now=w.getGameTime()+game.getTimer().getGameTimeDeltaPartialTick(false);
        double best=100;
        for(FlameMesh f:group.live.values()) {
            if(f.world!=w || f.type!=CAMP || f.lease<=0 || !f.isAlive()) continue;
            double dx=f.baseX-eye.x, dy=f.pos.getY()+.5-eye.y, dz=f.baseZ-eye.z;
            double sq=dx*dx+dy*dy+dz*dz;
            double pop=f.pos.equals(burst) && lastWorld.get()==w ? FlameMotion.pulse(now-at):0;
            double score=sq-pop*100;
            if(sq>=100 || score>=best) continue;
            best=score;
            double intensity=1+.33*(FlameMotion.height(now,f.seed)-1)+.095*pop;
            output.set((float)dx,(float)dy,(float)dz,(float)(intensity*FlameMotion.fade(sq)));
        }
        return output;
    }
    // w is the horizontal radius in blocks. Compress the heated region below a ceiling.
    static void heat(Vector4f[] slots) {
        for(var v:slots)v.zero();
        var group=current.get();
        var game=Minecraft.getInstance();
        if(group==null || game.level==null)return;
        var eye=game.gameRenderer.getMainCamera().getPosition();
        for(var f:group.live.values()){
            if(f.type==FOOD || f.type==BLAST || f.world!=game.level || f.lease<=0 || !f.isAlive())continue;
            double r=switch(f.type){case CAMP->f.low?.21:.39;case TORCH_KIND->f.low?.052:.136;case OVEN->.145;default->.32;};
            double h=switch(f.type){case CAMP->f.low?.49:1.04;case TORCH_KIND->f.low?.11:.405;case OVEN->.245;default->.85;};
            float x=(float)(f.baseX-eye.x+f.air.dx()*h*.68),y=(float)(f.baseY-eye.y+h),z=(float)(f.baseZ-eye.z+f.air.dz()*h*.68);
            if(f.type==OVEN) {
                var face=f.state.getValue(AbstractFurnaceBlock.FACING);
                x+=.09f*face.getStepX(); z+=.09f*face.getStepZ();
            }
            float d=x*x+y*y+z*z;
            if(d>81 || d<.04)continue;
            for(int i=0;i<slots.length;i++) {
                var v=slots[i];
                if(v.w!=0 && (v.lengthSquared()-v.w*v.w)<=d) continue;
                for(int j=slots.length-1;j>i;j--)slots[j].set(slots[j-1]);
                v.set(x,y,z,(float)r);
                break;
            }
        }
    }
    // Registered by the block entity, independently of the 10-block flame scan.
    private static final HashMap<BlockPos,WeakReference<Signal>> signals=new HashMap<>();
    public static boolean signal(Level level,BlockPos p) {
        if(!ACTIVE || !(level instanceof ClientLevel w) || Boolean.getBoolean("ambience.vanillaSignal")) return false;
        var previous=signals.get(p);
        Signal old=previous==null?null:previous.get();
        if(old!=null && old.world==w && old.isAlive())return true;
        signals.values().removeIf(ref->{Signal s=ref.get();return s==null || s.world!=w || !s.isAlive();});
        if(signals.size()>=64)return false;
        BlockPos key=new BlockPos(p.getX(),p.getY(),p.getZ());
        Signal s=new Signal(w,key);
        signals.put(key,new WeakReference<>(s));
        Minecraft.getInstance().particleEngine.add(s);
        return true;
    }
    private static final class Signal extends Particle {
        final ClientLevel world;
        final BlockPos pos;
        final double seed;
        int ticks, ceiling=28;
        double east,south;
        Signal(ClientLevel w,BlockPos p){
            super(w,p.getX()+.5,p.getY()+8,p.getZ()+.5);
            world=w;pos=p;seed=(p.hashCode()&1023)*.17;
        }
        @Override public ParticleRenderType getRenderType(){return ParticleRenderType.TERRAIN_SHEET;}
        @Override public void tick(){
            if(!world.hasChunkAt(pos.getX(),pos.getZ())){super.remove();return;}
            var state=world.getBlockState(pos);
            if(kind(state)!=CAMP || !state.getValue(CampfireBlock.SIGNAL_FIRE)){super.remove();return;}
            if(ticks++%10==0){
                ceiling=1;
                while(ceiling<28 && world.getBlockState(new BlockPos(pos.getX(),pos.getY()+ceiling,pos.getZ())).isAir())ceiling++;
            }
            Wind wind=ceiling>=28 && (Object)world instanceof Wind.Receiver r?r.ambience$wind():Wind.CALM;
            east+=(wind.dx()-east)*.035;south+=(wind.dz()-south)*.035;
        }
        @Override public void render(VertexConsumer out,Camera camera,float partial){
            var eye=camera.getPosition();
            double dx=pos.getX()+.5-eye.x,dy=pos.getY()-eye.y,dz=pos.getZ()+.5-eye.z;
            double yaw=Math.atan2(-dx,-dz),ux=Math.cos(yaw),uz=-Math.sin(yaw);
            var sprite=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(HAZE);
            double age=ticks+partial;
            for(int i=0;i<52;i++){
                double born=Math.floor((age-i*4)/208)*208+i*4;
                if(born<0)continue;
                double a=(age-born)/208,q=seed+born*.069;
                double h=Plume.height(a), w=Plume.width(a)*(1+.19*Math.sin(q*3));
                double length=w*(1.12+.19*Math.cos(q));
                if(h+Math.hypot(w,length)>ceiling)continue;
                double bend=Plume.bend(h);
                double cx=dx+east*bend+w*(.46*Math.sin(q)+.27*Math.sin(4.7*q+a*4));
                double cz=dz+south*bend+w*(.46*Math.cos(.87*q)+.25*Math.cos(3.4*q+a*5));
                int alpha=(int)(Plume.strength(a)*(176+23*Math.sin(q*4)));
                int shade=(int)(116+39*a+17*Math.cos(q*2));
                double angle=.63*Math.sin(q*3+a*6);
                double cs=Math.cos(angle),sn=Math.sin(angle);
                for(int j=0;j<4;j++){
                    int sign=j==0||j==3?-1:1;
                    double tside=j<2?-length:length;
                    double dh=tside*cs+sign*w*sn;
                    double lateral=sign*w*cs-tside*sn;
                    out.addVertex((float)(cx+lateral*ux+east*dh),(float)(dy+h+dh),(float)(cz+lateral*uz+south*dh))
                      .setUv(sign<0?sprite.getU0():sprite.getU1(),j<2?sprite.getV1():sprite.getV0())
                      .setColor(shade+4,shade+2,shade,alpha).setLight(0xf000f0);
                }
            }
        }
    }
    private static long at;
    static void flash(Level w, BlockPos p, long time) {
        lastWorld=new WeakReference<>(w);
        burst=new BlockPos(p.getX(),p.getY(),p.getZ());
        at=time;
    }
    private static final int TORCH_KIND=1, CAMP=2, OPEN=3, OVEN=4, FOOD=5, BLAST=6;
    private static int kind(BlockState s) {
        var b=s.getBlock();
        if (b==Blocks.TORCH || b==Blocks.WALL_TORCH || b==Blocks.SOUL_TORCH || b==Blocks.SOUL_WALL_TORCH) return TORCH_KIND;
        if (b==Blocks.CAMPFIRE || b==Blocks.SOUL_CAMPFIRE) return s.getValue(CampfireBlock.LIT)?CAMP:0;
        if (b==Blocks.FIRE || b==Blocks.SOUL_FIRE) return OPEN;
        if (b==Blocks.SMOKER && s.getValue(AbstractFurnaceBlock.LIT)) return FOOD;
        if (b==Blocks.BLAST_FURNACE && s.getValue(AbstractFurnaceBlock.LIT)) return BLAST;
        if (b==Blocks.FURNACE && s.getValue(AbstractFurnaceBlock.LIT)) return OVEN;
        return 0;
    }
    static final class Sources {
        private final HashMap<BlockPos,FlameMesh> live=new HashMap<>();
        private final BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos();
        private int slice;
        void sample(ClientLevel w,int cx,int cy,int cz) {
            if(current.get()!=this) current=new WeakReference<>(this);
            live.values().removeIf(f->!f.isAlive() || --f.lease<=0 || ++f.silent>10);
            // One fifth of the sphere per tick. Never request an unloaded column.
            for(int i=-10+slice;i<=10;i+=5) for(int k=-10;k<=10;k++) {
                int r=100-i*i-k*k;
                if (r<0 || !w.hasChunkAt(cx+i,cz+k)) continue;
                int reach=(int)Math.sqrt(r);
                for(int j=-reach;j<=reach;j++) {
                    cursor.set(cx+i,cy+j,cz+k);
                    var s=w.getBlockState(cursor);
                    if (s.isAir() || kind(s)==0) continue;
                    FlameMesh f=live.get(cursor);
                    if(f!=null) { f.lease=15; continue; }
                    if(live.size()>=96) continue;
                    var p=new BlockPos(cx+i,cy+j,cz+k);
                    f=new FlameMesh(w,p,s);
                    live.put(p,f);
                    Minecraft.getInstance().particleEngine.add(f);
                }
            }
            slice=(slice+1)%5;
        }
    }
    private final ClientLevel world;
    private final BlockPos pos;
    private final BlockState state;
    private final int type;
    private final boolean soul;
    private final SmokeRules.Mode setting;
    private SmokeRules.Mode smoke=SmokeRules.Mode.NONE;
    private final BlockPos below;
    private final double baseX,baseY,baseZ,seed;
    private int lease=15,silent,ageTicks;
    private Wind air=Wind.CALM;
    private boolean exposed,low;
    private final boolean wall;
    private final BlockPos above;
    private FlameMesh(ClientLevel w,BlockPos p,BlockState s) {
        super(w,p.getX()+.5,p.getY()+.5,p.getZ()+.5);
        world=w;pos=p;state=s;type=kind(s);
        below=new BlockPos(p.getX(),p.getY()-1,p.getZ());
        setting=SmokeRules.setting(type==CAMP?"campfire":type==OVEN?"furnace":type==FOOD?"smoker":type==BLAST?"blast_furnace":"torch",
                w.dimension().location().toString(),p.getX(),p.getY(),p.getZ());
        above=new BlockPos(p.getX(),p.getY()+1,p.getZ());
        var b=s.getBlock();
        wall=b==Blocks.WALL_TORCH || b==Blocks.SOUL_WALL_TORCH;
        low=!w.getBlockState(above).isAir();
        soul=b==Blocks.SOUL_FIRE || b==Blocks.SOUL_CAMPFIRE || b==Blocks.SOUL_TORCH || b==Blocks.SOUL_WALL_TORCH;
        double px=p.getX()+.5,pz=p.getZ()+.5;
        double py=p.getY()+switch(type){case TORCH_KIND->.625-FlameMotion.OVERLAP;case CAMP->.124;case OVEN->.043;case FOOD->1.02;case BLAST->.32;default->.02;};
        if (wall) {
            var facing=s.getValue(WallTorchBlock.FACING);
            px-=FlameMotion.WALL_INSET*facing.getStepX();
            pz-=FlameMotion.WALL_INSET*facing.getStepZ();
            py=p.getY()+FlameMotion.WALL_TOP-FlameMotion.OVERLAP;
        } else if(type==OVEN || type==BLAST) {
            var facing=s.getValue(AbstractFurnaceBlock.FACING);
            px+=.502*facing.getStepX();pz+=.502*facing.getStepZ();
        }
        baseX=px;baseY=py;baseZ=pz;seed=(p.hashCode()*7919 & 65535)*.001;
        if(Boolean.getBoolean("ambience.trace")) System.out.println("Ambience flame "+b+" "+p);
    }
    @Override public void tick() {
        silent=0;
        if(lease<=0 || !world.hasChunkAt(pos.getX(),pos.getZ()) || world.getBlockState(pos)!=state) {
            super.remove();return;
        }
        if(ageTicks%5==0) low=!world.getBlockState(above).isAir();
        if(ageTicks++%10==0) {
            exposed=world.canSeeSky(above);
            if(type!=OPEN) smoke=SmokeRules.choose(setting,soul,exposed && world.isRainingAt(above),
                    world.getBlockState(below).getBlock()==Blocks.COAL_BLOCK,switch(type){
                        case OVEN->SmokeRules.Mode.VIOLET;
                        case FOOD,CAMP->SmokeRules.Mode.WHITE;
                        case BLAST->SmokeRules.Mode.GRAY;
                        default->SmokeRules.Mode.NONE;
                    });
        }
        air=exposed && (Object)world instanceof Wind.Receiver r?r.ambience$wind():Wind.CALM;
    }
    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.TERRAIN_SHEET; }
    @Override public void render(VertexConsumer out, Camera camera, float partial) {
        var eye=camera.getPosition();
        double px=baseX-eye.x, py=baseY-eye.y, pz=baseZ-eye.z;
        double sq=px*px+py*py+pz*pz;
        double fade=FlameMotion.fade(sq);
        if(fade<=0 || lease<=0) return;
        double t=world.getGameTime()+partial;
        if(type==OVEN || type==FOOD || type==BLAST) {
            flue(out,t,px,py,pz,fade);
            if(type!=OVEN)return;
        }
        double flash=type==CAMP && pos.equals(burst) && lastWorld.get()==world ? FlameMotion.pulse(t-at):0;
        boolean torch=type==TORCH_KIND, oven=type==OVEN;
        // Cover only the lit mouth while the close-range flames are active.
        if(oven) {
            var face=state.getValue(AbstractFurnaceBlock.FACING);
            double dx=face.getStepX(), dz=face.getStepZ();
            if(px*dx+pz*dz>=0) return;
            var hearth=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(HEARTH);
            float x=(float)(px-.001*dx), z=(float)(pz-.001*dz);
            float u=(float)(.3125*dz), v=(float)(-.3125*dx);
            float floor=(float)(pos.getY()-eye.y), ceiling=floor+.3125f;
            int glow=(int)(fade*255);
            vertex(out,x-u,floor,z-v,hearth.getU0(),hearth.getV1(),glow);
            vertex(out,x+u,floor,z+v,hearth.getU1(),hearth.getV1(),glow);
            vertex(out,x+u,ceiling,z+v,hearth.getU1(),hearth.getV0(),glow);
            vertex(out,x-u,ceiling,z-v,hearth.getU0(),hearth.getV0(),glow);
        }
        if(type==CAMP && py<0) {
            var bed=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(soul?BLUE_COAL:COAL);
            float l=(float)px-.25f, r=(float)px+.25f, near=(float)pz+.25f, far=(float)pz-.25f;
            float floor=(float)py+.014f;
            int glow=(int)(fade*255);
            vertex(out,l,floor,near,bed.getU0(),bed.getV1(),glow);
            vertex(out,r,floor,near,bed.getU1(),bed.getV1(),glow);
            vertex(out,r,floor,far,bed.getU1(),bed.getV0(),glow);
            vertex(out,l,floor,far,bed.getU0(),bed.getV0(),glow);
        }
        boolean camp=type==CAMP;
        int count=oven?3:torch?1:camp?5:7;
        int steps=sq<25?12:5;
        var sprite=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(torch?(soul?SOUL_WICK:WICK):(soul?COOL:WARM));
        float left=sprite.getU0(), right=sprite.getU1(), bottom=sprite.getV1(), top=sprite.getV0();
        double yaw=Math.atan2(-px,-pz);
        double windX=.72*air.dx(),windZ=.72*air.dz();
        // Draw the more distant plumes first. Keep the cross sections parallel
        // so the depth buffer cannot slice one flame diagonally through another.
        double rightX=Math.cos(yaw), rightZ=-Math.sin(yaw);
        if(type!=OPEN && !oven) debris(out,t,px,py,pz,rightX,rightZ,fade,false);
        for(int order=0;order<count;order++) {
            int n=camp ? switch(order){case 0->3;case 1->1;case 2->0;case 3->2;default->4;} : count==7 ? switch(order){case 0->5;case 1->2;case 2->4;case 3->0;case 4->1;case 5->6;default->3;} : order;
            double strength=fade*(n<3 || torch?1:Math.min(1,Math.max(0,(49-sq)/20)));
            if(strength<=0) continue;
            double q=seed+n*2.4;
            double life=camp && n!=0 ? FlameMotion.tongue(t,q)
                    : oven ? .47+.53*FlameMotion.tongue(t*1.32,q) : 1;
            strength*=life;
            if(strength<.004) continue;
            double depth=camp ? (order-2)*.068 : count==7 ? (order-3)*.057 : 0;
            double across=n==0?0:camp?(n%2==0?1:-1)*(n<=2?.129:.066):.175*Math.sin(n*2.4);
            double rx=px+across*rightX-depth*rightZ, rz=pz+across*rightZ+depth*rightX;
            double ux=rightX, uz=rightZ;
            if(oven) {
                var face=state.getValue(AbstractFurnaceBlock.FACING);
                ux=face.getStepZ();uz=-face.getStepX();
                rx=px+(n-1)*.155*ux;rz=pz+(n-1)*.155*uz;
            }
            double tall=oven?.168+.093*life:n==0?.85:.595+.15*Math.sin(q*3);
            if(camp) tall=FlameMotion.campHeight(t,q,n==0,life,low);
            double height=torch?FlameMotion.torchHeight(t,q,low && wall):tall*FlameMotion.height(t,q)*(1+.052*flash);
            if(torch && low) height=Math.min(height,wall?.204:.36);
            double half=oven?.164:torch?(low?.103:.141):camp?(n==0?.382:.13+.082*life):n==0?.275:.169;
            double phase=.105*t+q*11;
            double rate=oven?1.38:torch?1.13:1;
            double curlScale=oven?.47:torch?.76:camp?.85:.66;
            boolean flip=(n&1)!=0;
            float u0=flip?right:left, u1=flip?left:right;
            float ax=0,ay=0,az=0,bx=0,bz=0,v=bottom;
            int alpha=(int)(strength*(torch?251:camp && n==0?242:188+24*flash));
            for(int j=0;j<=steps;j++) {
                double h=(double)j/steps;
                double side=height*(FlameMotion.bend(h,phase,0)*.56
                        +curlScale*FlameMotion.curl(h,t*rate,q));
                double rise=height*h;
                double cx=rx+side*ux+height*h*h*windX;
                double cz=rz+side*uz+height*h*h*windZ;
                if(type==CAMP) {
                    // From above, keep the hot base visible between the logs.
                    double lean=Math.min(1, Math.max(0, -py/Math.sqrt(Math.max(.0001,sq))-.5));
                    cx+=rightZ*lean*rise*.52;
                    cz-=rightX*lean*rise*.52;
                }
                double width=half*(torch?1-.12*h*h:1-.47*h*h)
                        *FlameMotion.spread(h,t*rate,q);
                float lx=(float)(cx-width*ux),lz=(float)(cz-width*uz);
                float hx=(float)(cx+width*ux),hz=(float)(cz+width*uz);
                float vy=(float)(py+height*h),uv=(float)(bottom+(top-bottom)*h);
                if(j>0) {
                    vertex(out,ax,ay,az,u0,v,alpha);
                    vertex(out,bx,ay,bz,u1,v,alpha);
                    vertex(out,hx,vy,hz,u1,uv,alpha);
                    vertex(out,lx,vy,lz,u0,uv,alpha);
                }
                ax=lx;az=lz;bx=hx;bz=hz;ay=vy;v=uv;
            }
        }
        if(type!=OPEN) debris(out,t,px,py,pz,rightX,rightZ,fade,true);
    }

    private void flue(VertexConsumer out,double t,double x,double y,double z,double fade) {
        boolean food=type==FOOD, blast=type==BLAST;
        if(smoke==SmokeRules.Mode.NONE || food && low)return;
        double yaw=Math.atan2(-x,-z),ux=Math.cos(yaw),uz=-Math.sin(yaw);
        var face=state.getValue(AbstractFurnaceBlock.FACING);
        double fx=face.getStepX(),fz=face.getStepZ();
        var sprite=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(HAZE);
        int count=food?11:10;
        double span=food?57:blast?39:46;
        for(int i=0;i<count;i++){
            double clock=t+seed*13+i*span/count;
            double a=clock/span-Math.floor(clock/span);
            double q=seed+3.73*Math.floor(clock/span)+i*2.4;
            double rise=a*(1.22-.22*a);
            double h=(food?.04:blast?.03:.15)+rise*(food?1.72:blast?1.30:1.68);
            double push=food?0:.05+.17*(1-Math.exp(-a*7));
            double side=(.055+.12*a)*Math.sin(q+3*a)+.05*Math.sin(2*q);
            double drift=Plume.bend(h)*3;
            double ex=air.dx()*drift,ez=air.dz()*drift;
            if(!food && baseY-pos.getY()+h<1){
                double into=Math.min(0,ex*fx+ez*fz);
                ex-=fx*into;ez-=fz*into;
            }
            double cx=x+fx*push+fz*side+ex,cz=z+fz*push-fx*side+ez;
            double width=(food?.117:.086)*(1+1.7*a),length=width*1.46;
            int alpha=(int)(fade*Math.min(1,a*9)*(1-a*a)*(food?126:blast?158:118));
            if(alpha<27)continue;
            double violet=a*(.73+.23*Math.sin(q+a*3));
            int r=220,g=219,b=218;
            if(smoke==SmokeRules.Mode.VIOLET){r-=(int)(65*violet);g-=(int)(85*violet);b-=(int)(8*violet);}
            if(smoke==SmokeRules.Mode.GRAY){r=132;g=128;b=125;}
            if(smoke==SmokeRules.Mode.BLACK){r=36;g=33;b=32;}
            for(int j=0;j<4;j++){
                int sign=j==0||j==3?-1:1;
                double dy=j<2?-length:length;
                out.addVertex((float)(cx+sign*ux*width),(float)(y+h+dy),(float)(cz+sign*uz*width))
                   .setUv(sign<0?sprite.getU0():sprite.getU1(),j<2?sprite.getV1():sprite.getV0())
                   .setColor(r,g,b,alpha).setLight(0xf000f0);
            }
        }
    }
    // Reuse the terrain batch. Each trail has a fixed start and fades before reappearing.
    private void debris(VertexConsumer out,double t,double x,double y,double z,double ux,double uz,double fade,boolean spark) {
        boolean camp=type==CAMP, oven=type==OVEN;
        if(low && !oven && !camp) return;
        if(!spark && (smoke==SmokeRules.Mode.NONE || (camp && state.getValue(CampfireBlock.SIGNAL_FIRE)))) return;
        boolean soot=smoke==SmokeRules.Mode.BLACK;
        if(oven) {
            var face=state.getValue(AbstractFurnaceBlock.FACING);
            x+=face.getStepX()*.027;z+=face.getStepZ()*.027;
        }
        boolean pop=camp && pos.equals(burst) && lastWorld.get()==world && t>=at && t-at<22;
        int total=spark?(camp?(pop?7:3):1):(camp?7:3);
        var sprite=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(spark?CINDER:HAZE);
        for(int i=0;i<total;i++){
            boolean flash=spark && i>=3;
            double k=seed*17+i*8.31;
            double period=spark?(camp?39:oven?123:186)+9*Math.sin(k):camp?52:oven?81:54;
            double clock=t+k*23;
            double cycle=Math.floor(clock/period);
            double age=flash?t-at-(i-3)*.85:clock-cycle*period;
            double q=k+(flash?at:cycle)*3.71;
            double duration=spark?(camp?17:9)+3*Math.sin(q):(camp?50:oven?19:30);
            double a=age/duration;
            if(a<=0 || a>=1) continue;
            double rise=FlameMotion.rise(a,spark);
            double base=camp?(spark?.28:.46):oven?(spark?.045:.17):(spark?.16:.255);
            double travel=camp?(spark?1.10+.35*Math.cos(q):1.54):oven?(spark?.18:.43):(spark?.40:.61);
            double h=base+travel*rise;
            double side=(camp?.16:oven?.15:.034)*Math.sin(q)+(camp?.11:.045)*a*Math.sin(q+4*a);
            double drift=(.24+1.45*a)*h;
            double tx=oven?state.getValue(AbstractFurnaceBlock.FACING).getStepZ():Math.cos(k);
            double tz=oven?-state.getValue(AbstractFurnaceBlock.FACING).getStepX():Math.sin(k);
            double cx=x+side*tx+air.dx()*drift,cz=z+side*tz+air.dz()*drift;
            double width=spark?(camp?.011:.006)*(1-.44*a):(camp?.15:oven?.055:.049)*(1+1.5*a);
            double length=spark?width*(2.7-1.4*a):width*1.24;
            double fadeOut=low && !oven?Math.min(1,Math.max(0,(pos.getY()+1-baseY-h-length)*8)):1;
            int alpha=(int)(fade*fadeOut*FlameMotion.envelope(a,spark)*(spark?255:soot?185:camp?116:91));
            if(alpha<27)continue;
            int r=spark?(soul?95:255):soot?36:202, g=spark?(soul?211:(int)(210-124*a)):soot?33:202, b=spark?(soul?255:51):soot?32:201;
            if(!spark && smoke==SmokeRules.Mode.GRAY){r=132;g=128;b=125;}
            if(!spark && smoke==SmokeRules.Mode.VIOLET){r=185;g=179;b=207;}
            for(int j=0;j<4;j++){
                int sign=j==0 || j==3?-1:1;
                double dy=j<2?-length:length;
                out.addVertex((float)(cx+sign*ux*width+(spark?dy*air.dx():0)),(float)(y+h+dy),(float)(cz+sign*uz*width+(spark?dy*air.dz():0)))
                    .setUv(sign<0?sprite.getU0():sprite.getU1(),j<2?sprite.getV1():sprite.getV0())
                    .setColor(r,g,b,Math.min(255,alpha)).setLight(0xf000f0);
            }
        }
    }
    private static void vertex(VertexConsumer out,float px,float py,float pz,float u,float v,int alpha) {
        out.addVertex(px,py,pz).setUv(u,v).setColor(255,255,255,alpha).setLight(0xf000f0);
    }
}
