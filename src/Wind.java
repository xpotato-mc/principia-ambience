package net.xpotato.ambience;

/** Horizontal flow, m/s. +east is +X and +south is +Z. */
public record Wind(double east,double south) {
    public static final Wind CALM=new Wind(0,0);
    public double speed(){return Math.hypot(east,south);}
    public double strength(){return Math.min(1,Math.max(0,(speed()-.1)/8));}
    // Direct wind should be quieter than the environmental cues in a breeze.
    // Keep this separate from strength(), which also controls leaves and particles.
    float audioLevel(int percent){
        double x=Math.clamp((speed()-3.)/8.,0.,1.);
        return (float)(x*x*(3.-2.*x)*Math.clamp(percent,0,100)*.01);
    }
    double leafLevel(){
        double x=Math.clamp((speed()-.5)/8.5,0.,1.);
        return .9*x*x*(3.-2.*x);
    }
    boolean rustles(){return speed()>=2.5;}
    double creakChance(){return Math.clamp((speed()-5.)*.08,0.,.4);}
    public double dx(){return east*.05/Math.max(1,speed()/10);}
    public double dz(){return south*.05/Math.max(1,speed()/10);}

    public interface Receiver {
        Horizon ambience$horizon();
        void ambience$receive(float east,float south);
        Wind ambience$wind();
        boolean ambience$connected();
        void ambience$climate(float celsius,float humidity);
        void ambience$date(int day);
    }
    public static final class Filter {
        private Wind target=CALM, actual=CALM;
        private int age=61;
        // Wait for initial sync. A lost link must decay to calm, not start a new bed.
        private int unlinkedTicks;
        private boolean received;
        double leafLevel(){
            if(received)return actual.leafLevel();
            return unlinkedTicks>=60 ? .08 : 0;
        }
        public boolean connected(){return age<=60;}
        public void receive(float east,float south) {
            if (!Float.isFinite(east)||!Float.isFinite(south)||Math.hypot(east,south)>120) return;
            received=true;
            age=0;
            target=Math.hypot(east,south)<.1 ? CALM : new Wind(east,south);
        }
        public Wind advance(){
            if(!received && unlinkedTicks<60)unlinkedTicks++;
            if (age<61) age++;
            if (age>60) target=CALM;
            actual=new Wind(actual.east+.14*(target.east-actual.east),actual.south+.14*(target.south-actual.south));
            if (actual.speed()<.01 && target==CALM) actual=CALM;
            return actual;
        }
    }
}
