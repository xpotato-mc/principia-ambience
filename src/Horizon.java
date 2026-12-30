package net.xpotato.ambience;

/** Per-world ring, east then clockwise. No link means zero contribution. */
public final class Horizon {
    private final float[] goal=new float[16], current=new float[16];
    private int age=81;
    private float rise;
    public void target(int i,float cover,float intensity) {
        goal[i]=cover;
        goal[8+i]=intensity;
    }
    public void receive(float now,float later,boolean snow) {
        age=0;
        rise=snow?0:Math.min(1,Math.max(0,(later-now)*2));
    }
    public void step() {
        if(age<81) age++;
        if(age>60) { java.util.Arrays.fill(goal,0); rise=0; }
        for(int i=0;i<16;i++) {
            current[i]+=.12f*(goal[i]-current[i]);
            if(current[i]<.0001f)current[i]=0;
        }
    }
    public float value(int i){return current[i];}
    public int strongest() {
        int best=0;
        for(int i=1;i<8;i++) if(current[8+i]>current[8+best])best=i;
        return best;
    }
    public float sound(int i){return rise*current[8+i];}
}
