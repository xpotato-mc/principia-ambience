package net.xpotato.ambience;

public final class FlameCheck {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        for(int t=0;t<1000;t++){
            check(FlameMotion.bend(0,t,.5)==0);
            check(FlameMotion.width(1,t,10)==0);
            check(FlameMotion.height(t,5)>.79 && FlameMotion.height(t,5)<1.21);
            check(Math.abs(FlameMotion.bend(1,t,.5)-FlameMotion.bend(1,t,0)-.5)<1e-6);
        }
        check(FlameMotion.pulse(-1)==0 && FlameMotion.pulse(0)==1 && FlameMotion.pulse(5)==0);
        check(FlameMotion.fade(64)==1 && FlameMotion.fade(100)==0);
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
