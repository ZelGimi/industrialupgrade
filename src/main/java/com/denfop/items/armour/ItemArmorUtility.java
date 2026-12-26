package com.denfop.items.armour;

import net.minecraft.world.level.Level;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import com.denfop.items.RepairMaterial;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;

public class ItemArmorUtility extends ItemArmorBase {
    public ItemArmorUtility(String armorName, EquipmentSlot p_40387_) {
        this(ArmorMaterials.DIAMOND, armorName, p_40387_, null);
    }

    private final RepairMaterial repairMaterial;

    public ItemArmorUtility(ArmorMaterial material, String armorName, EquipmentSlot p_40387_) {
        this(material, armorName, p_40387_, null);
    }

    protected ItemArmorUtility(ArmorMaterial material, String armorName, EquipmentSlot p_40387_, RepairMaterial repairMaterial) {
        super(material, armorName, p_40387_, repairMaterial != null);
        this.repairMaterial = repairMaterial;
    }

    @Override
    public boolean isEnchantable(ItemStack p_41456_) {
        return false;
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return this.repairMaterial != null && stack.isDamageableItem();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        RepairMaterial material = this.repairMaterial;
        return material != null ? material.matches(ingredient) : super.isValidRepairItem(stack, ingredient);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        RepairMaterial material = this.repairMaterial;
        if (material != null)
            material.appendTooltip(tooltip);
    }
}
