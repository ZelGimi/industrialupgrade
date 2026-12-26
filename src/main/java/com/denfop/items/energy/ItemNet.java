package com.denfop.items.energy;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ToolMaterial;

public class ItemNet extends ItemToolIU {
    public ItemNet() {
        super(BlockTags.BEEHIVES, "energy/net", "iu.net", ToolMaterial.IRON, false, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("iu.net.wild_hives"));
    }

}
