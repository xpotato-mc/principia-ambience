package net.xpotato.ambience;
import java.nio.file.*;
public class EcologyCheck {
    static void check(String actual,String expected){
        if(!actual.equals(expected))throw new AssertionError(actual+" expected "+expected);
    }
    public static void main(String[] args)throws Exception{
        double absent=Double.NaN;
        String woods="minecraft:forest",jungle="minecraft:jungle",fen="minecraft:swamp";
        check(Ecology.insect(woods,1000,80,false,20,.6),"-");
        check(Ecology.insect(woods,1000,0,false,absent,absent),"abura");
        check(Ecology.insect(jungle,1000,80,false,25,.6),"abura");
        check(Ecology.insect(jungle,1000,80,false,25,.32),"-");
        check(Ecology.insect(jungle,1000,0,false,absent,absent),"abura");
        check(Ecology.insect("minecraft:taiga",11500,0,false,absent,absent),"-");
        check(Ecology.insect("minecraft:taiga",11500,30,false,12,.55),"higurashi");
        check(Ecology.insect("minecraft:savanna",16000,80,false,25,.25),"-");
        check(Ecology.insect("minecraft:savanna",16000,80,false,25,.88),"field");
        check(Ecology.animal(woods,22500,0,false,false,absent,absent,false,"woodpigeon"),"blackbird");
        check(Ecology.animal(woods,1000,75,false,false,22,.6,false,"-"),"greattit");
        check(Ecology.animal(fen,15000,0,false,false,absent,absent,false,"-"),"-");
        check(Ecology.animal(fen,15000,0,false,true,absent,absent,false,"toad"),"treefrog");
        check(Ecology.animal(fen,15000,30,false,true,11,.9,false,"-"),"-");
        check(Ecology.animal("minecraft:plains",2000,0,false,false,absent,absent,false,"woodpigeon"),"dove");
        check(Ecology.animal("minecraft:beach",6500,0,false,false,absent,absent,false,"-"),"plover");
        check(Ecology.animal("minecraft:beach",6500,0,false,false,absent,absent,true,"-"),"-");
        check(Ecology.animal("minecraft:dark_forest",16500,0,false,false,absent,absent,false,"-"),"owl");
        check(Ecology.animal("minecraft:taiga",9500,0,false,false,absent,absent,false,"-"),"willowtit");
        check(Ecology.animal(fen,15000,0,false,true,absent,absent,true,"treefrog"),"toad");
        check(Ecology.animal(woods,9400,2,false,false,20,.6,false,"-"),"bluetit");
        check(Ecology.animal(woods,22500,2,false,false,20,.6,false,"blackbird"),"woodpigeon");
        check(Ecology.animal("minecraft:river",7500,2,false,false,20,.6,false,"-"),"warbler");
        check(Ecology.animal("minecraft:meadow",7500,2,false,false,20,.6,false,"-"),"cuckoo");
        for(String ns:new String[]{"minecraft","strata"})for(String row:Files.readAllLines(Path.of(ns+".csv"))){
            String id=row.split(",")[0];
            for(int d=0;d<=96;d++)for(int t=0;t<24000;t+=500){
                check(Ecology.insect(id,t,d,true,27,.95),"-");
                check(Ecology.animal(id,t,d,true,true,27,.95,false,"-"),"-");
                if(id.startsWith("strata:") && Boolean.getBoolean("ambience.disable.strata")){
                    check(Ecology.insect(id,t,d,false,27,.95),"-");
                    check(Ecology.animal(id,t,d,false,true,27,.95,false,"-"),"-");
                }
            }
        }
        System.out.println("PASS Ecology");
    }
}
