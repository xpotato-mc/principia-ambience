package net.xpotato.ambience;

/** Positions are in blocks, time in client ticks. The base is fixed at h=0. */
public final class FlameMotion {
    public static double bend(double h,double phase,double gust) {
        return h*h*(gust+.123*Math.sin(phase-3.4*h)+.054*Math.sin(phase*1.73-5*h));
    }
    public static double height(double t,double seed) {
        return 1+.13*Math.sin(.31*t+seed)+.075*Math.sin(.57*t+seed*2.31);
    }
    public static double width(double h,double t,double seed) {
        return (.67+.44*Math.sin(3.9*h))*(1-h*h)*(.95+.095*Math.sin(.37*t+seed*1.7));
    }
    public static double fade(double sq) { return Math.max(0,Math.min(1,(100-sq)/36)); }
    public static double pulse(double elapsed) { return elapsed<0?0:Math.max(0,1-elapsed/5); }
}
