package net.xpotato.ambience;

/** Gain on the sound instance, before the category slider. Only applies to the minecraft namespace. */
public final class Mix {
    private static float gain(String key,float normal) {
        try {
            float value=Float.parseFloat(System.getProperty("ambience.gain."+key,""+normal));
            if(Float.isFinite(value)) return Math.max(0,Math.min(1,value));
        } catch(NumberFormatException ignored) {}
        return normal;
    }
    private static final float STEPS=gain("steps",.42f), WOOD=gain("wood",.52f);
    public static final float SNAP=gain("snap",.58f);
    public static final float LEAVES=gain("leaves",.38f), FIRE=gain("fire",.34f);
    public static final float FURNACE=gain("furnace",.39f), SMOKER=gain("smoker",.30f), BLAST=gain("blast",.45f);
    public static float bankTrim(float oven,float smoke,float blast) {
        return (float)(1/Math.sqrt(Math.max(1,oven*oven+smoke*smoke+blast*blast)));
    }
    public static boolean appliance(String path) {
        return path.equals("block.smoker.smoke") || path.equals("block.blastfurnace.fire_crackle")
            || path.equals("block.furnace.fire_crackle");
    }
    public static float vanilla(String path,boolean player,boolean blocks,boolean fire) {
        if (player && path.startsWith("block.") && path.endsWith(".step")) return STEPS;
        if (!blocks) return 1;
        if (fire && path.equals("block.smoker.smoke")) return FIRE*SMOKER*.32f;
        if (fire && path.equals("block.blastfurnace.fire_crackle")) return FIRE*BLAST*.29f;
        if (fire && path.equals("block.furnace.fire_crackle")) return FIRE*FURNACE*.45f;
        if (fire && (path.equals("block.fire.ambient") || path.equals("block.campfire.crackle"))) return FIRE*.6f;
        if (path.startsWith("block.wood.") || path.startsWith("block.bamboo_wood.")
                || path.startsWith("block.nether_wood.") || path.startsWith("block.cherry_wood.")
                || path.startsWith("block.wooden_") || path.startsWith("block.azalea_leaves.")
                || path.startsWith("block.cherry_leaves.")) return WOOD;
        return 1;
    }
    public static float distance(double squared) {
        double x=Math.min(1,Math.max(0,(Math.sqrt(squared)-3)/6));
        return (float)(1-x*x*(3-2*x));
    }
}
