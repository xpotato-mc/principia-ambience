package net.xpotato.ambience;
import java.nio.file.*;
import java.util.zip.ZipFile;
import static net.xpotato.ambience.SmokeRules.Mode.*;

public class HeatCheck {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception {
        check(SmokeRules.choose(AUTO,false,true,true,true)==WHITE);
        check(SmokeRules.choose(AUTO,false,false,true,true)==BLACK);
        check(SmokeRules.choose(AUTO,false,false,false,false)==NONE);
        check(SmokeRules.choose(AUTO,true,true,false,true)==NONE);
        check(SmokeRules.choose(BLACK,true,true,false,true)==BLACK);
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
