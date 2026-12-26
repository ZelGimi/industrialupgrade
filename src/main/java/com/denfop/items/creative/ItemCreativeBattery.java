package com.denfop.items.creative;

import org.jetbrains.annotations.Nullable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerLevel;
import com.denfop.items.energy.ItemBattery;
import com.denfop.utils.ElectricItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public class ItemCreativeBattery extends ItemBattery {
    public ItemCreativeBattery(ResourceKey<Item> key, boolean wireless) {
        super(key, Math.pow(10, 24), Double.MAX_VALUE, 1, wireless);
    }

    @Override
    public void inventoryTick(ItemStack itemStack, ServerLevel world, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(itemStack, world, entity, slot);
        ElectricItem.manager.charge(itemStack, Double.MAX_VALUE, Integer.MAX_VALUE, true, false);
    }
}
