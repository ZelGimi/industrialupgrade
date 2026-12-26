package com.denfop.items;

import com.denfop.config.ModConfig;
import com.denfop.utils.Localization;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ItemToolCutter extends ItemToolCrafting {
    public ItemToolCutter() {
        super(ModConfig.itemInt("tool_cutter_durability", 60), RepairMaterial.IRON_PLATE);
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, @Nullable Level p_41422_, List<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_41422_, p_41423_, p_41424_);
        p_41423_.add(Component.literal(Localization.translate("iu.cutting.info")));
    }
}
