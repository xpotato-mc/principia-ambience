package net.xpotato.ambience;

import static net.xpotato.ambience.Visuals.Feature.*;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** A stationary particle batches the meshes of one source in the existing terrain pass. */
public final class FlameMesh extends Particle {
    private static final boolean TRACE=Boolean.getBoolean("ambience.trace");
    public static final boolean ACTIVE=Fire.ENABLED && !Boolean.getBoolean("ambience.disableFlames");
    private static final ResourceLocation WARM=texture("amber"), COOL=texture("azure");
    private static final ResourceLocation WICK=texture("wick"), SOUL_WICK=texture("soul_wick");
    private static final ResourceLocation HAZE=texture("haze"), CINDER=texture("cinder");
    private static final ResourceLocation HEARTH=texture("hearth");
    private static final ResourceLocation COAL=texture("charcoal"), BLUE_COAL=texture("soul_charcoal");
    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("ambience","block/"+name);
    }

    private final Skin skin=new Skin();
    private long burstAt=-1000000,nextBurst;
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
        if(!LIGHT.on()) return output;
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
            double pop=FlameMotion.pulse(now-f.burstAt);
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
        if(!HEAT.on())return;
        var group=current.get();
        var game=Minecraft.getInstance();
        if(group==null || game.level==null)return;
        var eye=game.gameRenderer.getMainCamera().getPosition();
        for(var f:group.live.values()){
            if(f.type==FOOD || f.type==BLAST || f.world!=game.level || f.lease<=0 || !f.isAlive())continue;
            double r=switch(f.type){case CAMP->f.low?.21:.39;case TORCH_KIND->f.low?.052:.136;case OVEN->.145;default->.32;};
            double h=switch(f.type){case CAMP->f.low?.49:1.04;case TORCH_KIND->f.low?.11:.405;case OVEN->.245;default->.85;};
            float x=(float)(f.baseX-eye.x+f.air.dx()*h*.68),y=(float)(f.baseY-eye.y+h),z=(float)(f.baseZ-eye.z+f.air.dz()*h*.68);
            if(f.attachments!=0){
                int face=Integer.numberOfTrailingZeros(f.attachments);
                x+=.38f*FireFaces.DX[face];z+=.38f*FireFaces.DZ[face];
                y=(float)(f.pos.getY()-eye.y+(face==4?.82:.70));r=.19;
            }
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
    // Signal lifetime is independent of the configurable flame radius.
    private static final HashMap<BlockPos,WeakReference<Signal>> signals=new HashMap<>();
    public static boolean signal(Level level,BlockPos p) {
        if(!SIGNAL_FX.on() || !ACTIVE || !(level instanceof ClientLevel w) || Boolean.getBoolean("ambience.vanillaSignal")) return false;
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
    private static Wind smokeWind(ClientLevel world){
        if((Object)world instanceof Wind.Receiver r && r.ambience$connected())return r.ambience$wind();
        return Plume.breeze(world.getGameTime());
    }
    private static final class Signal extends Particle {
        private final Skin skin=new Skin();
        final ClientLevel world;
        final BlockPos pos;
        final double seed;
        int ticks, ceiling=28,reported=-1;
        double east,south;
        Signal(ClientLevel w,BlockPos p){
            super(w,p.getX()+.5,p.getY()+8,p.getZ()+.5);
            // The particle represents the entire plume, including the root and maximum wind drift.
            setBoundingBox(new AABB(p.getX()-22,p.getY()-1,p.getZ()-22,p.getX()+23,p.getY()+30,p.getZ()+23));
            world=w;pos=p;seed=(p.hashCode()&1023)*.17;
        }
        @Override public ParticleRenderType getRenderType(){return ParticleRenderType.TERRAIN_SHEET;}
        @Override public void tick(){
            if(!SIGNAL_FX.on() || !world.hasChunkAt(pos.getX(),pos.getZ())){super.remove();return;}
            var state=world.getBlockState(pos);
            if(kind(state)!=CAMP || !state.getValue(CampfireBlock.SIGNAL_FIRE)){super.remove();return;}
            if(ticks++%10==0){
                ceiling=1;
                while(ceiling<28 && world.getBlockState(new BlockPos(pos.getX(),pos.getY()+ceiling,pos.getZ())).isAir())ceiling++;
            }
            Wind wind=ceiling>=28?smokeWind(world):Wind.CALM;
            if(ticks==1){east=wind.dx();south=wind.dz();}
            east+=(wind.dx()-east)*.035;south+=(wind.dz()-south)*.035;
        }
        @Override public void render(VertexConsumer out,Camera camera,float partial){
            var eye=camera.getPosition();
            double dx=pos.getX()+.5-eye.x,dy=pos.getY()-eye.y,dz=pos.getZ()+.5-eye.z;
            double fade=Visuals.fade(dx*dx+dz*dz,Visuals.signal);
            if(!SIGNAL_FX.on() || fade<=0)return;
            var sprite=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(HAZE);
            double age=ticks+partial;
            if(TRACE && reported!=ticks && ticks%20==0){
                reported=ticks;
                System.out.println("Ambience signal render "+pos+" offset="+dx+","+dy+","+dz+" tick="+ticks+" drift="+east+","+south);
            }
            column(skin,out,dx,dy,dz,east,south,seed,age,fade,ceiling,Math.min(1,age/208),
                    SIGNAL,SmokeRules.Mode.WHITE,0,0,sprite.getU0(),sprite.getU1(),sprite.getV1(),sprite.getV0());
        }
    }
    static boolean tryBurst(Level w,BlockPos p,long time,java.util.concurrent.ThreadLocalRandom rng) {
        var group=current.get();
        FlameMesh f=group==null?null:group.live.get(p);
        if(f==null || f.world!=w || f.type!=CAMP || time<f.nextBurst || rng.nextInt(4)!=0)return false;
        f.nextBurst=time+rng.nextInt(230,540);
        f.burstAt=time;
        return true;
    }
    private static final int SIGNAL=7;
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
        private int slice,section;
        private static int dist(BlockPos p,int x,int y,int z){
            int i=p.getX()-x,j=p.getY()-y,k=p.getZ()-z;
            if(Math.abs(i)>64||Math.abs(j)>64||Math.abs(k)>64)return Integer.MAX_VALUE;
            return i*i+j*j+k*k;
        }
        private void add(ClientLevel w,BlockState state,int x,int y,int z,int cx,int cy,int cz){
            cursor.set(x,y,z);
            if(live.containsKey(cursor))return;
            if(live.size()>=96){
                int max=dist(cursor,cx,cy,cz);
                FlameMesh far=null;
                for(var f:live.values()){
                    int d=dist(f.pos,cx,cy,cz);
                    if(d>max){max=d;far=f;}
                }
                if(far==null)return;
                far.lease=0;live.remove(far.pos);
            }
            var p=new BlockPos(x,y,z);
            var mesh=new FlameMesh(w,p,state);
            live.put(p,mesh);
            Minecraft.getInstance().particleEngine.add(mesh);
        }
        void sample(ClientLevel w,int cx,int cy,int cz) {
            if(current.get()!=this) current=new WeakReference<>(this);
            int radius=Visuals.flames+2,limit=radius*radius;
            live.values().removeIf(f->{
                if(!f.isAlive() || ++f.silent>10 || dist(f.pos,cx,cy,cz)>limit){
                    f.lease=0;return true;
                }
                return false;
            });
            // Recheck the immediate neighbourhood every five ticks, even in dense builds.
            for(int i=-10+slice;i<=10;i+=5) for(int k=-10;k<=10;k++) {
                int r=100-i*i-k*k;
                if(r<0 || !w.hasChunkAt(cx+i,cz+k))continue;
                int reach=(int)Math.sqrt(r);
                for(int j=-reach;j<=reach;j++){
                    cursor.set(cx+i,cy+j,cz+k);
                    var state=w.getBlockState(cursor);
                    if(!state.isAir() && kind(state)!=0)add(w,state,cx+i,cy+j,cz+k,cx,cy,cz);
                }
            }
            slice=(slice+1)%5;
            if(radius<=10)return;
            // Skip whole sections via their palette. Never load a chunk for visuals.
            int ax=(cx-radius)>>4,az=(cz-radius)>>4,ay=(cy-radius)>>4;
            int nx=((cx+radius)>>4)-ax+1,nz=((cz+radius)>>4)-az+1,ny=((cy+radius)>>4)-ay+1;
            int count=nx*ny*nz;
            for(int n=0;n<Math.min(24,count);n++){
                int idx=section%count;section=idx+1;
                int bx=ax+idx%nx,bz=az+(idx/nx)%nz,by=ay+idx/(nx*nz);
                var chunk=w.getChunkSource().getChunkNow(bx,bz);
                if(chunk==null)continue;
                var sections=chunk.getSections();
                int index=w.getSectionIndexFromSectionY(by);
                if(index<0 || index>=sections.length)continue;
                var part=sections[index];
                if(!part.maybeHas(st->kind(st)!=0))continue;
                for(int j=0;j<16;j++)for(int k=0;k<16;k++)for(int i=0;i<16;i++){
                    var st=part.getBlockState(i,j,k);
                    if(st.isAir() || kind(st)==0)continue;
                    int x=bx*16+i,y=by*16+j,z=bz*16+k;
                    cursor.set(x,y,z);
                    if(dist(cursor,cx,cy,cz)<=limit)add(w,st,x,y,z,cx,cy,cz);
                }
                break;
            }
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
    private Wind air=Wind.CALM, plumeAir=Wind.CALM;
    private boolean exposed,low;
    private final boolean wall;
    private final int attachments;
    private final BlockPos above;
    private FlameMesh(ClientLevel w,BlockPos p,BlockState s) {
        super(w,p.getX()+.5,p.getY()+.5,p.getZ()+.5);
        setBoundingBox(new AABB(p.getX()-5,p.getY()-1,p.getZ()-5,p.getX()+6,p.getY()+4,p.getZ()+6));
        world=w;pos=p;state=s;type=kind(s);
        below=new BlockPos(p.getX(),p.getY()-1,p.getZ());
        setting=SmokeRules.setting(type==OPEN?"fire":type==CAMP?"campfire":type==OVEN?"furnace":type==FOOD?"smoker":type==BLAST?"blast_furnace":"torch",
                w.dimension().location().toString(),p.getX(),p.getY(),p.getZ());
        above=new BlockPos(p.getX(),p.getY()+1,p.getZ());
        var b=s.getBlock();
        attachments=b==Blocks.FIRE? (s.getValue(FireBlock.NORTH)?1:0) | (s.getValue(FireBlock.EAST)?2:0)
                | (s.getValue(FireBlock.SOUTH)?4:0) | (s.getValue(FireBlock.WEST)?8:0) | (s.getValue(FireBlock.UP)?16:0):0;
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
        nextBurst=world.getGameTime()+40+(p.hashCode()&127);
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
            smoke=SmokeRules.choose(setting,soul,exposed && world.isRainingAt(above),
                    world.getBlockState(below).getBlock()==Blocks.COAL_BLOCK,switch(type){
                        case OVEN->SmokeRules.Mode.VIOLET;
                        case FOOD,CAMP->SmokeRules.Mode.WHITE;
                        case BLAST,OPEN->SmokeRules.Mode.GRAY;
                        default->SmokeRules.Mode.NONE;
                    });
        }
        if(type==OPEN && world.getGameTime()>=nextBurst){
            burstAt=world.getGameTime();
            nextBurst=burstAt+90+Math.floorMod((int)(seed*151+burstAt*19),149);
        }
        plumeAir=exposed?smokeWind(world):Wind.CALM;
        air=exposed && (Object)world instanceof Wind.Receiver r?r.ambience$wind():Wind.CALM;
    }
    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.TERRAIN_SHEET; }
    @Override public void render(VertexConsumer out, Camera camera, float partial) {
        var eye=camera.getPosition();
        double px=baseX-eye.x, py=baseY-eye.y, pz=baseZ-eye.z;
        double sq=px*px+py*py+pz*pz;
        double fade=Visuals.fade(sq,Visuals.flames);
        if(fade<=0 || lease<=0) return;
        double t=world.getGameTime()+partial;
        if(attachments!=0){
            attached(out,t,px,py-.02,pz,fade,sq);
            return;
        }
        if(type==OVEN || type==FOOD || type==BLAST) {
            trail(out,t,px,py,pz,fade);
            if(type!=OVEN)return;
        }
        if(!FIRE_MESH.on()){
            if(type!=OVEN)trail(out,t,px,py,pz,fade);
            sparks(out,t,px,py,pz,fade);
            return;
        }
        double flash=FlameMotion.pulse(t-burstAt);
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
        double windX=.72*air.dx(),windZ=.72*air.dz();
        // Both the footprint and the bend axes are in world space.
        double rightX=Math.cos(seed),rightZ=Math.sin(seed);
        if(camp){
            var facing=state.getValue(CampfireBlock.FACING);
            rightX=facing.getStepZ();rightZ=-facing.getStepX();
        }
        if(!oven) trail(out,t,px,py,pz,fade);
        int sides=sq<36?10:6;
        for(int order=0;order<count;order++) {
            int n=camp ? switch(order){case 0->3;case 1->1;case 2->0;case 3->2;default->4;} : count==7 ? switch(order){case 0->5;case 1->2;case 2->4;case 3->0;case 4->1;case 5->6;default->3;} : order;
            double strength=fade*(n<3 || torch?1:Math.min(1,Math.max(0,(49-sq)/20)));
            if(strength<=0) continue;
            double q=seed+n*2.4;
            double life=camp && n!=0 ? FlameMotion.tongue(t,q)
                    : oven ? .47+.53*FlameMotion.tongue(t*1.32,q) : 1;
            strength*=life;
            if(strength<.004) continue;
            double depth=camp ? (n==0?0:n<=2?.066:-.084) : count==7 ? (order-3)*.080 : 0;
            double across=n==0?0:camp?(n%2==0?1:-1)*(n<=2?.163:.095):.239*Math.sin(n*2.4);
            double rx=px+across*rightX-depth*rightZ, rz=pz+across*rightZ+depth*rightX;
            double ux=Math.cos(q), uz=Math.sin(q);
            if(camp){
                // Lower and upper logs cross at right angles.
                ux=n<3?rightX:-rightZ;uz=n<3?rightZ:rightX;
            }
            if(oven) {
                var face=state.getValue(AbstractFurnaceBlock.FACING);
                ux=face.getStepZ();uz=-face.getStepX();
                rx=px+(n-1)*.155*ux;rz=pz+(n-1)*.155*uz;
            }
            double tall=oven?.168+.093*life:n==0?1.03:.72+.15*Math.sin(q*3);
            if(camp) tall=FlameMotion.campHeight(t,q,n==0,life,low);
            double height=torch?FlameMotion.torchHeight(t,q,low && wall):tall*FlameMotion.height(t,q)*(1+.052*flash);
            if(torch && low) height=Math.min(height,wall?.204:.36);
            double half=oven?.164:torch?(low?.103:.141):camp?(n==0?.425:.13+.082*life):n==0?.368:.208;
            double phase=.105*t+q*11;
            double rate=oven?1.38:torch?1.13:1;
            double curlScale=oven?.47:torch?.76:camp?.85:.66;
            boolean flip=(n&1)!=0;
            float u0=flip?right:left, u1=flip?left:right;
            double squash=torch?.76:oven?.38:camp && n==0?.51:.62;
            double bias=Math.sin(q*3);
            skin.clear();
            int alpha=(int)(strength*(torch?251:camp && n==0?242:188+24*flash));
            for(int j=0;j<=steps;j++) {
                double h=(double)j/steps;
                double side=height*(FlameMotion.bend(h,phase,0)*.56
                        +curlScale*FlameMotion.curl(h,t*rate,q));
                double rise=height*h;
                double fold=Math.sin(phase-h*5.8);
                double cross=h*height*(oven?.008:torch?.031:.078)*Math.sin(q+phase*.77-4*h);
                double cx=rx+side*ux-cross*uz+height*h*h*windX;
                double cz=rz+side*uz+cross*ux+height*h*h*windZ;
                double width=half*(torch?.58:.67)*(1-h*h)*FlameMotion.spread(h,t*rate,q);
                double vy=py+rise;
                float uv=(float)(bottom+(top-bottom)*h);
                skin.ring(out,sides,cx,vy,cz,ux,uz,width,FlameMotion.squash(h,fold,squash),
                        h,fold,bias,alpha,255,255,255,u0,u1,uv,false);
            }
        }
        sparks(out,t,px,py,pz,fade);
    }

    private void attached(VertexConsumer out,double t,double x,double y,double z,double fade,double sq){
        var atlas=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        var flame=atlas.apply(WARM);
        var fog=atlas.apply(HAZE);
        int sides=sq<36?10:6, steps=sq<36?10:5;
        double weight=fade/Math.sqrt(Integer.bitCount(attachments));
        for(int face=0;face<=4;face++){
            if((attachments&(1<<face))==0)continue;
            boolean top=face==FireFaces.TOP;
            double dx=FireFaces.DX[face],dz=FireFaces.DZ[face];
            double ux=top?1:-dz, uz=top?0:dx;
            double q=seed+face*31.2,root=FireFaces.root(face);
            double clip=FireFaces.inward(air.dx(),air.dz(),face);
            double wx=air.dx()-dx*clip,wz=air.dz()-dz*clip;
            double bx=x+dx*FireFaces.offset(face),bz=z+dz*FireFaces.offset(face);
            if(SMOKE_FX.on() && smoke!=SmokeRules.Mode.NONE && !top){
                double intoWall=FireFaces.inward(plumeAir.dx(),plumeAir.dz(),face);
                column(skin,out,x+dx*.34,y,z+dz*.34,plumeAir.dx()-dx*intoWall,plumeAir.dz()-dz*intoWall,q,t,weight,low?.99:4,1,OPEN,smoke,0,0,
                        fog.getU0(),fog.getU1(),fog.getV1(),fog.getV0());
            }
            sparks(out,t,bx,y,bz,weight,face);
            if(!FIRE_MESH.on())continue;
            for(int strand=-1;strand<=1;strand++){
                double phase=q+strand*2.71;
                double life=strand==0?1:.55+.45*FlameMotion.tongue(t,phase);
                double tall=(top?.29:.93)*life*FlameMotion.height(t,phase);
                if(low)tall=Math.min(tall,top?.39:.86);
                skin.clear();
                for(int j=0;j<=steps;j++){
                    double a=(double)j/steps;
                    double wave=Math.sin(phase+t*.13-5*a);
                    double along=strand*.235+.085*a*wave;
                    double radius=(strand==0?.25:.166)*(1-a*a)*(1+.15*wave);
                    double cx=x+ux*along+dx*FireFaces.spread(face,a)+a*a*wx*.54;
                    double cz=z+uz*along+dz*FireFaces.spread(face,a)+a*a*wz*.54;
                    double cy=y+root+(top?-1:1)*tall*a;
                    float v=(float)(flame.getV1()+(flame.getV0()-flame.getV1())*a);
                    skin.ring(out,sides,cx,cy,cz,ux,uz,radius,top?.70:.22,a,wave,Math.sin(phase),
                            (int)(248*fade*life),255,255,255,flame.getU0(),flame.getU1(),v,false);
                }
            }
        }
    }

    private void trail(VertexConsumer out,double t,double x,double y,double z,double fade){
        if(!SMOKE_FX.on() || smoke==SmokeRules.Mode.NONE || (type==CAMP && state.getValue(CampfireBlock.SIGNAL_FIRE)))return;
        if(low && (type==TORCH_KIND || type==FOOD))return;
        double fx=0,fz=0;
        if(type==OVEN || type==BLAST){
            var face=state.getValue(AbstractFurnaceBlock.FACING);
            fx=face.getStepX();fz=face.getStepZ();
        }
        var sprite=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(HAZE);
        double ceiling=low && fx==0 && fz==0?pos.getY()+1-baseY:4;
        column(skin,out,x,y,z,plumeAir.dx(),plumeAir.dz(),seed,t,fade,ceiling,1,type,smoke,fx,fz,
                sprite.getU0(),sprite.getU1(),sprite.getV1(),sprite.getV0());
    }

    // Continuous cross sections follow a rising flow. A fading pair of narrower
    // filaments peels away from the core; distance only reduces geometric detail.
    private static void column(Skin skin,VertexConsumer out,double x,double y,double z,
            double east,double south,double seed,double t,double fade,double ceiling,double extent,
            int kind,SmokeRules.Mode mode,double fx,double fz,float left,float right,float bottom,float top){
        boolean signal=kind==SIGNAL, torch=kind==TORCH_KIND, mouth=kind==OVEN || kind==BLAST;
        double sq=x*x+z*z+(signal?0:y*y);
        int sides=sq<100?10:6;
        double detail=Math.clamp(1.5-sq/(signal?1600:100),0.,1.);
        int strands=detail==0 || torch?1:signal || kind==CAMP?3:2;
        double period=signal?208:torch?29:kind==BLAST?39:kind==FOOD?57:52;
        double root=switch(kind){case TORCH_KIND->.16;case FOOD,BLAST->.03;case OVEN->.15;default->.44;};
        double span=torch?.68:kind==BLAST?1.30:mouth?1.68:1.84;
        double startRadius=torch?.031:mouth?.065:kind==FOOD?.089:.116;
        double strength=signal?Plume.opacityScale(detail):mode==SmokeRules.Mode.BLACK?183:kind==FOOD?147:torch?95:136;
        double speed=Math.hypot(east,south);
        double alongX=speed>.001?east/speed:Math.cos(seed);
        double alongZ=speed>.001?south/speed:Math.sin(seed);
        for(int lane=0;lane<strands;lane++){
            boolean core=lane==0;
            double q=seed+lane*3.11,ux=Math.cos(q),uz=Math.sin(q);
            int steps=signal?(core?(sq<1600?64:36):40):core?(sq<100?16:8):10;
            skin.clear();
            for(int j=0;j<=steps;j++){
                double a=extent*(y<0?j:steps-j)/steps;
                double height=signal?Plume.height(a):root+span*a;
                double end=Math.min(1,Math.max(0,(ceiling-height)*5));
                double opacity=(signal?Plume.strength(a):Math.min(1,9*a)*(1-a*a))*end;
                if(signal)opacity*=Math.min(1,(extent-a)*20);
                double wave=FlameMotion.smokeFlow(a,t,period,seed);
                double curl=FlameMotion.smokeFlow(a,t,period,seed+9.35);
                double r=(signal?Plume.width(a):startRadius*(1+1.84*a))*(1+.21*wave);
                double bend=Plume.bend(height)*(signal?1:3);
                double ex=east*bend,ez=south*bend;
                if(mouth && height<1){
                    double into=Math.min(0,ex*fx+ez*fz);
                    ex-=fx*into;ez-=fz*into;
                }
                double push=mouth?.08+.21*(1-Math.exp(-a*7)):0;
                double twist=.5*wave+.54*curl;
                double offset=core?0:(lane==1?1:-1)*r*Plume.strandOffset(a,twist);
                double sway=r*Math.min(1,6*a);
                double lateral=sway*.24*wave+offset;
                double forward=sway*.10*curl+Math.abs(offset)*.22;
                double cx=x+ex+fx*push+alongX*forward-alongZ*lateral;
                double cz=z+ez+fz*push+alongZ*forward+alongX*lateral;
                double width=core?r:r*(.31+.12*twist);
                double density=core?.78+.16*twist+.23*FlameMotion.smokeFlow(a*2.8,t,period/2.8,seed+31):.84*detail*FlameMotion.strand(a,t,period,q+2);
                int alpha=(int)(fade*strength*opacity*density);
                int red=signal?(int)(126+33*a+12*wave):kind==CAMP?202:220;
                int green=red-2,blue=red-4;
                if(mode==SmokeRules.Mode.VIOLET){red-=(int)(54*a);green-=(int)(70*a);blue-=(int)(7*a);}
                if(mode==SmokeRules.Mode.GRAY){red=132;green=128;blue=125;}
                if(mode==SmokeRules.Mode.BLACK){red=36;green=33;blue=32;}
                float v=(float)(bottom+(top-bottom)*(.50+.27*twist));
                skin.ring(out,sides,cx,y+height,cz,ux,uz,width,.78+.12*wave,
                        a,twist,Math.sin(q),alpha,red,green,blue,left,right,v,true);
            }
        }
    }

    private void sparks(VertexConsumer out,double t,double x,double y,double z,double fade){
        sparks(out,t,x,y,z,fade,-1);
    }
    private void sparks(VertexConsumer out,double t,double x,double y,double z,double fade,int face){
        if(!SPARKS.on())return;
        boolean hearth=type==CAMP || type==OPEN, oven=type==OVEN;
        if(low && !oven && !hearth)return;
        if(oven){
            var mouthDir=state.getValue(AbstractFurnaceBlock.FACING);
            x+=mouthDir.getStepX()*.027;z+=mouthDir.getStepZ()*.027;
        }
        double elapsed=t-burstAt;
        int normal=hearth?3:1;
        int extra=hearth && elapsed>=0 && elapsed<23?(type==CAMP?6:3):0;
        var sprite=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(CINDER);
        for(int i=0;i<normal+extra;i++){
            boolean flash=i>=normal;
            double k=seed*17+i*8.31+(face+1)*2.85;
            double period=(hearth?39:oven?123:186)+9*Math.sin(k);
            double clock=t+k*23,cycle=Math.floor(clock/period);
            double age=flash?elapsed-(i-normal)*.44:clock-cycle*period;
            double q=k+(flash?burstAt:cycle)*3.71;
            double duration=(hearth?17:9)+3*Math.sin(q);
            double a=age/duration;
            if(a<=0 || a>=1)continue;
            double base=hearth?.28:oven?.045:.16;
            double travel=flash?.60+.30*Math.cos(q):hearth?1.10+.35*Math.cos(q):oven?.18:.40;
            if(low && hearth)travel=Math.min(travel,pos.getY()+.90-baseY-base);
            double h=base+travel*(flash?FlameMotion.arc(a):FlameMotion.rise(a,true));
            double side=flash?.035+a*(.69+.29*Math.sin(q)):
                    (hearth?.16:oven?.15:.034)*Math.sin(q)+(hearth?.11:.045)*a*Math.sin(q+4*a);
            double drift=flash?.62*a*a:(.24+1.45*a)*h;
            double tx=oven?state.getValue(AbstractFurnaceBlock.FACING).getStepZ():Math.cos(q);
            double tz=oven?-state.getValue(AbstractFurnaceBlock.FACING).getStepX():Math.sin(q);
            double cx=x+side*tx+air.dx()*drift,cz=z+side*tz+air.dz()*drift;
            if(face>=0){
                double inside=FireFaces.inward(cx-x,cz-z,face);
                cx-=FireFaces.DX[face]*(inside+.14*a);
                cz-=FireFaces.DZ[face]*(inside+.14*a);
                if(face==FireFaces.TOP)h=.94-.52*a*a;
            }
            double width=(flash?.018+.005*Math.cos(k):hearth?.012:.006)*(1-.55*a);
            double length=width*(2.5-1.3*a);
            double edge=low && !oven?Math.clamp((pos.getY()+1-baseY-h-length)*8,0.,1.):1;
            int alpha=(int)(fade*edge*FlameMotion.envelope(a,true)*255);
            if(alpha<24)continue;
            int red=soul?95:(int)(255-66*a*a),green=soul?211:(int)(229-174*a),blue=soul?255:(int)(75-66*a);
            // Two crossed faces and a cap. Reverse winding on the far side so
            // a renderer with culling enabled retains the top and side profiles.
            double tilt=flash?(1-2*a)*.8:0;
            double leanX=air.dx()+tx*tilt,leanZ=air.dz()+tz*tilt;
            for(int plane=0;plane<3;plane++){
                double ux=(plane==1?-tz:tx)*width,uz=(plane==1?tx:tz)*width;
                double vx=plane==2?-tz*width:length*leanX;
                double vy=plane==2?0:length;
                double vz=plane==2?tx*width:length*leanZ;
                double facing=-uz*vy*cx+(uz*vx-ux*vz)*(y+h)+ux*vy*cz;
                if(facing>0){ux=-ux;uz=-uz;}
                for(int j=0;j<4;j++){
                    int sign=j==0 || j==3?-1:1,up=j<2?-1:1;
                    out.addVertex((float)(cx+sign*ux+up*vx),(float)(y+h+up*vy),(float)(cz+sign*uz+up*vz))
                       .setUv(sign<0?sprite.getU0():sprite.getU1(),j<2?sprite.getV1():sprite.getV0())
                       .setColor(red,green,blue,alpha).setLight(0xf000f0);
                }
            }
        }
    }
    private static final double[] RX=new double[61],RZ=new double[61];
    static {
        for(int i=0;i<=60;i++){
            RX[i]=Math.cos(i*Math.PI/30);RZ[i]=Math.sin(i*Math.PI/30);
        }
    }
    // One pair of rings per emitter, recycled by all flames and smoke strands.
    // Derive front faces from actual section edges, including fold and flattening.
    private static final class Skin {
        private final float[] xs=new float[20],zs=new float[20],us=new float[20];
        private final int[] opacity=new int[20];
        private int next;
        private float lastY,lastV;
        private int lastR,lastG,lastB;
        void clear(){next=-1;}
        void ring(VertexConsumer out,int sides,double cx,double cy,double cz,double ux,double uz,
                  double radius,double flat,double h,double fold,double bias,int alpha,
                  int red,int green,int blue,float u0,float u1,float v,boolean haze){
            int b=next<0?0:next,step=60/sides;
            double d=Math.sqrt(cx*cx+cz*cz);
            for(int i=0;i<sides;i++){
                int k=i*step,tri=3*k%60;
                double rad=radius*FlameMotion.contour(RX[tri],RZ[tri],h,fold,bias);
                double sx=RX[k],sz=RZ[k];
                double ex=sx*ux-sz*uz*flat,ez=sx*uz+sz*ux*flat;
                xs[b+i]=(float)(cx+rad*ex);
                zs[b+i]=(float)(cz+rad*ez);
                us[b+i]=(float)(u0+(u1-u0)*(.5+(haze?.41:.216)*sx));
                int a=alpha;
                if(haze){
                    double facing=Math.abs(cx*ex+cz*ez)/(d+.001);
                    double overhead=Math.abs(cy)/(Math.abs(cy)+d+.001);
                    a=(int)(a*(.09+.91*Math.min(1,facing+overhead*.67))*(.84+.16*RZ[tri]*fold));
                }
                opacity[b+i]=Math.clamp(a,0,255);
            }
            if(next>=0){
                boolean ascending=cy>=lastY;
                int bottom=ascending?10-b:b,top=10-bottom;
                float y0=ascending?lastY:(float)cy,y1=ascending?(float)cy:lastY;
                float v0=ascending?lastV:v,v1=ascending?v:lastV;
                int r0=ascending?lastR:red,g0=ascending?lastG:green,b0=ascending?lastB:blue;
                int r1=ascending?red:lastR,g1=ascending?green:lastG,b1=ascending?blue:lastB;
                for(int i=0;i<sides;i++){
                    int j=i+1==sides?0:i+1;
                    int a=bottom+i,c=top+i,e=top+j,f=bottom+j;
                    if(haze && Math.max(Math.max(opacity[a],opacity[c]),Math.max(opacity[e],opacity[f]))<10)continue;
                    // Average the normals of the two triangles along diagonal a-e.
                    double dx=xs[e]-xs[a],dz=zs[e]-zs[a],dy=y1-y0;
                    double tx=xs[f]-xs[c],tz=zs[f]-zs[c];
                    if(dy*((tx+dx)*zs[a]-(tz+dz)*xs[a])-(dz*tx-dx*tz)*y0<0)continue;
                    put(out,a,y0,v0,r0,g0,b0);
                    put(out,c,y1,v1,r1,g1,b1);
                    put(out,e,y1,v1,r1,g1,b1);
                    put(out,f,y0,v0,r0,g0,b0);
                }
            }
            lastY=(float)cy;lastV=v;lastR=red;lastG=green;lastB=blue;next=10-b;
        }
        private void put(VertexConsumer out,int i,float y,float v,int red,int green,int blue){
            out.addVertex(xs[i],y,zs[i]).setUv(us[i],v).setColor(red,green,blue,opacity[i]).setLight(0xf000f0);
        }
    }

    private static void vertex(VertexConsumer out,float px,float py,float pz,float u,float v,int alpha) {
        out.addVertex(px,py,pz).setUv(u,v).setColor(255,255,255,alpha).setLight(0xf000f0);
    }
}
