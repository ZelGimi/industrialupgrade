package com.denfop.blocks.blockitem;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.blocks.BlockCore;
import com.denfop.blocks.BlockNuclearBomb;
import com.denfop.blocks.ItemBlockCore;
import com.denfop.utils.Localization;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;


public class ItemBlockNuclearBomb extends ItemBlockCore<BlockNuclearBomb.Type> {
    public ItemBlockNuclearBomb(BlockCore p_40565_, BlockNuclearBomb.Type element) {
        super(p_40565_, element, new Properties(), IUCore.IUTab, "block.industrialupgrade.nuclear_bomb");
    }

    @Override
    public void appendHoverText(ItemStack p_40572_, TooltipContext p_339655_, TooltipDisplay display, Consumer<Component> p_40574_, TooltipFlag p_40575_) {
        super.appendHoverText(p_40572_, p_339655_, display, p_40574_, p_40575_);
        p_40574_.accept(Component.literal(Localization.translate("iu.nuclear_bomb.info")));
    }
}
