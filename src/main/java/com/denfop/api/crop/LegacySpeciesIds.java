package com.denfop.api.crop;

import com.denfop.Constants;
import net.minecraft.resources.Identifier;

import java.util.List;


public final class LegacySpeciesIds {

    private static final List<String> CROPS = List.of(
            "wheat", "reed", "rubber_reed", "weed_seed", "tulip_pink",
            "haustonia_gray", "poppy", "onion", "brown_mushroom", "tulip_orange",
            "chamomile", "tulip_white", "dandelion", "tulip_red", "red_mushroom",
            "blue_orchid", "corn", "beet", "carrot", "potato",
            "raspberry", "hops", "tomato", "melon", "pumpkin",
            "mikhailovskaya_lavra", "aluminum_plutonka", "vanadium_dawn", "tungsten_moon_flower", "invar_crystal",
            "karav_green", "cobalt_grapefruit", "magnesium_diamond", "nickel_firework", "platinum_turner",
            "titanium_fantasy", "chromium_gentleness", "spinel_zenith", "electrum_symphony", "silver_melody",
            "zinc_storm", "manganese_lotus", "iridium_snowflake", "germanite_wonders", "copper_heart",
            "gold_astral", "iron_crimson", "diamond_island", "emerald_heart", "quartz_storm",
            "uranium_fairy", "lead_stream", "tin_ghost", "arsenite_flower", "barium_star",
            "bismuth_garden", "gadolinium_lotus", "gallium_song", "hafnium_leaf", "ytterbium_bright",
            "molybdenum_whirlwind", "neodymium_glow", "niobium_obelisk", "palladium_gentleness", "polonium_crystal",
            "strontium_storm", "thallium_sunlight", "zirconium_dragon", "osmium_silk", "tantalum_moon",
            "cadmium_gentleness", "ender_lily", "blaze_storm", "red_fury", "silicon_avalanche",
            "ghast_dew", "bone_leaf", "curie_berry", "neptunium_wisdom", "americium_moss",
            "thorium_fist", "nether_wart", "terra_wart"
    );
    private static final List<String> BEES = List.of("winter", "forest", "tropical", "plains", "swamp");

    private LegacySpeciesIds() {}

    public static Identifier cropKey(int id) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, CROPS.get(id));
    }

    public static Identifier beeKey(int id) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, BEES.get(id - 1));
    }

    public static int cropCount() {
        return CROPS.size();
    }

    public static int beeCount() {
        return BEES.size();
    }
}
