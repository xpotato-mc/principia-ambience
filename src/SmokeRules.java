package net.xpotato.ambience;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Client-side art direction. No synchronized fuel or combustion state is assumed. */
public final class SmokeRules {
    enum Mode { AUTO, WHITE, BLACK, NONE }
    private static final Map<String,Mode> rules=load(Path.of("config","ambience-smoke.txt"));
    static Map<String,Mode> load(Path path) {
        Map<String,Mode> result=new HashMap<>();
        if(!Files.isRegularFile(path)) return result;
        try {
            for(String line:Files.readAllLines(path)) {
                String[] pair=line.split("#",2)[0].trim().split("=",2);
                if(pair.length!=2)continue;
                try { result.put(pair[0].trim(),Mode.valueOf(pair[1].trim().toUpperCase(Locale.ROOT))); }
                catch(IllegalArgumentException invalid){System.err.println("Ambience: invalid smoke mode for "+pair[0]);}
            }
        } catch(java.io.IOException e){System.err.println("Ambience smoke: "+e);}
        return result;
    }
    static Mode setting(String kind,String dimension,int x,int y,int z) {
        return rules.getOrDefault(dimension+" "+x+" "+y+" "+z,rules.getOrDefault(kind,Mode.AUTO));
    }
    static Mode choose(Mode setting,boolean soul,boolean rain,boolean coal,boolean camp) {
        if(setting!=Mode.AUTO)return setting;
        if(soul)return Mode.NONE;
        if(rain)return Mode.WHITE;
        if(coal)return Mode.BLACK;
        return camp?Mode.WHITE:Mode.NONE;
    }
}
