package net.xpotato.ambience;

/** Sample the sound of rain at the receiving surfaces, in blocks relative to the listener. */
final class RainField {
    private double total, wash, hits, pond;
    void clear(){total=wash=hits=pond=0;}
    static double fade(double distance,double start,double end){
        double t=Math.clamp((distance-start)/(end-start),0,1);
        return 1-t*t*(3-2*t);
    }
    void add(int horizontal,int height,boolean foliage,boolean raining,boolean water){
        double weight=1.0/(9+horizontal);
        total+=weight;
        if(!raining)return;
        boolean overhead=height>0 && !water;
        double distance=Math.abs(height);
        double cover=overhead?(foliage?.89:.39):1;
        wash+=weight*cover*fade(distance,3,overhead?12:26);
        if(water)pond+=weight*fade(distance,1,9);
        else hits+=weight*(overhead?(foliage?.65:.13):1)*fade(distance,1,9);
    }
    float bed(boolean exposed){return (float)Math.max(exposed?.12:0,total>0?wash/total:0);}
    float waterHits(){return total>0?(float)(pond/total):0;}
    float impacts(){return total>0?(float)(hits/total):0;}
}
