package net.xpotato.ambience;

import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/** Optional S2C bridge. No client classes are linked on a dedicated server. */
@Mod("principia_ambience")
public final class WeatherLink {
    public WeatherLink(IEventBus bus) {
        bus.addListener(WeatherLink::register);
        NeoForge.EVENT_BUS.addListener(WeatherLink::after);
    }
    record Flow(float east,float south) implements CustomPacketPayload {
        static final Type<Flow> ID=new Type<>(ResourceLocation.fromNamespaceAndPath("principia_ambience","flow"));
        static final StreamCodec<RegistryFriendlyByteBuf,Flow> CODEC=StreamCodec.of(
            (buf,v)->{buf.writeFloat(v.east);buf.writeFloat(v.south);},
            buf->new Flow(buf.readFloat(),buf.readFloat()));
        @Override public Type<Flow> type(){return ID;}
    }
    private static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Flow.ID,Flow.CODEC,(msg,ctx)->{
            if(ctx.player().level() instanceof Wind.Receiver receiver)
                receiver.ambience$receive(msg.east,msg.south);
        });
    }

    private record Access(Method sample,Method east,Method south) {
        static Access locate() {
            try {
                Class<?> mod=Class.forName("dev.xpotato.mc.weather.WeatherMod");
                Class<?> air=Class.forName("dev.xpotato.mc.domain.Atmosphere");
                return new Access(mod.getMethod("sample",ServerLevel.class,BlockPos.class),
                    air.getMethod("eastMps"),air.getMethod("southMps"));
            } catch (ClassNotFoundException absent) {return null;}
            catch (ReflectiveOperationException | LinkageError incompatible) {
                System.err.println("Ambience Weather link unavailable: "+incompatible);
                return null;
            }
        }
    }
    private static Access access;
    private static boolean checked;
    private static void after(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount%10!=0) return;
        if (!checked) {access=Access.locate();checked=true;}
        if (access==null || !NetworkRegistry.hasChannel(player.connection,Flow.ID.id())) return;
        try {
            Optional<?> result=(Optional<?>)access.sample.invoke(null,player.serverLevel(),player.blockPosition());
            Object a=result.orElse(null);
            Flow flow=a==null ? new Flow(0,0) : new Flow(((Number)access.east.invoke(a)).floatValue(),
                ((Number)access.south.invoke(a)).floatValue());
            PacketDistributor.sendToPlayer(player,flow);
        } catch (ReflectiveOperationException failure) {
            System.err.println("Ambience Weather link stopped: "+failure);
            access=null;
        }
    }
}
