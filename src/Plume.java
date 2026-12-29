package net.xpotato.ambience;

/** Height in blocks, age in ticks. Keep the signal narrow at the hearth. */
public final class Plume {
    static final double TOP=24;
    static double height(double a){return .55+(TOP-.55)*a*(.60+.40*a);}
    static double width(double a){return .23+1.30*a+.86*a*a;}
    static double strength(double a){
        return Math.min(1,a*20)*Math.min(1,(1-a)*5);
    }
    static double bend(double h){return h*h/(h+9)*1.65;}
}
