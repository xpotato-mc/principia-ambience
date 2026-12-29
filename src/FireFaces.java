package net.xpotato.ambience;

/** Offsets from the horizontal block centre. Normals point toward the fuel. */
final class FireFaces {
    static final int TOP=4;
    static final int[] DX={0,1,0,-1,0}, DZ={-1,0,1,0,0};
    static double root(int face){return face==TOP?.94:.12;}
    static double offset(int face){return face==TOP?0:.436;}
    static double inward(double vx,double vz,int face){
        return Math.max(0,vx*DX[face]+vz*DZ[face]);
    }
    static double spread(int face,double a){
        return face==TOP?0:.436-.115*a*a;
    }
}
