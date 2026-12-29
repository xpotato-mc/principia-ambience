package net.xpotato.ambience;

import java.util.Properties;

public class VisualCheck {
    public static void main(String[] args){
        for(int radius:new int[]{8,24,48,128,256}){
            if(Visuals.fade(0,radius)!=1 || Visuals.fade(radius*radius,radius)!=0)throw new AssertionError();
            double last=1;
            for(int i=0;i<=radius*10;i++){
                double value=Visuals.fade(i*i*.01,radius);
                if(!(value<=last && value>=0))throw new AssertionError();
                last=value;
            }
        }
        var p=new Properties();
        for(String input:new String[]{"-1","0","900","bad"}){
            p.setProperty("flameDistance",input);
            int value=Visuals.read(p,"flameDistance",24,8,48);
            if(value!=(input.equals("bad")?24:input.equals("900")?48:8))throw new AssertionError();
        }
        System.out.println("VisualCheck OK");
    }
}
