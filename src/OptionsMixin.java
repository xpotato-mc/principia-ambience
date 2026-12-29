package net.xpotato.ambience.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.xpotato.ambience.VisualScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(OptionsScreen.class)
abstract class OptionsMixin {
    // Let Minecraft centre the footer after a resize or a GUI scale change.
    @ModifyArg(method="init", at=@At(value="INVOKE",
        target="Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;addToFooter(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;"),
        index=0, require=0)
    private LayoutElement ambience$footer(LayoutElement done){
        var row=LinearLayout.horizontal().spacing(8);
        row.addChild(done);
        row.addChild(Button.builder(Component.literal("Ambience"),button ->
            Minecraft.getInstance().setScreen(new VisualScreen((Screen)(Object)this))).width(96).build());
        return row;
    }
}
