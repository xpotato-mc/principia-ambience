package net.xpotato.ambience;

import java.io.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;

/** Only mount the selected replacements. Never write to a user's resource pack. */
public final class FirePack extends AbstractPackResources {
    private final Map<ResourceLocation,String> entries=new LinkedHashMap<>();
    public FirePack(){
        super(new PackLocationInfo("principia_ambience/fire",Component.literal("Ambience Fire"),PackSource.BUILT_IN,Optional.empty()));
        if(Visuals.Feature.FIRE_MESH.on() && FlameMesh.ACTIVE){
            for(String prefix:List.of("","soul_")){
                add("models/block/"+prefix+"torch.json");
                add("models/block/"+prefix+"wall_torch.json");
                add("blockstates/"+prefix+"fire.json");
                add("textures/block/"+prefix+"campfire_fire.png");
                add("textures/block/"+prefix+"campfire_fire.png.mcmeta");
            }
        }
        if(!Visuals.Feature.SOFT_BASS.on())
            entries.put(ResourceLocation.fromNamespaceAndPath("ambience","sounds/embers0.ogg"),"/fire-original/embers0.ogg");
        if(Boolean.getBoolean("ambience.trace"))System.out.println("Ambience: fire overlay entries="+entries.size());
    }
    private void add(String path){
        entries.put(ResourceLocation.fromNamespaceAndPath("minecraft",path),"/fire-overlay/assets/minecraft/"+path);
    }
    public boolean empty(){return entries.isEmpty();}
    @Override public IoSupplier<InputStream> getRootResource(String... ignored){return null;}
    @Override public IoSupplier<InputStream> getResource(PackType type,ResourceLocation id){
        String path=entries.get(id);
        if(type!=PackType.CLIENT_RESOURCES || path==null)return null;
        return ()->{
            var stream=FirePack.class.getResourceAsStream(path);
            if(stream==null)throw new FileNotFoundException(path);
            return stream;
        };
    }
    @Override public void listResources(PackType type,String ns,String prefix,PackResources.ResourceOutput output){
        if(type!=PackType.CLIENT_RESOURCES)return;
        for(var id:entries.keySet())
            if(ns.equals(id.getNamespace()) && (prefix.isEmpty() || id.getPath().startsWith(prefix+"/")))
                output.accept(id,getResource(type,id));
    }
    @Override public Set<String> getNamespaces(PackType type){
        Set<String> result=new HashSet<>();
        if(type==PackType.CLIENT_RESOURCES)for(var id:entries.keySet())result.add(id.getNamespace());
        return result;
    }
    @Override public void close(){}
}
