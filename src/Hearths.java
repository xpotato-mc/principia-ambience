package net.xpotato.ambience;

import java.util.Arrays;

/** Fixed-size nearest selection. Keep a surviving fire on its own playback channel. */
final class Hearths<T> {
    static final int LIMIT=8;
    private final Object[] nearest=new Object[LIMIT], owners=new Object[LIMIT];
    private final int[] distances=new int[LIMIT], slots=new int[LIMIT];
    private final boolean[] soul=new boolean[LIMIT], used=new boolean[LIMIT];
    private int size;
    void clear(){size=0;Arrays.fill(nearest,null);}
    void offer(T key,int distance,boolean blue){
        int at=size;
        while(at>0 && distances[at-1]>distance)at--;
        if(at==LIMIT)return;
        if(size<LIMIT)size++;
        for(int i=size-1;i>at;i--){
            distances[i]=distances[i-1];nearest[i]=nearest[i-1];soul[i]=soul[i-1];
        }
        nearest[at]=key;distances[at]=distance;soul[at]=blue;
    }
    void assign(){
        Arrays.fill(used,false);
        Arrays.fill(slots,-1);
        for(int i=0;i<size;i++)for(int k=0;k<LIMIT;k++){
            if(nearest[i].equals(owners[k])){slots[i]=k;used[k]=true;break;}
        }
        for(int i=0;i<size;i++)if(slots[i]<0)for(int k=0;k<LIMIT;k++)if(!used[k]){
            slots[i]=k;owners[k]=nearest[i];used[k]=true;break;
        }
        for(int k=0;k<LIMIT;k++)if(!used[k])owners[k]=null;
    }
    int size(){return size;}
    int slot(int i){return slots[i];}
    int distance(int i){return distances[i];}
    boolean blue(int i){return soul[i];}
    @SuppressWarnings("unchecked") T key(int i){return (T)nearest[i];}
    static float rate(int k){return 1f+(k%2==0?1:-1)*((k+1)/2)*.008f;}
    float trim(float open){
        double power=open*open;
        for(int i=0;i<size;i++){
            float gain=Mix.distance(distances[i]);
            power+=gain*gain;
        }
        return (float)(1/Math.sqrt(Math.max(1,power)));
    }
}
