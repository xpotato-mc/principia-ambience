package net.xpotato.ambience;

/** Continuous, position-seeded motion in ticks. The root never moves. */
public final class FlameMotion {
    // The vanilla wall model rotates a ten-pixel shaft around (0,3.5,8).
    static final double WALL_TOP=(3.5+10*Math.cos(Math.PI/8))/16;
    static final double WALL_INSET=.5-10*Math.sin(Math.PI/8)/16;
    static final double OVERLAP=.016;
    static double torchHeight(double t,double seed,boolean low) {
        return (low?.192:.385)*(1+.62*(height(t,seed)-1));
    }
    static double campHeight(double t,double seed,boolean main,double life,boolean low) {
        double h=main?.87+.19*tongue(t*.61,seed):.32+.59*life;
        return low?Math.min(h,.79):h;
    }
    static double rise(double a,boolean spark) {
        return spark?a*(1.45-.45*a):a;
    }
    static double envelope(double a,boolean spark) {
        return Math.min(1,7*a)*(spark?1-a*a*a:1-a);
    }
    private static double sample(long key) {
        key=(key^(key>>>30))*0xbf58476d1ce4e5b9L;
        key=(key^(key>>>27))*0x94d049bb133111ebL;
        return ((key^(key>>>31))>>>11)*0x1.0p-52-1;
    }
    private static double noise(double t) {
        long i=(long)Math.floor(t);
        double r=t-i, a=sample(i);
        return a+(sample(i+1)-a)*r*r*(3-2*r);
    }
    public static double bend(double h,double phase,double gust) {
        double up=phase-h*1.5;
        return h*h*(gust+.043*noise(up)+.016*noise(2.1*up+23));
    }
    public static double height(double t,double seed) {
        return 1+.051*noise(t*.093+seed*13)+.024*noise(t*.24+seed*29);
    }
    public static double width(double h,double t,double seed) {
        double ripple=noise(t*.18-h*2.6+seed*17);
        return (1-h*h*h)*(.94+.06*ripple);
    }
    // Two rising scales of motion. The root stays fixed even in a gust.
    static double curl(double h,double t,double seed) {
        double p=t*.152-seed*7.7-h*3.2;
        return h*(.118*noise(p)+.061*noise(t*.27+seed*13-h*5.8+.53*noise(p)));
    }
    static double spread(double h,double t,double seed) {
        return 1+h*(.27*noise(t*.16+seed*23-h*3.7)+.14*noise(t*.26-seed*11-h*6));
    }
    static double tongue(double t,double seed) {
        double x=.55+.92*noise(t*.084+seed*19)+.21*noise(t*.153+seed*31);
        x=Math.max(0,Math.min(1,x));
        return x*x*(3-2*x);
    }
    public static double fade(double sq) { return Math.max(0,Math.min(1,(100-sq)/36)); }
    public static double pulse(double elapsed) { return elapsed<0?0:Math.max(0,1-elapsed/5); }
    // Three unequal lobes shear as they travel upward. Use the same radius on
    // both sides of a shared edge; the root is time independent.
    static double contour(double cos3,double sin3,double h,double fold,double seedBias) {
        return 1 + cos3*(.22+.09*h*fold) + sin3*(.11*seedBias+.19*h*fold);
    }
    static double squash(double h,double fold,double root) {
        return root*(1-.37*h+.19*h*fold);
    }
    // Normalised ballistic time. At the end the ember has fallen back to launch height.
    static double arc(double a) {
        return 4*a*(1-a);
    }
    static double smokeFlow(double a,double t,double period,double seed) {
        return noise((a-t/period)*5+seed)+.4*noise((a-t/period)*11+seed*3);
    }
    static double strand(double a,double t,double period,double seed) {
        double openness=.56+.55*smokeFlow(a,t,period,seed);
        return Math.clamp(openness,0.,1.)*Math.min(1,4*a);
    }
}
