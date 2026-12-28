package net.xpotato.ambience;
import java.util.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/** Optional server data-pack tags identify species whose entities provide their own audio. */
final class LocalVoices {
    private final Map<String,TagKey<EntityType<?>>> tags=new HashMap<>();
    private final Map<String,Long> until=new HashMap<>();
    boolean owns(ClientLevel world,int cx,int cy,int cz,String id) {
        if(id.equals("-")) return false;
        boolean tagged=!Boolean.getBoolean("ambience.disable.strata");
        EntityType<?> vanilla=id.equals("wolf") ? EntityType.WOLF : id.equals("fox") ? EntityType.FOX : null;
        if(!tagged && vanilla==null) return false;
        long now=world.getGameTime();
        Long end=until.get(id);
        if(end!=null && end-now>140)return true;
        var tag=tags.computeIfAbsent(id,k->TagKey.create(Registries.ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath("ambience","voices/"+k)));
        var bounds=new AABB(cx-25,cy-25,cz-25,cx+25,cy+25,cz+25);
        boolean present=!world.getEntitiesOfClass(LivingEntity.class,bounds,
            e->e.isAlive() && (e.getType()==vanilla || (tagged && e.getType().is(tag))) && e.distanceToSqr(cx+.5,cy+.5,cz+.5)<=576).isEmpty();
        if(present){
            if(end==null && Boolean.getBoolean("ambience.trace")) System.out.println("Ambience local voice "+id);
            until.put(id,now+160);return true;
        }
        if(end!=null && now<end)return true;
        until.remove(id);
        return false;
    }
}
