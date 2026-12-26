package com.denfop.items.energy;

import net.minecraft.world.level.Level;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemStack;
import com.denfop.items.RepairMaterial;
import com.denfop.IUCore;
import net.minecraft.Util;
import net.minecraft.core.Registry;
import net.minecraft.world.item.PickaxeItem;

public class ItemPickaxe extends PickaxeItem {
    private final String name;
    private String nameItem;

    public ItemPickaxe(String name) {
        super(IUTiers.RUBY, 1, -2.8F, new Properties().tab(IUCore.EnergyTab).stacksTo(1));
        this.name = name;
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            StringBuilder pathBuilder = new StringBuilder(Util.makeDescriptionId("iu", Registry.ITEM.getKey(this)));
            String targetString = "industrialupgrade.";
            String replacement = "";
            if (replacement != null) {
                int index = pathBuilder.indexOf(targetString);
                while (index != -1) {
                    pathBuilder.replace(index, index + targetString.length(), replacement);
                    index = pathBuilder.indexOf(targetString, index + replacement.length());
                }
            }
            this.nameItem = "item." + name;
        }

        return this.nameItem;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        RepairMaterial material = RepairMaterial.forTool(this.name);
        return material != null ? material.matches(ingredient) : false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        RepairMaterial material = RepairMaterial.forTool(this.name);
        if (material != null)
            material.appendTooltip(tooltip);
    }
}
