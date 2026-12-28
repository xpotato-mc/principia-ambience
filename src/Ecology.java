package net.xpotato.ambience;

/** Game tuning, not inferred biological ranges. Missing climate values use local cues. */
final class Ecology {
    enum Zone { HUMID, DRY, COOL, TEMPERATE }
    static Zone zone(String id) {
        return switch(id) {
            case "minecraft:jungle","minecraft:sparse_jungle","minecraft:bamboo_jungle","minecraft:mangrove_swamp" -> Zone.HUMID;
            case "minecraft:savanna","minecraft:savanna_plateau","minecraft:windswept_savanna","minecraft:wooded_badlands" -> Zone.DRY;
            case "minecraft:taiga","minecraft:old_growth_pine_taiga","minecraft:old_growth_spruce_taiga",
                "minecraft:windswept_forest","minecraft:windswept_hills","minecraft:meadow",
                "strata:montane_forest","strata:mountain_stream","strata:upland_lake" -> Zone.COOL;
            default -> Zone.TEMPERATE;
        };
    }
    static String insect(String biome,long hour,int day,boolean frozen,double temp,double humidity) {
        if(frozen || temp<8) return "-";
        String id=Habitat.select(biome,hour);
        return switch(zone(biome)) {
            case HUMID -> (humidity<.42 || temp<14) ? "-" : id;
            case DRY -> id.equals("field") && humidity<.45 ? "-" : id;
            case COOL -> day==0 ? (id.equals("higurashi")?"-":id) : day>=25 && day<=48 ? id : "-";
            case TEMPERATE -> Habitat.seasonal(id,day,false);
        };
    }
    static String animal(String biome,long hour,int day,boolean frozen,boolean water,double temp,double humidity) {
        if(frozen || !Habitat.known(biome)) return "-";
        if(hour>=11500 && hour<19000 && water && (day==0 || day<=48 || zone(biome)==Zone.HUMID)
                && !(temp<12 || humidity<.5)) {
            return switch(biome) {
                case "minecraft:river","minecraft:swamp","minecraft:mangrove_swamp","strata:river_delta" -> "treefrog";
                default -> "-";
            };
        }
        if(hour>4200 && hour<22500) return "-";
        return switch(biome) {
            case "minecraft:forest","minecraft:birch_forest","minecraft:flower_forest","minecraft:cherry_grove",
                "minecraft:old_growth_birch_forest","strata:autumn_woods" -> day>48 ? "-" : "blackbird";
            case "minecraft:plains","minecraft:sunflower_plains","minecraft:meadow" -> "dove";
            default -> "-";
        };
    }
}
