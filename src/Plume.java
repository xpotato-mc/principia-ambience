package net.xpotato.ambience;

/** Height in blocks, age in ticks. Keep the signal narrow at the hearth. */
public final class Plume {
    static final double TOP=24;
    static double height(double a){return .55+(TOP-.55)*a*(.60+.40*a);}
    static double width(double a){return .23+1.04*a+.47*a*a;}
    // Keep distant signals visible when the two narrower strands fade out.
    static double opacityScale(double detail){return 238+30*(1-detail);}
    static double strength(double a){
        return Math.min(1,a*20)*Math.min(1,(1-a)*5);
    }
    // Shared by all exposed columns, independent of camera, position and particle seed.
    static Wind breeze(long tick){
        double angle=.48+.35*Math.sin(tick*.00046)+.12*Math.sin(tick*.0013);
        double speed=2.75+.48*Math.sin(tick*.0021);
        return new Wind(Math.cos(angle)*speed,Math.sin(angle)*speed);
    }
    static double strandOffset(double a,double twist){
        return Math.clamp(.56+.14*a+.13*twist,.38,.84);
    }
    static double bend(double h){return h*h/(h+9)*1.65;}
}
