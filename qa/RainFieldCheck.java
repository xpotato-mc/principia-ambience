package net.xpotato.ambience;
public class RainFieldCheck {
    public static void main(String[] args){
        RainField field=new RainField();
        field.add(0,0,false,true,false);
        assert field.bed(true)==1 && field.impacts()==1;
        field.clear();field.add(0,5,true,true,false);
        assert field.bed(false)>.75 && field.impacts()>.25;
        float under=field.bed(false);
        field.add(4,0,false,true,false);
        assert field.bed(false)>under && field.bed(false)<1;
        field.clear();field.add(0,5,false,true,false);
        assert field.bed(false)<under;
        double last=1;
        for(int h=0;h<=50;h++){
            field.clear();field.add(0,-h,false,true,false);
            assert field.impacts()<=last;
            last=field.impacts();
            if(h>=9)assert last==0;
            if(h>=26)assert field.bed(true)==.12f;
        }
        field.clear();field.add(0,0,false,false,false);
        assert field.impacts()==0 && field.bed(false)==0;
        field.clear();field.add(0,1,false,true,true);
        assert field.waterHits()==1 && field.impacts()==0 && field.bed(false)==1;
        field.add(0,0,false,true,false);
        assert field.waterHits()==.5f && field.impacts()==.5f;
        field.clear();field.add(0,-12,false,true,true);
        assert field.waterHits()==0;
        System.out.println("RainFieldCheck OK");
    }
}
