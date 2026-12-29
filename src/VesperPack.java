package net.xpotato.ambience;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.zip.*;

final class VesperPack {
    static final String INPUT="Vesper-Shaders-v0.3.2-rc.7-mc1.21.1.zip";
    static final String OUTPUT="Vesper-0.3.2-rc.7-Ambience-dev7.zip";
    private static final String SHA="56e30d1e1c25d5d1c5ff151f1724380369f8390f082a8b4b1243db1ff16fa825";
    private static boolean checked;
    static void discover() {
        if(checked)return;
        checked=true;
        if(Boolean.getBoolean("ambience.disable.vesper") || Boolean.getBoolean("ambience.disableHeat"))return;
        try { create(Path.of("shaderpacks")); }
        catch(Exception e){System.err.println("Ambience: Vesper pack skipped: "+e);}
    }
    private static String snippet(String name)throws Exception {
        try(var in=VesperPack.class.getResourceAsStream("/heat/"+name+".glsl")){
            return new String(in.readAllBytes(),StandardCharsets.UTF_8);
        }
    }
    static void create(Path dir)throws Exception {
        Path base=dir.resolve(INPUT),dest=dir.resolve(OUTPUT);
        if(!Files.isRegularFile(base) || Files.exists(dest) || Files.size(base)>200000)return;
        byte[] zip=Files.readAllBytes(base);
        if(!SHA.equals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(zip))))return;
        Path tmp=Files.createTempFile(dir,"ambience-",".tmp");
        try {
            try(var input=new ZipInputStream(new java.io.ByteArrayInputStream(zip));
                var output=new ZipOutputStream(Files.newOutputStream(tmp))) {
                for(ZipEntry e;(e=input.getNextEntry())!=null;){
                    String path=e.getName();
                    byte[] data=input.readAllBytes();
                    if(path.equals("shaders/world0/composite.fsh")){
                        String s=new String(data,StandardCharsets.UTF_8);
                        s=s.replace("in vec2 uv;",snippet("heat")+"in vec2 uv;")
                           .replace("    float immersion=",snippet("apply")+"    float immersion=");
                        data=s.getBytes(StandardCharsets.UTF_8);
                    }
                    if(path.equals("shaders/lib/occlusion.glsl")){
                        String s="uniform vec4 vesperAmbienceFire;\n"+new String(data,StandardCharsets.UTF_8);
                        data=s.replace("                    fire=max(fire,",snippet("light")+"                    fire=max(fire,").getBytes(StandardCharsets.UTF_8);
                    }
                    output.putNextEntry(new ZipEntry(path));output.write(data);output.closeEntry();
                }
            }
            Files.move(tmp,dest);
            System.out.println("Ambience: created "+dest);
        } finally { Files.deleteIfExists(tmp); }
    }
}
