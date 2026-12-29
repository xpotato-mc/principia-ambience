package net.xpotato.ambience;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

public final class Visuals {
    static final Path FILE=Path.of("config","principia-ambience.properties");
    static int flames=24, signal=128;
    static {
        if(Files.isRegularFile(FILE))try(var in=Files.newInputStream(FILE)){
            var p=new Properties();p.load(in);
            flames=read(p,"flameDistance",24,8,48);
            signal=read(p,"signalDistance",128,32,256);
        }catch(IOException|IllegalArgumentException ex){System.err.println("Ambience: "+ex);}
    }
    static int read(Properties p,String key,int fallback,int min,int max){
        try{return Math.clamp(Integer.parseInt(p.getProperty(key,"").trim()),min,max);}
        catch(NumberFormatException e){return fallback;}
    }
    static boolean save(int f,int s){
        try {
            Files.createDirectories(FILE.getParent());
            Path tmp=Files.createTempFile(FILE.getParent(),"ambience",".tmp");
            try {
                Files.writeString(tmp,"flameDistance="+f+"\nsignalDistance="+s+"\n");
                Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);
            }finally{Files.deleteIfExists(tmp);}
            flames=f;signal=s;return true;
        }catch(IOException e){System.err.println("Ambience: "+e);return false;}
    }
    static double fade(double sq,int radius){
        double k=Math.max(0,Math.min(1,(radius*(double)radius-sq)/(.36*radius*radius)));
        return k*k*(3-2*k);
    }
}
