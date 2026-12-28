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
    private record Voice(String id,int from,int until,int lastDay,float gain,String habitats) {
        boolean eligible(String key,long hour,int day) {
            boolean time=from<until ? hour>=from && hour<until : hour>=from || hour<until;
            return time && (day<=lastDay || zone(key)==Zone.HUMID) && habitats.contains(" "+key+" ");
        }
    }
    private static final String WOODS=" minecraft:forest minecraft:birch_forest minecraft:flower_forest minecraft:cherry_grove minecraft:old_growth_birch_forest strata:autumn_woods ";
    private static final String PLAIN=" minecraft:plains minecraft:sunflower_plains minecraft:meadow ";
    private static final String TAIGA=" minecraft:taiga minecraft:old_growth_pine_taiga minecraft:old_growth_spruce_taiga minecraft:windswept_forest strata:montane_forest ";
    private static final String NORTH=TAIGA+" minecraft:snowy_taiga ";
    private static final String JUNGLE=" minecraft:jungle minecraft:sparse_jungle minecraft:bamboo_jungle ";
    private static final String SHORE=" minecraft:beach minecraft:stony_shore strata:lagoon strata:salt_marsh ";
    private static final String GRASS=PLAIN+" minecraft:river minecraft:swamp strata:river_delta ";
    private static final Voice[] voices={
        new Voice("oruri",22500,5600,48,.012f," minecraft:river minecraft:old_growth_birch_forest strata:mountain_stream strata:montane_forest "),
        new Voice("kibitaki",22900,6400,48,.011f," minecraft:forest minecraft:birch_forest minecraft:flower_forest minecraft:old_growth_birch_forest strata:autumn_woods "),
        new Voice("isohiyo",0,11300,96,.012f," minecraft:stony_shore strata:lagoon "),
        new Voice("mozu",4000,10900,96,.008f," minecraft:meadow minecraft:sunflower_plains minecraft:plains strata:river_delta "),
        new Voice("toratsugumi",17000,21300,48,.007f," minecraft:dark_forest minecraft:old_growth_birch_forest strata:montane_forest "),
        new Voice("yotaka",12200,16200,48,.010f," minecraft:windswept_forest minecraft:old_growth_pine_taiga strata:montane_forest "),
        new Voice("sankocho",23000,5900,48,.011f," minecraft:forest minecraft:dark_forest minecraft:old_growth_birch_forest strata:montane_forest "),
        new Voice("mejiro",22700,7200,96,.013f," minecraft:cherry_grove minecraft:flower_forest minecraft:forest minecraft:bamboo_jungle strata:autumn_woods "),
        new Voice("umineko",0,12200,96,.013f,SHORE+" minecraft:cold_ocean minecraft:ocean "),
        new Voice("wolf",15300,22000,96,.021f,NORTH),
        new Voice("fox",11500,14900,96,.012f,NORTH+" minecraft:grove "),
        new Voice("deer",10800,15900,72,.015f,WOODS+" minecraft:meadow strata:montane_forest "),
        new Voice("uguisu",22600,6800,48,.018f,WOODS+" minecraft:bamboo_jungle "),
        new Voice("lessercuckoo",23000,8200,48,.016f,WOODS+" strata:montane_forest "),
        new Voice("turtledove",1000,10200,72,.022f,WOODS+" minecraft:bamboo_jungle "),
        new Voice("crossbill",200,10300,96,.014f,NORTH),
        new Voice("nuthatch",3000,9700,96,.014f,NORTH+WOODS),
        new Voice("drum",900,8400,48,.014f,NORTH+WOODS),
        new Voice("toucan",23200,10300,96,.016f,JUNGLE),
        new Voice("coqui",12200,21100,96,.012f,JUNGLE+" minecraft:mangrove_swamp "),
        new Voice("howler",22100,2100,96,.013f,JUNGLE),
        new Voice("gull",300,11900,96,.014f,SHORE+" minecraft:cold_ocean "),
        new Voice("tern",1500,10300,48,.012f,SHORE),
        new Voice("scops",13000,20900,48,.014f,WOODS+" strata:montane_forest "),
        new Voice("nightjar",11600,15200,48,.013f," minecraft:meadow minecraft:plains minecraft:windswept_forest "),
        new Voice("minmin",500,9400,48,.017f,WOODS),
        new Voice("tsukutsuku",3100,11200,56,.016f,WOODS),
        new Voice("kuma",0,5800,48,.014f,WOODS+" minecraft:bamboo_jungle "),
        new Voice("matsu",12000,21300,72,.014f,GRASS),
        new Voice("kane",10500,21700,72,.012f,GRASS+WOODS),
        new Voice("emma",11800,22300,72,.014f,GRASS),
        new Voice("blackbird",22500,4201,48,.030f,WOODS),
        new Voice("dove",22500,4201,96,.030f,PLAIN),
        new Voice("treefrog",11500,19000,48,.017f," minecraft:river minecraft:swamp minecraft:mangrove_swamp strata:river_delta "),
        new Voice("toad",10200,17800,48,.018f," minecraft:swamp minecraft:river strata:river_delta "),
        new Voice("plover",23000,11300,72,.015f," minecraft:beach minecraft:stony_shore strata:lagoon strata:salt_marsh "),
        new Voice("willowtit",0,9800,96,.014f,TAIGA),
        new Voice("woodpigeon",22000,5500,72,.024f,WOODS+PLAIN),
        new Voice("cuckoo",1000,8500,48,.018f,WOODS+" minecraft:meadow minecraft:swamp "),
        new Voice("bluetit",2000,10000,72,.012f,WOODS),
        new Voice("greattit",500,9000,96,.013f,WOODS+TAIGA),
        new Voice("warbler",1000,10600,48,.015f," minecraft:river minecraft:birch_forest minecraft:old_growth_birch_forest strata:mountain_stream strata:upland_lake "),
        new Voice("owl",13800,21500,96,.016f,WOODS+" minecraft:dark_forest ")
    };
    static boolean mammal(String id){return switch(id){case "wolf","fox","deer","howler"->true; default->false;};}
    static boolean northern(String id){return switch(id){case "wolf","fox","crossbill","nuthatch","drum"->true; default->false;};}
    static boolean bug(String id){return switch(id){case "minmin","tsukutsuku","kuma","matsu","kane","emma"->true;default->false;};}
    static boolean fireflies(String biome,long hour,int day,boolean exposed,boolean rain,double temp,double humidity,double speed){
        if(!exposed || rain || speed>3.5 || temp<15 || humidity<.5 || hour<12500 || hour>=19000 || !Habitat.known(biome))return false;
        if(day>0 && (day<17 || day>48) && zone(biome)!=Zone.HUMID)return false;
        return switch(biome){case "minecraft:river","minecraft:swamp","minecraft:mangrove_swamp","strata:river_delta","strata:upland_lake"->true;default->false;};
    }
    static boolean frog(String id){return id.equals("coqui") || id.equals("treefrog") || id.equals("toad");}
    static float gain(String id){
        for(Voice voice:voices) if(voice.id.equals(id))return voice.gain;
        return 0;
    }
    static String animal(String biome,long hour,int day,boolean frozen,boolean water,double temp,double humidity,boolean rain,String previous) {
        return animal(biome,hour,day,frozen,water,temp,humidity,rain,previous,id->false);
    }
    static String animal(String biome,long hour,int day,boolean frozen,boolean water,double temp,double humidity,boolean rain,String previous,java.util.function.Predicate<String> local) {
        return pick(biome,hour,day,!frozen,false,water,temp,humidity,rain,previous,local);
    }
    static String pick(String biome,long hour,int day,boolean outside,boolean snow,boolean water,double temp,double humidity,boolean rain,String previous,java.util.function.Predicate<String> local) {
        if(!outside || !Habitat.known(biome)) return "-";
        String selection="-",repeat="-";
        int n=0;
        for(Voice v:voices) {
            if(!v.eligible(biome,hour,day))continue;
            String id=v.id;
            if(snow && !northern(id))continue;
            int first=switch(id){case "deer"->49; case "matsu","kane","emma"->41;case "minmin","kuma"->25;case "tsukutsuku"->37;case "lessercuckoo","scops","nightjar","yotaka","sankocho","toratsugumi","oruri","kibitaki"->17;default->1;};
            if(day>0 && day<first && zone(biome)!=Zone.HUMID)continue;
            if(bug(id) && temp<14)continue;
            boolean amphibian=frog(id);
            if(amphibian && ((!water && !id.equals("coqui")) || temp<12 || humidity<.5))continue;
            if(!amphibian && rain)continue;
            if(Boolean.getBoolean("ambience.disable."+id) || Boolean.getBoolean("ambience.disable."+(amphibian?"frogs":mammal(id)?"mammals":bug(id)?"insects":"birds")))continue;
            if(local.test(id))continue;
            if(id.equals(previous)){repeat=id;continue;}
            if(java.util.concurrent.ThreadLocalRandom.current().nextInt(++n)==0)selection=id;
        }
        return n==0?repeat:selection;
    }
}
