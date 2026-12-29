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
    private static final class ClientSettings {
        static void register(net.neoforged.fml.ModContainer container){
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.LevelEvent.Unload e)->{
                if(e.getLevel().isClientSide()) Suspension.clear();
            });
            container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                (mod,parent)->new VisualScreen(parent));
        }
    }
    public WeatherLink(IEventBus bus, net.neoforged.fml.ModContainer container) {
        if(net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) ClientSettings.register(container);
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
    record Date(int day) implements CustomPacketPayload {
        static final Type<Date> ID=new Type<>(ResourceLocation.fromNamespaceAndPath("principia_ambience","calendar"));
        static final StreamCodec<RegistryFriendlyByteBuf,Date> CODEC=StreamCodec.of(
            (buf,v)->buf.writeByte(v.day),buf->new Date(buf.readUnsignedByte()));
        @Override public Type<Date> type(){return ID;}
    }
    record Climate(float degrees,float humidity) implements CustomPacketPayload {
        static final Type<Climate> ID=new Type<>(ResourceLocation.fromNamespaceAndPath("principia_ambience","climate"));
        static final StreamCodec<RegistryFriendlyByteBuf,Climate> CODEC=StreamCodec.of(
            (buf,v)->{buf.writeFloat(v.degrees);buf.writeFloat(v.humidity);},
            buf->new Climate(buf.readFloat(),buf.readFloat()));
        @Override public Type<Climate> type(){return ID;}
    }
    private static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Climate.ID,Climate.CODEC,(msg,ctx)->{
            if(ctx.player().level() instanceof Wind.Receiver receiver)
                receiver.ambience$climate(msg.degrees,msg.humidity);
        });
        event.registrar("1").optional().playToClient(Date.ID,Date.CODEC,(msg,ctx)->{
            if(ctx.player().level() instanceof Wind.Receiver receiver && msg.day>=1 && msg.day<=96)
                receiver.ambience$date(msg.day);
        });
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
    private static boolean calendarAvailable=true;
    private static Method calendar,dayOfYear;
    private static void sendDate(ServerPlayer player) {
        if (!calendarAvailable || player.tickCount%20!=0 || !NetworkRegistry.hasChannel(player.connection,Date.ID.id())) return;
        try {
            if (calendar==null) {
                dayOfYear=Class.forName("dev.xpotato.mc.weather.WorldCalendar").getMethod("dayOfYear");
                calendar=Class.forName("dev.xpotato.mc.weather.WeatherMod").getMethod("calendar",ServerLevel.class);
            }
            Optional<?> result=(Optional<?>)calendar.invoke(null,player.serverLevel());
            if(result.isPresent()) PacketDistributor.sendToPlayer(player,new Date((int)dayOfYear.invoke(result.get())));
        } catch (ReflectiveOperationException | LinkageError failure) {
            calendarAvailable=false;
            System.err.println("Ambience calendar unavailable: "+failure);
        }
    }
    private static Method kelvin,rh;
    private static boolean climateAvailable=true;
    private static void sendClimate(ServerPlayer player,Object air) {
        if (!climateAvailable || player.tickCount%20!=0 || !NetworkRegistry.hasChannel(player.connection,Climate.ID.id())) return;
        try {
            if (rh==null) {
                kelvin=air.getClass().getMethod("kelvin");
                rh=air.getClass().getMethod("relativeHumidity");
            }
            PacketDistributor.sendToPlayer(player,new Climate((float)((double)kelvin.invoke(air)-273.15),
                ((Number)rh.invoke(air)).floatValue()));
        } catch (ReflectiveOperationException | LinkageError failure) {
            climateAvailable=false;
            System.err.println("Ambience climate unavailable: "+failure);
        }
    }
    private static Access access;
    private static boolean checked;
    private static void after(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount%10!=0) return;
        if (!checked) {access=Access.locate();checked=true;}
        if (access!=null) sendDate(player);
        if (access==null || !NetworkRegistry.hasChannel(player.connection,Flow.ID.id())) return;
        try {
            Optional<?> result=(Optional<?>)access.sample.invoke(null,player.serverLevel(),player.blockPosition());
            Object a=result.orElse(null);
            if(a!=null) sendClimate(player,a);
            Flow flow=a==null ? new Flow(0,0) : new Flow(((Number)access.east.invoke(a)).floatValue(),
                ((Number)access.south.invoke(a)).floatValue());
            PacketDistributor.sendToPlayer(player,flow);
        } catch (ReflectiveOperationException failure) {
            System.err.println("Ambience Weather link stopped: "+failure);
            access=null;
        }
    }
}
