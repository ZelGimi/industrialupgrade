package com.denfop.inventory;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import static net.minecraft.world.inventory.InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS;
import static net.minecraft.world.inventory.InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE;
import static net.minecraft.world.inventory.InventoryMenu.EMPTY_ARMOR_SLOT_HELMET;
import static net.minecraft.world.inventory.InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS;

public class SlotArmor extends Slot {

    private final Player owner;
    private final EquipmentSlot armorType;

    public SlotArmor(Inventory inventory, EquipmentSlot armorType, int x, int y) {
        super(inventory, armorType.getIndex(Inventory.INVENTORY_SIZE), x, y);
        this.owner = inventory.player;
        this.armorType = armorType;
    }

    public EquipmentSlot getEquipmentSlotForItem(ItemStack stack) {
        return this.owner.getEquipmentSlotForItem(stack);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && stack.canEquip(this.armorType, this.owner);
    }

    @Override
    public Identifier getNoItemIcon() {
        return switch (this.armorType) {
            case FEET -> EMPTY_ARMOR_SLOT_BOOTS;
            case LEGS -> EMPTY_ARMOR_SLOT_LEGGINGS;
            case CHEST -> EMPTY_ARMOR_SLOT_CHESTPLATE;
            case HEAD -> EMPTY_ARMOR_SLOT_HELMET;
            default -> throw new IllegalStateException("Unexpected armor slot " + this.armorType);
        };
    }
}
