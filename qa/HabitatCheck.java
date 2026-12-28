package net.xpotato.ambience;

import java.nio.file.*;
import java.util.*;

public class HabitatCheck {
    public static void main(String[] args) throws Exception {
        int n=0;
        int[] hours={0,10999,11000,13499,13500,22499,22500,23999};
        for(String id:List.of("minecraft","strata")){
            var rows=Files.readAllLines(Path.of(id+".csv"));
            for(String line:rows.subList(1,rows.size())){
                String[] a=line.split(",");
                for(int i=0;i<hours.length;i++){
                    String expect=id.equals("strata") && Boolean.getBoolean("ambience.disable.strata") ? "-" : a[i/2+1];
                    if(!Habitat.select(a[0],hours[i]).equals(expect)) throw new AssertionError(line);
                    n++;
                }
            }
        }
        for(String id:List.of("example:forest","strata:unknown","minecraft:missing",""))
            if(!Habitat.select(id,6000).equals("-"))throw new AssertionError(id);
        System.out.println(n+" schedule checks and 4 fallback checks passed");
    }
}
