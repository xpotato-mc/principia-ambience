package net.xpotato.ambience;
public class SoundFieldCheck {
    public static void main(String[] args){
        SoundField f=new SoundField();
        assert f.level()==0 && f.river()==0;
        f.add(2,0,0,0);
        double one=f.level();
        f.add(-2,0,0,0);
        assert f.sectors[0].mass==f.sectors[4].mass && f.level()>one;
        Wind gust=new Wind(4,0);
        f.advance(gust);f.advance(gust);f.advance(gust);
        assert f.gust(f.sectors[4],gust)>0 && f.gust(f.sectors[0],gust)==0;
        f.advance(gust);f.advance(gust);
        assert f.gust(f.sectors[0],gust)>0;
        f.clear();
        for(int i=-3;i<=3;i++) f.add(i,0,0,6);
        double narrow=f.river();
        assert f.width()==1;
        for(int i=-3;i<=3;i++)for(int j=1;j<=3;j++)f.add(i,0,j,6);
        assert f.width()==4 && f.river()>narrow;
        f.clear();f.add(1,0,0,1);
        assert f.river()>narrow;
        for(int k=-2;k<=2;k++)f.add(2,k,1,8);
        assert f.fall()==5 && f.footY()==-2 && f.footZ()==1 && f.footX()==2;
        f.clear();f.add(1,-2,0,8);f.add(1,1,0,8);assert f.fall()==1;
        f.clear();f.add(0,0,0,0);
        for(var s:f.sectors)assert s.mass==0;
        assert f.level()>0;
    }
}
