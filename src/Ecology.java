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
    private static final Voice[] voices={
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
    static boolean frog(String id){return id.equals("treefrog") || id.equals("toad");}
    static float gain(String id){
        for(Voice voice:voices) if(voice.id.equals(id))return voice.gain;
        return 0;
    }
    static String animal(String biome,long hour,int day,boolean frozen,boolean water,double temp,double humidity,boolean rain,String previous) {
        return animal(biome,hour,day,frozen,water,temp,humidity,rain,previous,id->false);
    }
    static String animal(String biome,long hour,int day,boolean frozen,boolean water,double temp,double humidity,boolean rain,String previous,java.util.function.Predicate<String> local) {
        if(frozen || !Habitat.known(biome)) return "-";
        String selection="-",repeat="-";
        int n=0;
        for(Voice v:voices) {
            if(!v.eligible(biome,hour,day))continue;
            String id=v.id;
            boolean amphibian=frog(id);
            if(amphibian && (!water || temp<12 || humidity<.5))continue;
            if(!amphibian && rain)continue;
            if(Boolean.getBoolean("ambience.disable."+id) || Boolean.getBoolean("ambience.disable."+(amphibian?"frogs":"birds")))continue;
            if(local.test(id))continue;
            if(id.equals(previous)){repeat=id;continue;}
            if(java.util.concurrent.ThreadLocalRandom.current().nextInt(++n)==0)selection=id;
        }
        return n==0?repeat:selection;
    }
}
