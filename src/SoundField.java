package net.xpotato.ambience;

// Opposite banks cancel direction, not loudness. Saturate gain in dense foliage.
final class SoundField {
    private double east,south,mass;
    private int nearest;
    void clear(){east=south=mass=0; nearest=37;}
    void add(int dx,int dz,int squared){
        double w=1.0/(4+squared);
        double unit=w/Math.sqrt(Math.max(1,dx*dx+dz*dz));
        east+=dx*unit; south+=dz*unit; mass+=w;
        nearest=Math.min(nearest,squared);
    }
    double bias(){return mass>0?Math.min(1,Math.hypot(east,south)/mass):0;}
    int offsetEast(){return mass>0?(int)Math.round(3*east/mass):0;}
    int offsetSouth(){return mass>0?(int)Math.round(3*south/mass):0;}
    double level(){return mass>0?(1-Math.sqrt(nearest)/8)*(.60+.40*Math.min(1,Math.sqrt(mass))):0;}
}
