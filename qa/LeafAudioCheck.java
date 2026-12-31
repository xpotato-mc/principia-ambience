package net.xpotato.ambience;

public final class LeafAudioCheck {
    public static void main(String[] args) {
        var filter=new Wind.Filter();
        for(int t=0;t<59;t++)filter.advance();
        assert filter.leafLevel()==0;
        filter.advance();
        assert filter.leafLevel()==.08;
        filter.receive(0,0);
        filter.advance();
        assert filter.connected() && filter.leafLevel()==0;
        double last=0;
        for(int i=0;i<=200;i++){
            double speed=i/10.;
            var v=new Wind(speed,0);
            assert (v.leafLevel()==0)==(speed<=.5);
            assert v.leafLevel()>=last && v.leafLevel()<=.9;
            assert v.leafLevel()==new Wind(0,-speed).leafLevel();
            assert v.rustles()==(speed>=2.5);
            assert (v.creakChance()>0)==(speed>5);
            last=v.leafLevel();
        }
        var breeze=new Wind(2.5,0);
        assert breeze.audioLevel(50)==0 && breeze.leafLevel()>0 && breeze.leafLevel()<.15;
        for(boolean timeout:new boolean[]{false,true}){
            filter.receive(9,0);
            for(int i=0;i<50;i++)filter.advance();
            assert filter.leafLevel()>.85;
            if(!timeout)filter.receive(0,0);
            for(int i=0;i<(timeout?100:30);i++)filter.advance();
            assert filter.connected()!=timeout && filter.leafLevel()==0;
        }
        System.out.println("Leaf levels, one-shot thresholds, sync and timeout passed");
    }
}
