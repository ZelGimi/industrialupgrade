package com.denfop.api.widget;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public final class QuestJeiBridge {
    public interface Access {
        boolean item(ItemStack item, boolean process);

        boolean fluid(FluidStack fluid, boolean uses);
    }
    private static volatile Access access;

    private QuestJeiBridge() {}

    public static void setAccess(Access a) {
        access = a;
    }

    public static boolean openItem(ItemStack s, boolean process) {
        Access a = access;
        return a != null && a.item(s, process);
    }

    public static boolean openFluid(FluidStack s, boolean uses) {
        Access a = access;
        return a != null && a.fluid(s, uses);
    }
}
