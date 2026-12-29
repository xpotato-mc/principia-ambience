import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.xpotato.ambience.Wind;

public class TestLocal {
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void main(String[] args) throws Exception {
        Class<?> cls=Class.forName("dev.xpotato.mc.weather.WeatherSync$Local");
        var ctor=cls.getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        var field=cls.getDeclaredField("CODEC");
        field.setAccessible(true);
        StreamCodec codec=(StreamCodec)field.get(null);
        for(int day:new int[]{0,1,96}) {
            var b=new RegistryFriendlyByteBuf(Unpooled.buffer(),null);
            Object sent=ctor.newInstance(-3f,4f,day==0?Float.NaN:23f,day==0?Float.NaN:0.4f,day);
            codec.encode(b,sent);
            if(b.readableBytes()!=(day==0?9:17)||!sent.equals(codec.decode(b))||b.isReadable())throw new AssertionError();
            b.release();
        }
        var f=new Wind.Filter();
        f.receive(-3,4);
        var v=f.advance();
        if(!f.connected()||v.east()>=0||v.south()<=0)throw new AssertionError();
        for(int i=0;i<120;i++)f.advance();
        if(f.connected()||f.advance().speed()!=0)throw new AssertionError();
        System.out.println("PASS local codec, calendar bounds, wind direction and expiry");
    }
}
