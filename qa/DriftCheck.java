package net.xpotato.ambience;
public final class DriftCheck {
    static void close(double a,double b){
        if (!(Math.abs(a-b)<1e-5)) throw new AssertionError(a+" != "+b);
    }
    public static void main(String[] args){
        Drift d=new Drift();
        for(int i=0;i<=200;i++) d.advance(3597+i*.01,new Wind(6,0),true);
        close(d.weight,1); close(d.east,6);
        double x=d.offsetX;
        d.advance(3599,Wind.CALM,false);
        close(d.offsetX,x);
        for(int i=1;i<=200;i++) d.advance((3599+i*.01)%3600,new Wind(6,0),true);
        close(d.offsetX-x,12);
        for(int i=1;i<=200;i++) d.advance(1+i*.01,new Wind(-6,0),true);
        close(d.east,-6);
        for(int i=1;i<=200;i++) d.advance(3+i*.01,Wind.CALM,true);
        close(d.weight,1);close(d.east,0);
        x=d.offsetX;
        for(int i=1;i<=100;i++) d.advance(5+i*.01,Wind.CALM,true);
        close(d.offsetX,x);
        for(int i=1;i<=100;i++) d.advance(6+i*.01,Wind.CALM,false);
        close(d.weight,0);
        x=d.offsetX;
        d.advance(7.1,Wind.CALM,false);
        close(d.offsetX-x,8192./36000);
        System.out.println("PASS: frame reuse, wrap, reversal, calm, fallback");
    }
}
