package net.xpotato.ambience;
import java.util.*;
public class RepertoireCheck {
    public static void main(String[] args) {
        String[] ids="blackbird dove treefrog plover willowtit woodpigeon cuckoo bluetit greattit warbler toad owl wolf fox deer uguisu lessercuckoo turtledove crossbill nuthatch drum toucan coqui howler gull tern scops nightjar minmin tsukutsuku kuma matsu kane emma mejiro umineko toratsugumi yotaka sankocho oruri kibitaki isohiyo mozu".split(" ");
        var deck=new Repertoire(new Random(4852));
        var previous=new HashMap<String,String>();
        var rounds=new HashMap<String,List<String>>();
        int count=0;
        for(int round=0;round<1000;round++){
            for(String id:ids){
                int n=id.equals("owl")?4:3;
                var used=new ArrayList<String>();
                for(int i=0;i<n;i++){
                    String name=deck.next(id);
                    if(name.equals(previous.put(id,name)) || used.contains(name))throw new AssertionError(name);
                    used.add(name); count++;
                }
                for(int i=0;i<n;i++) if(!used.contains(id+"_"+i))throw new AssertionError(id);
                if(used.equals(rounds.put(id,used)))throw new AssertionError(id);
            }
        }
        if(!Ecology.animal("minecraft:dark_forest",16300,0,false,false,20,.7,false,"-",s->s.equals("owl")).equals("-"))throw new AssertionError();
        if(!Ecology.animal("minecraft:plains",2000,0,false,false,20,.7,false,"-",s->s.equals("dove")).equals("woodpigeon"))throw new AssertionError();
        System.out.println("PASS "+count+" calls; local suppression and alternative species");
    }
}
