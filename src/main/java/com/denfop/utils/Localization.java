package com.denfop.utils;

import net.minecraft.network.chat.Component;

public class Localization {

    public Localization() {
    }


    public static String translate(String key) {
        return Component.translatable(key).getString();
    }

    public static String translate(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }


    public static String oilName(int variant) {
        String key = switch (Math.floorMod(variant, 6)) {
            case 0 -> "sweet_light";
            case 1 -> "sweet_medium";
            case 2 -> "sweet_heavy";
            case 3 -> "sour_light";
            case 4 -> "sour_medium";
            default -> "sour_heavy";
        };
        return translate("screen.industrialupgrade.quarry_vein.oil." + key);
    }

}
