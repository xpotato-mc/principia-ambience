package net.xpotato.ambience;

import dev.xpotato.mc.weather.HorizonEvent;
import net.neoforged.neoforge.common.NeoForge;

final class HorizonListener {
    static void install() { NeoForge.EVENT_BUS.addListener(HorizonListener::receive); }
    private static void receive(HorizonEvent e) {
        if (!(e.level instanceof Wind.Receiver receiver)) return;
        var sky=receiver.ambience$horizon();
        for(int i=0;i<8;i++) sky.target(i,e.cover(i),e.rain(i));
        sky.receive(e.present,e.approaching,e.snow);
    }
}
