package net.xpotato.ambience;

import java.util.EnumSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.xpotato.ambience.Visuals.Feature;
import static net.xpotato.ambience.Visuals.Feature.*;

public final class VisualScreen extends Screen {
    private final Screen parent;
    private int f=Visuals.flames,s=Visuals.signal,wind=Visuals.windVolume,page;
    private final EnumSet<Feature> draft=Visuals.copy();
    private boolean error;
    private static final Feature[][] sections={
        {FIRE_MESH,SMOKE_FX,SIGNAL_FX,SPARKS,HEAT,LIGHT,FIREFLIES,DRIFT,SWAY,SHADER_WIND},
        {BURN,SOFT_BASS,SNAP_FX,WICK_FX,LEAF,STREAM,WIND_AUDIO,RAIN_AUDIO,AIR,INSECTS,WILDLIFE,DAMPING}
    };
    public VisualScreen(Screen parent){super(Component.literal("Principia: Ambience"));this.parent=parent;}
    private Component label(String key){return Component.translatable("ambience.visual."+key);}
    private Component state(Feature item){
        return Component.translatable("ambience.toggle",label(item.key()),label(draft.contains(item)?"on":"off"));
    }
    private void control(String key,int x,int y,int size,Runnable action){
        addRenderableWidget(Button.builder(key.length()==1?Component.literal(key):label(key),b->action.run()).bounds(x,y,size,20).build());
    }
    private void apply(){
        boolean reload=changed(FIRE_MESH)||changed(SOFT_BASS);
        if(!Visuals.save(f,s,wind,draft)){error=true;return;}
        onClose();
        if(reload)Minecraft.getInstance().reloadResourcePacks();
    }
    private boolean changed(Feature item){return draft.contains(item)!=item.on();}
    @Override protected void init(){
        int x=width/2,y=height/2;
        for(int i=0;i<3;i++){
            int tab=i;
            control((page==i?"selected":"tab")+i,x-150+101*i,y-94,98,()->{page=tab;rebuildWidgets();});
        }
        if(page==2){
            for(int sign:new int[]{-1,1}){
                int a=sign<0?x-146:x+118;
                control(sign<0?"-":"+",a,y-35,28,()->f=Math.clamp(f+sign*2,8,48));
                control(sign<0?"-":"+",a,y-9,28,()->s=Math.clamp(s+sign*16,32,256));
            }
        }else{
            int i=0;
            for(Feature item:sections[page]){
                addRenderableWidget(Button.builder(state(item),button->{
                    if(!draft.remove(item))draft.add(item);
                    button.setMessage(state(item));
                }).bounds(x-150+(i%2)*152,y-69+(i/2)*22,148,20).build());
                i++;
            }
        }
        if(page==1){
            control("-",x-146,y+63,28,()->wind=Math.max(0,wind-10));
            control("+",x+118,y+63,28,()->wind=Math.min(100,wind+10));
        }
        control("Reset",x-150,y+91,98,()->{f=24;s=128;wind=Visuals.DEFAULT_WIND;draft.addAll(EnumSet.allOf(Feature.class));rebuildWidgets();});
        control("Cancel",x-49,y+91,98,this::onClose);
        control("Apply",x+52,y+91,98,this::apply);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        super.render(g,mx,my,dt);
        int x=width/2,y=height/2;
        g.drawCenteredString(font,title,x,y-110,0xffdda2);
        if(page==2){
            g.drawCenteredString(font,Component.translatable("ambience.visual.flames",f),x,y-29,0xffffff);
            g.drawCenteredString(font,Component.translatable("ambience.visual.signal",s),x,y-3,0xffffff);
        }
        if(page==1 && !error){
            g.drawCenteredString(font,Component.translatable("ambience.visual.wind_volume",wind+"%"),x,y+69,
                draft.contains(WIND_AUDIO)?0xffffff:0xaaaaaa);
            return;
        }
        String hint=error?"error":changed(FIRE_MESH)||changed(SOFT_BASS)?"reload":"hint"+page;
        g.drawCenteredString(font,label(hint),x,y+71,error?0xff8866:0xd4d4d4);
    }
    @Override public void onClose(){Minecraft.getInstance().setScreen(parent);}
}
