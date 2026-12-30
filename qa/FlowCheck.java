package net.xpotato.ambience;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import dev.xpotato.mc.weather.WeatherGrid;

public final class FlowCheck {
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void main(String[] args) throws Exception {
        // Weather now owns the combined wind/date/climate packet.
        Class<?> local=Class.forName("dev.xpotato.mc.weather.WeatherSync$Local");
        var ctor=local.getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        var field=local.getDeclaredField("CODEC");
        field.setAccessible(true);
        var codec=(net.minecraft.network.codec.StreamCodec)field.get(null);
        var grid=new WeatherGrid(42,"minecraft:overworld");
        var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),null);
        var filter=new Wind.Filter();
        for(int i=0;i<1000;i++){
            var w=grid.sample(i*3,-i*8,i*10L);
            int date=i%2==0 ? 0 : i%96+1;
            Object sent=ctor.newInstance((float)w.east(),(float)w.south(),
                date==0?Float.NaN:18.5f,date==0?Float.NaN:.61f,date);
            codec.encode(buffer,sent);
            if(buffer.readableBytes()!=(date==0?9:17) || !sent.equals(codec.decode(buffer)) ||
                buffer.isReadable()) throw new AssertionError();
            buffer.clear();
            filter.receive((float)w.east(),(float)w.south());
            for(int j=0;j<10;j++) {
                Wind v=filter.advance();
                if(v.speed()>.1 && v.east()*v.dx()+v.south()*v.dz()<=0) throw new AssertionError();
            }
        }
        int checks=0;
        for(int n=0;n<192;n++){
            var cal=dev.xpotato.mc.weather.WorldCalendar.at(0,0,n);
            int day=cal.dayOfYear();
            if(day!=n%96+1) throw new AssertionError();
            for(String id:new String[]{"abura","higurashi","ash","bush","field","bell"}){
                boolean expected=switch(id){
                    case "bell" -> day>=41 && day<=72;
                    case "bush" -> day>=17 && day<=56;
                    case "field" -> day>=25 && day<=72;
                    default -> cal.season().name().equals("SUMMER");
                };
                if(!Habitat.seasonal(id,day,false).equals(expected?id:"-")
                   || !Habitat.seasonal(id,day,true).equals("-")
                   || !Habitat.seasonal(id,0,false).equals(id)) throw new AssertionError();
                checks++;
            }
        }
        System.out.println("PASS: "+checks+" species/day combinations, snow and fallback");
        buffer.release();
        filter.receive(Float.NaN,2);
        for(int i=0;i<150;i++) filter.advance();
        if(filter.advance().speed()!=0) throw new AssertionError();
        System.out.println("PASS: 1000 WeatherGrid payloads, downwind drift, timeout");
    }
}
