package net.xpotato.ambience;
public class SoundFieldCheck {
    public static void main(String[] args){
        SoundField f=new SoundField();
        f.clear(); assert f.level()==0;
        f.add(2,0,4); assert f.offsetEast()==3 && f.bias()==1;
        double one=f.level();
        f.add(-2,0,4); assert f.offsetEast()==0 && f.bias()==0 && f.level()>one;
        for(int k=0;k<1000;k++) f.add(0,0,0);
        assert f.bias()==0 && f.level()==1;
        f.clear(); f.add(0,-6,36);
        assert f.level()<one && f.offsetSouth()==-3;
    }
}
