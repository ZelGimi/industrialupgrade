package com.denfop.items.armour.special;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.equipment.ArmorType;

import java.util.Arrays;
import java.util.List;

public enum EnumSubTypeArmor {
    HELMET(
            ArmorType.HELMET,
            EnumCapability.NIGHT_VISION_WITH,
            EnumCapability.NIGHT_VISION_WITHOUT,
            EnumCapability.ACTIVE_EFFECT,
            EnumCapability.FOOD,
            EnumCapability.ALL_ACTIVE_EFFECT, EnumCapability.NIGHT_VISION_AUTO
    ),
    CHESTPLATE(
            ArmorType.CHESTPLATE,
            EnumCapability.JETPACK,
            EnumCapability.JETPACK_FLY,
            EnumCapability.FLY,
            EnumCapability.VERTICAL_FLY
    ),
    LEGGINGS(ArmorType.LEGGINGS, EnumCapability.SPEED, EnumCapability.BAGS, EnumCapability.MAGNET),
    BOOTS(ArmorType.BOOTS, EnumCapability.BIG_JUMP, EnumCapability.AUTO_JUMP);

    private final ArmorType entityEquipmentSlot;
    private final List<EnumCapability> capabilities;

    EnumSubTypeArmor(ArmorType entityEquipmentSlot, EnumCapability... capabilities) {
        this.entityEquipmentSlot = entityEquipmentSlot;
        this.capabilities = Arrays.asList(capabilities);
    }

    public EquipmentSlot getEntityEquipmentSlot() {
        return entityEquipmentSlot.getSlot();
    }

    public ArmorType getEntityType() {
        return entityEquipmentSlot;
    }

    public List<EnumCapability> getCapabilities() {
        return capabilities;
    }
}
