package net.xpotato.ambience;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import dev.xpotato.mc.weather.WeatherGrid;

public final class FlowCheck {
    public static void main(String[] args) {
        var grid=new WeatherGrid(42,"minecraft:overworld");
        var buffer=new RegistryFriendlyByteBuf(Unpooled.buffer(),null);
        var filter=new Wind.Filter();
        for(int i=0;i<1000;i++){
            var w=grid.sample(i*3,-i*8,i*10L);
            var sent=new WeatherLink.Flow((float)w.east(),(float)w.south());
            WeatherLink.Flow.CODEC.encode(buffer,sent);
            if(buffer.readableBytes()!=8) throw new AssertionError();
            var received=WeatherLink.Flow.CODEC.decode(buffer);
            if(!received.equals(sent)) throw new AssertionError();
            buffer.clear();
            filter.receive(received.east(),received.south());
            for(int j=0;j<10;j++) {
                Wind v=filter.advance();
                if(v.speed()>.1 && (v.east()*v.sourceX()+v.south()*v.sourceZ()>=0 ||
                  v.east()*v.dx()+v.south()*v.dz()<=0)) throw new AssertionError();
            }
        }
        int checks=0;
        for(int n=0;n<192;n++){
            var cal=dev.xpotato.mc.weather.WorldCalendar.at(0,0,n);
            WeatherLink.Date.CODEC.encode(buffer,new WeatherLink.Date(cal.dayOfYear()));
            if(buffer.readableBytes()!=1) throw new AssertionError();
            int day=WeatherLink.Date.CODEC.decode(buffer).day();
            buffer.clear();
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
        var climate=new WeatherLink.Climate(18.5f,.61f);
        WeatherLink.Climate.CODEC.encode(buffer,climate);
        if(buffer.readableBytes()!=8 || !WeatherLink.Climate.CODEC.decode(buffer).equals(climate)) throw new AssertionError();
        buffer.release();
        filter.receive(Float.NaN,2);
        for(int i=0;i<150;i++) filter.advance();
        if(filter.advance().speed()!=0) throw new AssertionError();
        System.out.println("PASS: 1000 WeatherGrid payloads, upwind sound, downwind drift, timeout");
    }
}
