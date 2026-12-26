package com.denfop.items.energy;

import com.denfop.config.ModConfig;
import net.minecraft.tags.BlockTags;

public class ItemNet extends ItemToolIU {
    public ItemNet() {
        super(ModConfig.itemDouble("net_durability", 0.0D), -3.0F, BlockTags.BEEHIVES);
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            this.nameItem = "iu.net";
        }

        return this.nameItem;
    }
    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level context,
            java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(net.minecraft.network.chat.Component.literal(com.denfop.utils.Localization.translate("iu.net.wild_hives")));
    }
}
