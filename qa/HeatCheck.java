package net.xpotato.ambience;
import java.nio.file.*;
import java.util.zip.ZipFile;
import static net.xpotato.ambience.SmokeRules.Mode.*;

public class HeatCheck {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception {
        check(SmokeRules.choose(AUTO,false,true,true,NONE)==WHITE);
        check(SmokeRules.choose(AUTO,false,false,true,NONE)==BLACK);
        check(SmokeRules.choose(AUTO,false,false,false,NONE)==NONE);
        check(SmokeRules.choose(AUTO,true,true,false,NONE)==NONE);
        check(SmokeRules.choose(BLACK,true,true,false,NONE)==BLACK);
        for(var mode:new SmokeRules.Mode[]{VIOLET,WHITE,GRAY}){
            check(SmokeRules.choose(AUTO,false,false,false,mode)==mode);
            check(SmokeRules.choose(NONE,false,false,false,mode)==NONE);
            check(SmokeRules.choose(AUTO,false,false,true,mode)==BLACK);
        }
        for(int i=0;i<1000;i++){
            double a=i/1000.;
            check(Plume.height(a)<Plume.height(a+.001));
            check(Plume.width(a)<Plume.width(a+.001));
            check(Plume.strength(a)>=0 && Plume.strength(a)<=1);
        }
        check(Plume.opacityScale(1)==238 && Plume.opacityScale(0)==268);
        check(Plume.opacityScale(.5)>Plume.opacityScale(1));
        check(Plume.height(1)==24 && Plume.strength(1)==0);
        check(Plume.bend(0)==0 && Plume.bend(20)>Plume.bend(5));
        if(args.length==0)return;
        Path dir=Path.of(args[0]);
        VesperPack.create(dir);
        Path output=dir.resolve(VesperPack.OUTPUT);
        var time=Files.getLastModifiedTime(output);
        VesperPack.create(dir);
        check(time.equals(Files.getLastModifiedTime(output)));
        try(var z=new ZipFile(output.toFile())){
            String code=new String(z.getInputStream(z.getEntry("shaders/world0/composite.fsh")).readAllBytes());
            check(code.contains("hotAir(vesperHeat3") && z.getEntry("LICENSE")!=null);
        }
        System.out.println("HeatCheck OK");
    }
}
