package net.xpotato.ambience;

public final class FlameCheck {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        for(int t=0;t<24000;t+=10){
            Wind first=Plume.breeze(t),next=Plume.breeze(t+10);
            check(first.speed()>2 && first.speed()<3.3);
            check(Math.hypot(next.dx()-first.dx(),next.dz()-first.dz())<.002);
            check(Plume.strandOffset(1,Math.sin(t)*1.5)<.85);
        }
        for(int face=0;face<4;face++){
            int dx=FireFaces.DX[face],dz=FireFaces.DZ[face];
            check(FireFaces.inward(dx,dz,face)==1 && FireFaces.inward(-dx,-dz,face)==0);
            check(FireFaces.offset(face)>.4 && FireFaces.spread(face,1)<FireFaces.offset(face));
        }
        check(FireFaces.root(FireFaces.TOP)>.9);
        check(Math.abs(FlameMotion.WALL_TOP-.7961747)<1e-6);
        check(Math.abs(FlameMotion.WALL_INSET-.26082285)<1e-6);
        check(FlameMotion.OVERLAP>0 && FlameMotion.OVERLAP<.025);
        double base=FlameMotion.WALL_TOP-FlameMotion.OVERLAP;
        for(boolean spark:new boolean[]{true,false}){
            check(FlameMotion.envelope(0,spark)==0 && FlameMotion.envelope(1,spark)==0);
            for(int n=1;n<=100;n++){
                double a=n*.01;
                check(FlameMotion.rise(a,spark)>FlameMotion.rise(a-.01,spark));
                check(FlameMotion.envelope(a,spark)>=0 && FlameMotion.envelope(a,spark)<=1);
            }
        }
        check(FlameMotion.arc(0)==0 && FlameMotion.arc(.5)==1 && FlameMotion.arc(1)==0);
        check(FlameMotion.arc(.65)>FlameMotion.arc(.95));
        check(FlameMotion.contour(1,0,0,-1,0)==FlameMotion.contour(1,0,0,1,0));
        check(FlameMotion.contour(1,0,0,0,0)>FlameMotion.contour(-1,0,0,0,0));
        for(int frame=0;frame<300;frame++)for(int ring=0;ring<=20;ring++){
            double a=ring/20.,f=Math.sin(frame*.3);
            check(FlameMotion.squash(a,f,.52)>.2 && FlameMotion.squash(a,f,.52)<.6);
            check(FlameMotion.contour(Math.cos(frame),Math.sin(frame),a,f,1)>.5);
            double w=FlameMotion.strand(a,frame,60,3);
            check(w>=0 && w<=1);
            check(Math.abs(FlameMotion.smokeFlow(a,frame,60,3)
                    -FlameMotion.smokeFlow(a+.05,frame+3,60,3))<1e-11);
        }
        int seen=0;
        for(int t=0;t<1000;t++){
            int active=0;
            for(int i=1;i<=4;i++){
                double a=FlameMotion.tongue(t,2.4*i);
                check(a>=0 && a<=1);
                check(Math.abs(FlameMotion.tongue(t+.05,2.4*i)-a)<.03);
                if(a>.5)active++;
            }
            seen|=1<<active;
        }
        check(Integer.bitCount(seen)>=4);
        for(int t=0;t<1000;t++){
            check(FlameMotion.bend(0,t,.5)==0);
            check(FlameMotion.curl(0,t,5)==0 && FlameMotion.spread(0,t,5)==1);
            for(int j=1;j<=12;j++){
                double h=j/12.0;
                double c=FlameMotion.curl(h,t,5), w=FlameMotion.spread(h,t,5);
                check(Math.abs(c)<=.18*h && w>=.59 && w<=1.41);
                check(Math.abs(c-FlameMotion.curl(h,t+.05,5))<.01);
                check(Math.abs(w-FlameMotion.spread(h,t+.05,5))<.025);
            }
            check(FlameMotion.campHeight(t,10,true,1,true)*1.075*1.052+.124<1.02);
            check(FlameMotion.campHeight(t,10,true,1,false)>=.87);
            check(FlameMotion.torchHeight(t,5,false)>.36);
            check(FlameMotion.width(1,t,10)==0);
            check(Math.abs(FlameMotion.height(t,5)-1)<=.075);
            check(Math.abs(FlameMotion.bend(1,t,0))<=.059);
            check(base+FlameMotion.torchHeight(t,5,true)<.99);
            check(FlameMotion.torchHeight(t,5,true)<FlameMotion.torchHeight(t,5,false));
            check(Math.abs(FlameMotion.height(t+.05,5)-FlameMotion.height(t,5))<.002);
            check(Math.abs(FlameMotion.bend(1,t,.5)-FlameMotion.bend(1,t,0)-.5)<1e-6);
        }
        check(FlameMotion.pulse(-1)==0 && FlameMotion.pulse(0)==1 && FlameMotion.pulse(5)==0);
        check(FlameMotion.fade(64)==1 && FlameMotion.fade(100)==0);
        check(Mix.bankTrim(1,0,0)==1);
        check(Math.abs(3*Math.pow(Mix.bankTrim(1,1,1),2)-1)<1e-5);
        check(Math.abs(Mix.distance(36)-.5)<1e-5);
        for(String key:new String[]{"block.furnace.fire_crackle","block.smoker.smoke","block.blastfurnace.fire_crackle"}) {
            check(Mix.appliance(key));
            check(Mix.vanilla(key,false,true,true)>0 && Mix.vanilla(key,false,true,true)<.10f);
            check(Mix.vanilla(key,false,true,false)==1);
            check(Mix.vanilla(key,true,false,true)==1);
        }
        check(Mix.distance(9)==1 && Mix.distance(81)==0);
        for(int d=1;d<=100;d++) check(Mix.distance(d)<=Mix.distance(d-1));
        check(Mix.vanilla("block.wood.step",true,false,true)==.42f);
        check(Mix.vanilla("block.stone.step",true,false,true)==.42f);
        check(Mix.vanilla("block.wood.break",false,true,true)==.52f);
        check(Mix.vanilla("block.wood.step",false,false,true)==1);
        check(Mix.vanilla("block.fire.ambient",false,true,false)==1);
        check(Mix.vanilla("entity.player.hurt",true,false,true)==1);
        check(Mix.vanilla("block.stone.break",false,true,true)==1);
        System.out.println("FlameCheck OK");
    }
}
