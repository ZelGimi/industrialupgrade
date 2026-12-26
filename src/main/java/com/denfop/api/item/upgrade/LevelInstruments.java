package com.denfop.api.item.upgrade;

import com.denfop.datacomponent.DataComponentsInit;
import net.minecraft.world.item.ItemStack;

public interface LevelInstruments {
    int MAX_INSTRUMENT_LEVEL = 30;

    default int getLevel(ItemStack stack) {
        return Math.max(0, Math.min(MAX_INSTRUMENT_LEVEL, stack.getOrDefault(DataComponentsInit.LEVEL, 0)));
    }

    ;

    default int getExperience(ItemStack stack) {
        return stack.getOrDefault(DataComponentsInit.EXPERIENCE, 0);
    }

    default int getMaxLevel(ItemStack stack) {
        int level = getLevel(stack);
        if (level >= MAX_INSTRUMENT_LEVEL) {
            return Integer.MAX_VALUE;
        }
        return (int)(Math.pow(2, Math.log(Math.exp(Math.log(level + 1)))) * (150 * Math.log((Math.pow(8, level
                + 1)))));
    }

    default int getLevelFortune(ItemStack stack, int moduleLevel) {
        return Math.max(getLevel(stack) / 10, Math.max(0, moduleLevel));
    }

    default void addExperience(ItemStack stack, int experience) {
        if (experience <= 0 || getLevel(stack) >= MAX_INSTRUMENT_LEVEL) {
            return;
        }

        long exp = (long) Math.max(0, getExperience(stack)) + experience;
        int originalLevel = getLevel(stack);
        int level = originalLevel;
        while (level < MAX_INSTRUMENT_LEVEL) {
            int required = getMaxLevel(stack);
            if (required <= 0 || required == Integer.MAX_VALUE || exp < required) {
                break;
            }
            exp -= required;
            level++;
            stack.set(DataComponentsInit.LEVEL, level);
        }
        if (level != originalLevel) {
            UpgradeSystem.system.updateLevel(stack);
        }

        int remaining = level >= MAX_INSTRUMENT_LEVEL ? 0 : (int) Math.min(Integer.MAX_VALUE, exp);
        stack.set(DataComponentsInit.EXPERIENCE, remaining);
    }
}
