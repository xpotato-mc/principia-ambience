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
        check(Ecology.animal(woods,22500,0,false,false,absent,absent),"blackbird");
        check(Ecology.animal(woods,1000,75,false,false,22,.6),"-");
        check(Ecology.animal(fen,15000,0,false,false,absent,absent),"-");
        check(Ecology.animal(fen,15000,0,false,true,absent,absent),"treefrog");
        check(Ecology.animal(fen,15000,30,false,true,11,.9),"-");
        check(Ecology.animal("minecraft:plains",2000,0,false,false,absent,absent),"dove");
        for(String ns:new String[]{"minecraft","strata"})for(String row:Files.readAllLines(Path.of(ns+".csv"))){
            String id=row.split(",")[0];
            for(int d=0;d<=96;d++)for(int t=0;t<24000;t+=500){
                check(Ecology.insect(id,t,d,true,27,.95),"-");
                check(Ecology.animal(id,t,d,true,true,27,.95),"-");
                if(id.startsWith("strata:") && Boolean.getBoolean("ambience.disable.strata")){
                    check(Ecology.insect(id,t,d,false,27,.95),"-");
                    check(Ecology.animal(id,t,d,false,true,27,.95),"-");
                }
            }
        }
        System.out.println("PASS Ecology");
    }
}
