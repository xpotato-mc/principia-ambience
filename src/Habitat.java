package net.xpotato.ambience;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Habitat {
    private static final Map<String,String[]> RULES = new HashMap<>();
    static {
        load("minecraft");
        if (!Boolean.getBoolean("ambience.disable.strata")) load("strata");
    }

    private static void load(String namespace) {
        try (var input = Habitat.class.getResourceAsStream("/ambience-profiles/"+namespace+".csv")) {
            if (input == null) return;
            try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                reader.readLine();
                for (String line; (line=reader.readLine())!=null;) {
                    String[] row=line.split(",");
                    if (row.length==5 && row[0].startsWith(namespace+":")) RULES.put(row[0],row);
                }
            }
        } catch (IOException ex) {
            System.err.println("Ambience: failed to read "+namespace+" profiles");
        }
    }

    static String select(String biome,long hour) {
        String[] row=RULES.get(biome);
        if (row==null) return "-";
        return row[hour<11000 ? 1 : hour<13500 ? 2 : hour<22500 ? 3 : 4];
    }
}
