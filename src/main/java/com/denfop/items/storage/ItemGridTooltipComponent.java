package com.denfop.items.storage;


import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public record ItemGridTooltipComponent(List<Entry> entries, int hiddenEntries) implements TooltipComponent {

    private static final int MAX_ENTRIES = 81;

    public ItemGridTooltipComponent {
        entries = List.copyOf(entries);
    }

    public ItemGridTooltipComponent(List<Entry> entries) {
        this(entries, 0);
    }

    static ItemGridTooltipComponent fromContents(List<ItemStack> items, List<FluidStack> fluids) {
        List<Entry> entries = new ArrayList<>();
        int total = 0;
        for (ItemStack item : items) {
            if (item == null || item.isEmpty()) continue;
            if (total++ < MAX_ENTRIES) entries.add(new EntryItem(item.copy(), item.getCount()));
        }
        for (FluidStack fluid : fluids) {
            if (fluid == null || fluid.isEmpty()) continue;
            if (total++ < MAX_ENTRIES) entries.add(new EntryFluid(fluid.copy(), fluid.getAmount()));
        }
        return new ItemGridTooltipComponent(entries, total - entries.size());
    }


    public sealed interface Entry permits EntryItem, EntryFluid {
        long count();
    }

    public record EntryItem(ItemStack stack, long count) implements Entry {
    }

    public record EntryFluid(FluidStack stack, long count) implements Entry {
    }
}
