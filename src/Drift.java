package net.xpotato.ambience;

/** Render-thread state. Distances in metres, time in seconds, positive X east and Z south. */
public final class Drift {
    private static final double BASE=8192.0/3600;
    public double east,south,weight,offsetX,offsetZ;
    private double last=-1;
    public void advance(double time, Wind velocity, boolean linked) {
        if (last==time) return;
        double dt=last<0 ? 0 : time-last;
        if (dt< -3500) dt+=3600;
        if (last<0 || dt<0) {
            offsetX=time*BASE; offsetZ=-time*BASE; weight=0;
            dt=0;
        }
        dt=Math.min(.25,dt);
        double k=1-Math.exp(-dt*12);
        east+=(velocity.east()-east)*k;
        south+=(velocity.south()-south)*k;
        weight=Math.clamp(weight+(linked ? dt : -dt)*1.4,0.,1.);
        offsetX=Math.IEEEremainder(offsetX+dt*((1-weight)*BASE+weight*east),8192);
        offsetZ=Math.IEEEremainder(offsetZ+dt*(-(1-weight)*BASE+weight*south),8192);
        last=time;
    }
}
