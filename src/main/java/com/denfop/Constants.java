package com.denfop;

import net.neoforged.fml.ModList;

public class Constants {

    public static final String MOD_ID = "industrialupgrade";
    public static final String MOD_NAME = "Industrial Upgrade";
    public static final String MOD_VERSION = "3.5.0.2";
    public static final String MOD_DEPS = "after:placebo;after:thuttech;after:thutcore;" +
            "before:nuclearcraft;" +
            "before:exnihilocreatio;after:cofhcore;before:crafttweaker";
    public static final String MOD_CERTIFICATE = "ae2668515138eceb53d9e8c984322de3c34f9e21";
    public static final String TEXTURES = "industrialupgrade";
    public static final String TEXTURES_ITEMS = "industrialupgrade:textures/item/";
    public static final String ABBREVIATION = "iu";

    public static String installedVersion() {
        ModList mods = ModList.get();
        if (mods == null) {
            return MOD_VERSION;
        }
        return mods.getModContainerById(MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse(MOD_VERSION);
    }

}
