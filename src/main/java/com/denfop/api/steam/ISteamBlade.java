package com.denfop.api.steam;


import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public interface ISteamBlade {

    int getLevel();

    double getCoef();

    boolean damageBlade(ItemStack stack);

    Identifier getTexture();
}
