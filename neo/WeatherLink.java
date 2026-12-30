package net.xpotato.ambience;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod("principia_ambience")
public final class WeatherLink {
    private static final class ClientSettings {
        static void register(net.neoforged.fml.ModContainer container){
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.LevelEvent.Unload e)->{
                if(e.getLevel().isClientSide()) Suspension.clear();
            });
            if (net.neoforged.fml.ModList.get().isLoaded("principia_weather")) {
                try {
                    Class.forName("dev.xpotato.mc.weather.LocalWeatherEvent",false,WeatherLink.class.getClassLoader());
                    WeatherListener.install();
                    try {
                        Class.forName("dev.xpotato.mc.weather.HorizonEvent",false,WeatherLink.class.getClassLoader());
                        HorizonListener.install();
                    } catch (ClassNotFoundException previousVersion) { /* Local wind only. */ }
                } catch (ClassNotFoundException oldWeather) {
                    System.err.println("Ambience: Weather 0.1.4-dev or newer required for weather effects");
                }
            }
            container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                (mod,parent)->new VisualScreen(parent));
        }
    }
    public WeatherLink(net.neoforged.fml.ModContainer container) {
        if(net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) ClientSettings.register(container);
    }
}
