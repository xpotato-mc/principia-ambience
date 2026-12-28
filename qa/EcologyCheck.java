package net.xpotato.ambience;
import java.nio.file.*;
public class EcologyCheck {
    static void check(String actual,String expected){
        if(!actual.equals(expected))throw new AssertionError(actual+" expected "+expected);
    }
    public static void main(String[] args)throws Exception{
        for(String[] row:new String[][]{{"toratsugumi","dark_forest","18000"},{"sankocho","dark_forest","500"},{"yotaka","windswept_forest","13000"},{"oruri","river","1000"},{"kibitaki","birch_forest","3000"}}){
            String target=row[0], site="minecraft:"+row[1];
            int time=Integer.parseInt(row[2]);
            java.util.function.Predicate<String> others=id->!target.equals(id);
            for(int day:new int[]{0,16,17,48,49}){
                check(Ecology.pick(site,time,day,true,false,false,Double.NaN,Double.NaN,false,"-",others),
                    day==0 || day==17 || day==48 ? target : "-");
            }
            check(Ecology.pick(site,time,30,true,true,false,-2,.8,false,"-",others),"-");
            check(Ecology.pick(site,time,30,true,false,false,20,.8,true,"-",others),"-");
            check(Ecology.pick(site,(time+12000)%24000,30,true,false,false,20,.8,false,"-",others),"-");
            check(Ecology.pick(site,time,30,true,false,false,20,.8,false,"-",id->true),"-");
        }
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
        check(Ecology.animal(woods,22500,0,false,false,absent,absent,false,"woodpigeon",v->!v.equals("blackbird")),"blackbird");
        check(Ecology.animal(woods,1000,75,false,false,22,.6,false,"-",v->!v.equals("greattit")),"greattit");
        check(Ecology.animal(fen,15000,0,false,false,absent,absent,false,"-",v->!Ecology.frog(v)),"-");
        check(Ecology.animal(fen,15000,0,false,true,absent,absent,false,"toad",v->!v.equals("treefrog")),"treefrog");
        check(Ecology.animal(fen,15000,30,false,true,11,.9,false,"-"),"-");
        check(Ecology.animal("minecraft:plains",2000,0,false,false,absent,absent,false,"woodpigeon",v->!v.equals("dove")),"dove");
        check(Ecology.animal("minecraft:beach",6500,0,false,false,absent,absent,false,"-",v->!v.equals("plover")),"plover");
        check(Ecology.animal("minecraft:beach",6500,0,false,false,absent,absent,true,"-"),"-");
        check(Ecology.animal("minecraft:dark_forest",16500,0,false,false,absent,absent,false,"-",v->!v.equals("owl")),"owl");
        check(Ecology.animal("minecraft:taiga",9500,0,false,false,absent,absent,false,"-",v->!v.equals("willowtit")),"willowtit");
        check(Ecology.animal(fen,15000,0,false,true,absent,absent,true,"treefrog",v->!v.equals("toad")),"toad");
        check(Ecology.animal(woods,9400,2,false,false,20,.6,false,"-",v->!v.equals("bluetit")),"bluetit");
        check(Ecology.animal(woods,22500,2,false,false,20,.6,false,"blackbird",v->!v.equals("woodpigeon")),"woodpigeon");
        check(Ecology.animal("minecraft:river",7500,2,false,false,20,.6,false,"-",v->!v.equals("warbler")),"warbler");
        check(Ecology.animal("minecraft:meadow",7500,2,false,false,20,.6,false,"-",v->!v.equals("cuckoo")),"cuckoo");
        for(String id:"wolf fox deer uguisu lessercuckoo turtledove crossbill nuthatch drum toucan coqui howler gull tern scops nightjar minmin tsukutsuku kuma matsu kane emma mejiro umineko toratsugumi yotaka sankocho oruri kibitaki isohiyo mozu".split(" ")){
            boolean found=false;
            outer:for(String row:Files.readAllLines(Path.of("minecraft.csv"))){
                String key=row.split(",")[0];
                for(int day:new int[]{35,45,50})for(int hour=0;hour<24000;hour+=1000){
                    String picked=Ecology.pick(key,hour,day,true,false,true,22,.7,false,"-",v->!v.equals(id));
                    if(picked.equals(id)){found=true;break outer;}
                }
            }
            if(!found || Ecology.gain(id)<=0)throw new AssertionError(id);
        }
        check(Ecology.pick("minecraft:snowy_taiga",18000,75,true,true,false,-7,.65,false,"-",v->false),"wolf");
        check(Ecology.pick("minecraft:snowy_taiga",18000,75,true,true,false,-7,.65,false,"-",v->v.equals("wolf")),"-");
        check(Ecology.pick("minecraft:snowy_taiga",18000,75,false,true,false,-7,.65,false,"-",v->false),"-");
        for(int i=0;i<10;i++){
            boolean glow=Ecology.fireflies(i==1?woods:fen,i==2?6200:15000,i==3?83:i==9?0:30,i!=4,i==5,i==6?8:21,i==7?.2:.8,i==8?6:1);
            if(glow!=(i==0||i==9))throw new AssertionError(i);
        }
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
