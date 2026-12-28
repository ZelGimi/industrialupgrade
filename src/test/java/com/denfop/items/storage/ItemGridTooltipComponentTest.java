package com.denfop.items.storage;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@ExtendWith(EphemeralTestServerProvider.class)
class ItemGridTooltipComponentTest {

    @Test
    void copiesItemStacksAndPreservesStoredCounts(MinecraftServer server) {
        ItemStack stored = new ItemStack(Items.STONE, 256);
        var tooltip = ItemGridTooltipComponent.fromContents(List.of(ItemStack.EMPTY, stored), List.of());
        stored.setCount(1);

        var entry = assertInstanceOf(ItemGridTooltipComponent.EntryItem.class, tooltip.entries().getFirst());
        assertEquals(256, entry.stack().getCount());
        assertEquals(256, entry.count());
        assertEquals(0, tooltip.hiddenEntries());
    }

    @Test
    void countsHiddenFluidStacksPastTheGridLimit(MinecraftServer server) {
        FluidStack stored = new FluidStack(Fluids.WATER, 2048);
        var tooltip = ItemGridTooltipComponent.fromContents(List.of(), Collections.nCopies(85, stored));
        stored.setAmount(1);

        assertEquals(81, tooltip.entries().size());
        assertEquals(4, tooltip.hiddenEntries());
        var entry = assertInstanceOf(ItemGridTooltipComponent.EntryFluid.class, tooltip.entries().getLast());
        assertEquals(2048, entry.stack().getAmount());
        assertEquals(2048, entry.count());
    }
}
