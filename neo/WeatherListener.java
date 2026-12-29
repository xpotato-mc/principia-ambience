package net.xpotato.ambience;

import dev.xpotato.mc.weather.LocalWeatherEvent;
import net.neoforged.neoforge.common.NeoForge;

// Loaded only on clients with the Weather event API.
final class WeatherListener {
    static void install() {
        NeoForge.EVENT_BUS.addListener(WeatherListener::receive);
    }

    private static void receive(LocalWeatherEvent event) {
        if (!(event.level instanceof Wind.Receiver receiver)) return;
        receiver.ambience$receive(event.east,event.south);
        if (event.day != 0) {
            receiver.ambience$date(event.day);
            if (Float.isFinite(event.degrees) && Float.isFinite(event.humidity))
                receiver.ambience$climate(event.degrees,event.humidity);
        }
    }
}
