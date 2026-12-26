package com.denfop.items.energy;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.utils.Localization;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;


public class ItemHammer extends ItemToolIU {
    public ItemHammer() {
        super(BlockTags.MINEABLE_WITH_PICKAXE, "energy/molot", "iu.molot", ToolMaterial.IRON, false, true);
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_339594_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.ferromanganese.hammer.info")));
    }
}
