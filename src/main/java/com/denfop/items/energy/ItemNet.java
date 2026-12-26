package com.denfop.items.energy;

import net.minecraft.tags.BlockTags;

public class ItemNet extends ItemToolIU {
    public ItemNet() {
        super(BlockTags.BEEHIVES);
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            this.nameItem = "iu.net";
        }

        return this.nameItem;
    }
    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context, java.util.List<net.minecraft
            .network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(net.minecraft.network.chat.Component.literal(com.denfop.utils.Localization.translate("iu.net.wild_hives")));
    }
}
