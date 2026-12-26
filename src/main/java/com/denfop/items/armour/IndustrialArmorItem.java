package com.denfop.items.armour;

import com.denfop.Constants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;

public abstract class IndustrialArmorItem extends Item {
    protected final ArmorType type;
    private final ArmorMaterial material;

    protected IndustrialArmorItem(
            ArmorMaterial material, ArmorType type, String path, String descriptionPrefix, int durability
    ) {
        super(armorProperties(material, type, path, descriptionPrefix, durability));
        this.material = material;
        this.type = type;
    }

    private static Properties armorProperties(
            ArmorMaterial material, ArmorType type, String path, String descriptionPrefix, int durability
    ) {
        Properties properties = new Properties()
                .setId(ResourceKey.create(Registries.ITEM,
                        Identifier.fromNamespaceAndPath(Constants.MOD_ID, "armour/" + path)))
                .overrideDescription(switch (path) {
                    case "jetpack", "advjetpack", "impjetpack", "perjetpack" -> path + ".name";
                    default -> descriptionPrefix + path;
                })
                .stacksTo(1)
                .attributes(material.createAttributes(type))
                .component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot())
                        .setEquipSound(material.equipSound())
                        .setAsset(material.assetId())
                        .build());
        if (durability > 0) {

            properties.durability(durability).enchantable(material.enchantmentValue());
            if (material.repairIngredient() != null) {
                properties.repairable(material.repairIngredient());
            }
        } else {
            properties.setNoCombineRepair();
        }
        return properties;
    }

    public final EquipmentSlot getEquipmentSlot() {
        return type.getSlot();
    }

    public final int getDefense() {
        return material.defense().getOrDefault(type, 0);
    }

    public final float getToughness() {
        return material.toughness();
    }

    public abstract Identifier getArmorTexture(ItemStack stack);
}
