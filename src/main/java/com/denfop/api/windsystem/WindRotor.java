package com.denfop.api.windsystem;

import com.denfop.api.item.DamageItem;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.awt.*;

public interface WindRotor extends DamageItem {

    int getDiameter(ItemStack var1);

    Identifier getRotorRenderTexture(ItemStack var1);

    float getEfficiency(ItemStack var1);

    int getLevel();

    int getIndex();

    int getSourceTier();

    Color getColor();

    static boolean shouldSkipWear(int amount, double preventionChance, RandomSource random) {
        return amount > 0 && preventionChance > 0 && random.nextDouble() < Math.min(1.0D, preventionChance);
    }

    static int wearAtPower(int powerPercent, int rotorTier, int baseWear, int environmentMultiplier, RandomSource random) {
        if (powerPercent <= 100) {
            return 1;
        }
        double power = powerPercent / 100.0;
        double wear = baseWear * Math.pow(power, rotorTier) * environmentMultiplier;
        int wholeWear = (int) wear;

        return wholeWear + (wear > wholeWear && random.nextDouble() < wear - wholeWear ? 1 : 0);
    }
}
