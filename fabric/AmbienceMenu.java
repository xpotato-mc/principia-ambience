package net.xpotato.ambience;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Loaded only when Mod Menu requests its entrypoints. */
public final class AmbienceMenu implements ModMenuApi {
    @Override public ConfigScreenFactory<VisualScreen> getModConfigScreenFactory(){
        return VisualScreen::new;
    }
}
