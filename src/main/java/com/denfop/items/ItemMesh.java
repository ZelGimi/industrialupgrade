package com.denfop.items;

import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.items.reactors.ItemDamage;
import com.denfop.tabs.IItemTab;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class ItemMesh extends ItemDamage implements IItemTab {
    private final int level;

    public ItemMesh(ResourceKey<Item> key, final String name, final int maxDamage, int level) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemMain")).stacksTo(1), maxDamage);
        this.level = level;
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ItemTab;
    }

    public int getLevel() {
        return level;
    }

    @Override
    public void appendHoverText(
            @Nonnull final ItemStack stack,
            @Nullable final TooltipContext world,
            TooltipDisplay display,
            @Nonnull final Consumer<Component> tooltip,
            @Nonnull final TooltipFlag flag
    ) {
        super.appendHoverText(stack, world, display, tooltip, flag);

        tooltip.accept(Component.translatable("iu.reactoritem.durability")
                .append(" " + (this.getMaxCustomDamage(stack) - this.getCustomDamage(stack)) + "/" + this.getMaxCustomDamage(stack)));
    }

}
