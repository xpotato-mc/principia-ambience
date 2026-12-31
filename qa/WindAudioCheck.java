package net.xpotato.ambience;

public final class WindAudioCheck {
    public static void main(String[] args) {
        float last=0;
        for(int i=0;i<=200;i++){
            double speed=i/10.;
            Wind w=new Wind(speed,0);
            float gain=w.audioLevel(50);
            assert gain>=last && gain<=.5;
            assert (gain==0)==(speed<=3);
            assert gain==new Wind(0,-speed).audioLevel(50);
            assert w.audioLevel(0)==0 && w.audioLevel(100)==2*gain;
            last=gain;
        }
        assert new Wind(2.5,0).strength()>0;
        assert new Wind(3,4).audioLevel(50)==.078125f;
        assert new Wind(11,0).audioLevel(50)==.5f;
        System.out.println("Wind audio threshold, levels and mute passed");
    }
}
