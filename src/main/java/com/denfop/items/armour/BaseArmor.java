package com.denfop.items.armour;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.tabs.IItemTab;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;

public class BaseArmor extends IndustrialArmorItem implements IItemTab {
    private final int render;
    private final String armor_type;

    public BaseArmor(ArmorMaterial material, ArmorType slot, String name_type, int durability) {
        super(material, slot, name_type + "_" + slot.getName(), "item.", durability);
        this.render = slot.getSlot().getIndex();
        this.armor_type = name_type;

    }


    @Override
    public Identifier getArmorTexture(ItemStack stack) {
        if (this.render != 1) {
            return Identifier.parse(Constants.TEXTURES + ":" + "textures/armor/" + armor_type + "_layer_1.png");
        } else {
            return Identifier.parse(Constants.TEXTURES + ":" + "textures/armor/" + armor_type + "_layer_2.png");
        }
    }


    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            p_41392_.add(new ItemStack(this));
        }
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }
}
