package net.xpotato.ambience;

import java.nio.file.*;
import java.util.Properties;
import static net.xpotato.ambience.Visuals.Feature.*;

// Run with -ea from a fresh temporary directory, never in the game folder.
public final class PreferencesCheck {
    public static void main(String[] args)throws Exception {
        Path file=Path.of("config","principia-ambience.properties");
        if(args.length==0){
            Files.createDirectory(file.getParent());
            Files.writeString(file,"flameDistance=32\nsignalDistance=144\nunknown=keep\n");
            assert Visuals.windVolume==50 && Visuals.flames==32 && Visuals.signal==144;
            var all=Visuals.copy();
            assert all.size()==22 && SOFT_BASS.on();
            for(var item:values()){
                var one=all.clone();
                one.remove(item);
                assert Visuals.save(32,144,50,one);
                one.clear();
                for(var other:values())assert other.on()==(item!=other);
            }
            all.remove(FIRE_MESH); all.remove(SOFT_BASS); all.remove(SPARKS);
            assert Visuals.save(28,160,20,all);
        }else{
            assert Visuals.windVolume==20 && Visuals.flames==28 && Visuals.signal==160;
            assert !FIRE_MESH.on() && !SOFT_BASS.on() && !SPARKS.on();
            assert SMOKE_FX.on() && SIGNAL_FX.on() && BURN.on() && SNAP_FX.on();
            var p=new Properties();
            try(var in=Files.newInputStream(file)){p.load(in);}
            assert "keep".equals(p.getProperty("unknown"));
            assert "false".equals(p.getProperty("flame"));
        }
        System.out.println("Preferences OK");
    }
}
