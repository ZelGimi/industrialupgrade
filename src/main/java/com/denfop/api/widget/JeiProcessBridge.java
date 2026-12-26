package com.denfop.api.widget;

import net.minecraft.world.item.ItemStack;

public final class JeiProcessBridge {
    public interface Access {
        boolean available(ItemStack machine, String category, java.util.List<String> recipeNames);
        boolean open(ItemStack machine, String category, java.util.List<String> recipeNames);
    }

    private static volatile Access access;

    private JeiProcessBridge() {}

    public static void setAccess(Access value) {
        access = value;
    }

    public static boolean isReady() {
        return access != null;
    }

    public static boolean available(ItemStack machine, String category, java.util.List<String> recipeNames) {
        Access current = access;
        return current != null && current.available(machine, category, recipeNames);
    }

    public static boolean open(ItemStack machine, String category, java.util.List<String> recipeNames) {
        Access current = access;
        return current != null && current.open(machine, category, recipeNames);
    }
}
