package com.denfop.api.widget;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;


public final class QuestJeiBridge {

    private static Access access;

    private QuestJeiBridge() {}

    public static void setAccess(Access newAccess) {
        access = newAccess;
    }

    public static boolean showItem(ItemStack stack, boolean uses) {
        Access active = access;
        return active != null && active.showItem(stack, uses);
    }

    public static boolean showFluid(FluidStack stack, boolean uses) {
        Access active = access;
        return active != null && active.showFluid(stack, uses);
    }

    public interface Access {
        boolean showItem(ItemStack stack, boolean uses);

        boolean showFluid(FluidStack stack, boolean uses);
    }
}
