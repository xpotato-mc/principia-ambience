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

    static String seasonal(String id,int day,boolean snow) {
        if (snow) return "-";
        if (day<1 || day>96) return id;
        boolean allowed=switch(id) {
            case "abura","higurashi","ash" -> day>=25 && day<=48;
            case "bell" -> day>=41 && day<=72;
            case "field" -> day>=25 && day<=72;
            case "bush" -> day>=17 && day<=56;
            default -> false;
        };
        return allowed?id:"-";
    }

    static boolean known(String biome) { return RULES.containsKey(biome); }
    static String select(String biome,long hour) {
        String[] row=RULES.get(biome);
        if (row==null) return "-";
        return row[hour<11000 ? 1 : hour<13500 ? 2 : hour<22500 ? 3 : 4];
    }
}
