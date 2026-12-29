package net.xpotato.ambience.mixin;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.PackRepository;
import net.xpotato.ambience.FirePack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PackRepository.class)
abstract class FirePackMixin {
    @Inject(method="openAllSelected",at=@At("RETURN"),cancellable=true)
    private void ambience$append(CallbackInfoReturnable<List<PackResources>> ci){
        var game=Minecraft.getInstance();
        if(game==null || game.getResourcePackRepository()!=(Object)this)return;
        FirePack overlay=new FirePack();
        if(overlay.empty())return;
        List<PackResources> packs=new ArrayList<>(ci.getReturnValue());
        int index=0;
        while(index<packs.size()){
            String key=packs.get(index).packId();
            if(key.startsWith("file/") || key.startsWith("server/"))break;
            index++;
        }
        packs.add(index,overlay);
        ci.setReturnValue(packs);
    }
}
