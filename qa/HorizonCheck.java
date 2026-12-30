package net.xpotato.ambience;

public final class HorizonCheck {
    public static void main(String[] args) {
        for (int i=0;i<8;i++) {
            var h=new Horizon();
            if(h.sound(i)!=0) throw new AssertionError();
            h.target(i,1,.9f);
            h.receive(.1f,.8f,false);
            for(int j=0;j<20;j++) h.step();
            if(h.strongest()!=i || h.sound(i)<.8f || h.value(i)<.9f) throw new AssertionError();
            h.receive(.8f,.1f,false);
            if(h.sound(i)!=0) throw new AssertionError();
            h.receive(.1f,.8f,true);
            if(h.sound(i)!=0) throw new AssertionError();
            h.receive(.1f,.8f,false);
            for(int j=0;j<160;j++)h.step();
            if(h.sound(i)!=0 || h.value(i)!=0) throw new AssertionError();
        }
        System.out.println("Horizon sound and timeout passed");
    }
}
