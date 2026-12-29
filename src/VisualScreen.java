package net.xpotato.ambience;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class VisualScreen extends Screen {
    private final Screen parent;
    private int f=Visuals.flames,s=Visuals.signal;
    private boolean error;
    public VisualScreen(Screen parent){super(Component.literal("Principia: Ambience"));this.parent=parent;}
    private void control(String label,int x,int y,int size,Runnable action){
        addRenderableWidget(Button.builder(label.length()==1?Component.literal(label):Component.translatable("ambience.visual."+label),b->action.run()).bounds(x,y,size,20).build());
    }
    @Override protected void init(){
        int x=width/2,y=height/2;
        for(int sign:new int[]{-1,1}){
            int a=sign<0?x-128:x+100;
            control(sign<0?"-":"+",a,y-35,28,()->f=Math.clamp(f+sign*2,8,48));
            control(sign<0?"-":"+",a,y-9,28,()->s=Math.clamp(s+sign*16,32,256));
        }
        control("Reset",x-128,y+25,80,()->{f=24;s=128;});
        control("Cancel",x-40,y+25,80,this::onClose);
        control("Apply",x+48,y+25,80,()->{if(Visuals.save(f,s))onClose();else error=true;});
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        super.render(g,mx,my,dt);
        int x=width/2,y=height/2;
        g.drawCenteredString(font,title,x,y-60,0xffdda2);
        g.drawCenteredString(font,Component.translatable("ambience.visual.flames",f),x,y-29,0xffffff);
        g.drawCenteredString(font,Component.translatable("ambience.visual.signal",s),x,y-3,0xffffff);
        if(error)g.drawCenteredString(font,Component.translatable("ambience.visual.error"),x,y+52,0xff8866);
    }
    @Override public void onClose(){Minecraft.getInstance().setScreen(parent);}
}
