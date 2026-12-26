package com.denfop.items.armour;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.tabs.IItemTab;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;

public class ItemArmorBase extends IndustrialArmorItem implements IItemTab {
    String armorName;

    public ItemArmorBase(ArmorMaterial material, String path, String descriptionPrefix, ArmorType armorType) {
        super(material, armorType, path, descriptionPrefix, 0);
        this.armorName = path;
    }

    @Override
    public Identifier getArmorTexture(ItemStack stack) {
        int suffix1 = getEquipmentSlot() == EquipmentSlot.LEGS ? 2 : 1;
        return Identifier.parse(Constants.MOD_ID + ":textures/armor/" + this.armorName + '_' + suffix1 + ".png");
    }


    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (allowedIn(p_41391_))
            p_41392_.add(new ItemStack(this).copy());
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }
}
