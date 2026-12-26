package com.denfop.items;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.ItemStack;
import com.denfop.IUItem;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;


public class ItemToolHammer extends ItemToolCrafting {

    public ItemToolHammer(ResourceKey<Item> key, int use) {
        super(key, use);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        if (stack.is(IUItem.ObsidianForgeHammer.getItem())) {
            tooltip.accept(Component.translatable("iu.obsidian_hammer.anvil"));
            tooltip.accept(Component.translatable("iu.obsidian_hammer.durability"));
        }
    }

}
