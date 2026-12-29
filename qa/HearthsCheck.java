package net.xpotato.ambience;

public class HearthsCheck {
    public static void main(String[] args){
        var h=new Hearths<Integer>();
        h.offer(-3,9,false);h.offer(3,9,false);h.assign();
        int left=h.slot(0),right=h.slot(1);
        assert left!=right && Hearths.rate(left)!=Hearths.rate(right);
        assert Math.abs(h.trim(0)-Math.sqrt(.5))<1e-6;
        h.clear();h.offer(-3,16,false);h.offer(3,4,false);h.assign();
        assert h.slot(0)==right && h.slot(1)==left;
        h.clear();h.offer(3,4,false);h.assign();
        assert h.slot(0)==right && h.size()==1 && h.trim(0)==1;
        h.clear();h.offer(3,4,false);h.offer(-3,9,true);h.assign();
        assert h.slot(0)==right && h.blue(1);
        h.clear();
        for(int i=80;i>=0;i--)h.offer(i,i,false);
        h.assign();
        assert h.size()==8;
        int mask=0;
        for(int i=0;i<h.size();i++){
            assert h.distance(i)==i && h.key(i)==i;
            mask|=1<<h.slot(i);
        }
        assert mask==255;
        assert Math.abs(h.trim(.75f)*Math.sqrt(8+.75*.75)-1)<1e-6;
        h.clear();h.assign();assert h.size()==0;
        System.out.println("HearthsCheck OK");
    }
}
