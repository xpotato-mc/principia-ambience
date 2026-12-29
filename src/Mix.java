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
    public static float vanilla(String path,boolean player,boolean blocks,boolean fire) {
        if (player && path.startsWith("block.") && path.endsWith(".step")) return STEPS;
        if (!blocks) return 1;
        if (fire && (path.equals("block.fire.ambient") || path.equals("block.campfire.crackle")
                || path.equals("block.furnace.fire_crackle") || path.equals("block.blastfurnace.fire_crackle")
                || path.equals("block.smoker.smoke"))) return FIRE*.6f;
        if (path.startsWith("block.wood.") || path.startsWith("block.bamboo_wood.")
                || path.startsWith("block.nether_wood.") || path.startsWith("block.cherry_wood.")
                || path.startsWith("block.wooden_") || path.startsWith("block.azalea_leaves.")
                || path.startsWith("block.cherry_leaves.")) return WOOD;
        return 1;
    }
    public static float distance(int squared) {
        double x=Math.min(1,Math.max(0,(Math.sqrt(squared)-3)/6));
        return (float)(1-x*x*(3-2*x));
    }
}
