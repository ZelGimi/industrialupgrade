package com.denfop.items.armour;

import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;

public class ItemArmorUtility extends ItemArmorBase {
    public ItemArmorUtility(String path, ArmorType armorType) {
        this(ArmorMaterials.DIAMOND, path, "iu.", armorType);
    }

    public ItemArmorUtility(ArmorMaterial material, String path, String descriptionPrefix, ArmorType armorType) {
        super(material, path, descriptionPrefix, armorType);
    }
}
