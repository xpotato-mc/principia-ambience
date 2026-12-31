package net.xpotato.ambience;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class Visuals {
    static final Path FILE=Path.of("config","principia-ambience.properties");
    static final int DEFAULT_WIND=50;
    static volatile int windVolume=DEFAULT_WIND;
    static int flames=24, signal=128;
    public enum Feature {
        FIRE_MESH, SMOKE_FX, SIGNAL_FX, SPARKS, HEAT, LIGHT, FIREFLIES, DRIFT, SWAY, SHADER_WIND,
        BURN, SOFT_BASS, SNAP_FX, WICK_FX, LEAF, STREAM, WIND_AUDIO, RAIN_AUDIO, AIR, INSECTS, WILDLIFE, DAMPING;
        public boolean on(){return enabled.contains(this);}
        String key(){return this==FIRE_MESH?"flame":name().toLowerCase(Locale.ROOT);}
    }
    private static final Properties props=new Properties();
    private static volatile EnumSet<Feature> enabled=EnumSet.allOf(Feature.class);
    static EnumSet<Feature> copy(){return enabled.clone();}
    static {
        if(Files.isRegularFile(FILE))try(var in=Files.newInputStream(FILE)){
            props.load(in);
            windVolume=read(props,"windVolume",DEFAULT_WIND,0,100);
            flames=read(props,"flameDistance",24,8,48);
            signal=read(props,"signalDistance",128,32,256);
            for(var item:Feature.values())
                if("false".equalsIgnoreCase(props.getProperty(item.key(),"").trim())) enabled.remove(item);
        }catch(IOException|IllegalArgumentException ex){System.err.println("Ambience: "+ex);}
    }
    static int read(Properties p,String key,int fallback,int min,int max){
        try{return Math.clamp(Integer.parseInt(p.getProperty(key,"").trim()),min,max);}
        catch(NumberFormatException e){return fallback;}
    }
    static boolean save(int f,int s,int wind,EnumSet<Feature> choice){
        wind=Math.clamp(wind,0,100);
        f=Math.clamp(f,8,48);s=Math.clamp(s,32,256);
        Properties next=new Properties(); next.putAll(props);
        next.setProperty("windVolume",""+wind);
        next.setProperty("flameDistance",""+f); next.setProperty("signalDistance",""+s);
        for(var item:Feature.values())next.setProperty(item.key(),""+choice.contains(item));
        try {
            Files.createDirectories(FILE.getParent());
            Path tmp=Files.createTempFile(FILE.getParent(),"ambience",".tmp");
            try {
                try(var out=Files.newOutputStream(tmp)){next.store(out,"Principia: Ambience");}
                Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);
            }finally{Files.deleteIfExists(tmp);}
            windVolume=wind;flames=f;signal=s;enabled=choice.clone();props.putAll(next);return true;
        }catch(IOException e){System.err.println("Ambience: "+e);return false;}
    }
    static double fade(double sq,int radius){
        double k=Math.max(0,Math.min(1,(radius*(double)radius-sq)/(.36*radius*radius)));
        return k*k*(3-2*k);
    }
}
