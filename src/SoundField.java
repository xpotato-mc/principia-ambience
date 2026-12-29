package net.xpotato.ambience;

final class SoundField {
    static final class Sector {
        double mass,best;
        int dx,dy,dz;
    }
    final Sector[] sectors=new Sector[8];
    private final int[] columns=new int[169], lastY=new int[169];
    private double mass,speedSum;
    private int nearest,count,drop,impactX,impactY,impactZ;
    private final double[] history=new double[32];
    private int cursor;
    SoundField(){for(int i=0;i<8;i++)sectors[i]=new Sector();clear();}
    void clear(){
        mass=speedSum=0; nearest=37; count=drop=0;
        java.util.Arrays.fill(columns,0);
        for(Sector s:sectors){s.mass=s.best=0;}
    }
    // The scan visits each vertical column from bottom to top.
    void add(int dx,int dy,int dz,int level){
        int squared=dx*dx+dy*dy+dz*dz;
        int index=(dx+6)*13+dz+6;
        if(columns[index]==0)count++;
        boolean falling=level>=8;
        int height=falling?1+(lastY[index]==dy-1?Math.max(0,columns[index]):0):-1;
        lastY[index]=dy;
        columns[index]=height;
        if(height>drop){
            drop=height; impactX=dx;impactY=dy-height+1;impactZ=dz;
        }
        double speed=falling?1:(8-level)/8.0;
        double weight=1.0/(4+squared);
        mass+=weight; speedSum+=weight*speed;
        nearest=Math.min(nearest,squared);
        if(dx==0 && dz==0)return;
        Sector s=sectors[(int)Math.round(Math.atan2(dz,dx)*4/Math.PI)&7];
        s.mass+=weight*(.65+.35*speed);
        if(weight>s.best){s.best=weight;s.dx=dx;s.dy=dy;s.dz=dz;}
    }
    double width(){
        int width=0;
        for(int i=0;i<13;i++) for(int j=0;j<13;j++){
            if(columns[i*13+j]==0)continue;
            int a=1,b=1;
            while(i+a<13 && columns[(i+a)*13+j]!=0)a++;
            while(j+b<13 && columns[i*13+j+b]!=0)b++;
            width=Math.max(width,Math.min(a,b));
        }
        return width;
    }
    double level(){return mass>0?(1-Math.sqrt(nearest)/8)*(.60+.40*Math.min(1,Math.sqrt(mass))):0;}
    double river(){return count==0?0:.62+.22*speedSum/mass+.18*Math.min(1,width()/5)+.24*Math.min(1,drop/5.0);}
    void advance(Wind wind){cursor=(cursor+1)&31;history[cursor]=wind.strength();}
    double gust(Sector s,Wind wind){
        double speed=wind.speed();
        if(speed<.1)return 0;
        double along=(s.dx*wind.east()+s.dz*wind.south())/speed;
        int lag=(int)Math.round(Math.max(0,6+along)*2/Math.max(1,speed));
        return history[(cursor-lag)&31];
    }
    int fall(){return drop;}
    int footX(){return impactX;}
    int footY(){return impactY;}
    int footZ(){return impactZ;}
}
