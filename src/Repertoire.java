package net.xpotato.ambience;
import java.util.*;
import java.util.random.RandomGenerator;

/** One independent shuffled deck per species and client world. */
final class Repertoire {
    private final Map<String,Deck> decks=new HashMap<>();
    private final RandomGenerator rng;
    Repertoire(RandomGenerator rng){this.rng=rng;}
    String next(String species) {
        Deck d=decks.computeIfAbsent(species,id->new Deck(id.equals("owl")?4:3));
        return species+"_"+d.draw(rng);
    }
    private static final class Deck {
        final int[] order;
        int cursor;
        Deck(int n){order=new int[n];for(int i=0;i<n;i++)order[i]=i;cursor=n;}
        int draw(RandomGenerator rng){
            int n=order.length;
            if(cursor==n){
                int previous=order[n-1],first=order[0];
                boolean initial=!used;
                do {
                    for(int i=n-1;i>0;i--){
                        int j=rng.nextInt(i+1),a=order[i];order[i]=order[j];order[j]=a;
                    }
                } while(!initial && (order[0]==previous || order[0]==first));
                cursor=0;used=true;
            }
            return order[cursor++];
        }
        boolean used;
    }
}
