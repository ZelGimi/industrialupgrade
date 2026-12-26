package com.denfop.events;

import com.denfop.Constants;
import com.denfop.items.ItemToolCrafting;
import com.denfop.items.RepairMaterial;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.minecraft.core.component.DataComponents;

@EventBusSubscriber(modid = Constants.MOD_ID)
public final class CraftingToolAnvilRepair {
    private CraftingToolAnvilRepair() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        RepairMaterial.appendTooltip(event.getItemStack(), event.getToolTip());
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!event.getOutput().isEmpty() || !(left.getItem() instanceof ItemToolCrafting)
                || !left.has(DataComponents.REPAIRABLE) || !left.isDamageableItem()
                || right.isEmpty() || left.getDamageValue() <= 0)
            return;

        int max = left.getMaxDamage();
        int damage = left.getDamageValue();
        int units = 0;
        int work;
        if (left.isValidRepairItem(right)) {
            int perUnit = Math.max(1, max / 4);
            while (damage > 0 && units < right.getCount()) {
                damage = Math.max(0, damage - perUnit);
                units++;
            }
            work = units;
        } else if (right.is(left.getItem()) && right.isDamageableItem()) {
            if (right.isEnchanted())
                return;
            int remaining = Math.max(0, right.getMaxDamage() - right.getDamageValue());
            damage = Math.max(0, damage - remaining - max * 12 / 100);
            units = 1;
            work = 2;
        } else {
            return;
        }
        if (damage >= left.getDamageValue() || units <= 0)
            return;

        ItemStack result = left.copy();
        result.setCount(1);
        result.setDamageValue(damage);
        String name = event.getName();
        if (name != null) {
            if (name.isBlank()) {
                if (result.has(DataComponents.CUSTOM_NAME)) {
                    result.remove(DataComponents.CUSTOM_NAME);
                    work++;
                }
            } else if (!name.equals(result.getHoverName().getString())) {
                result.set(DataComponents.CUSTOM_NAME, Component.literal(name));
                work++;
            }
        }
        int leftPenalty = Math.max(0, left.getOrDefault(DataComponents.REPAIR_COST, 0));
        int rightPenalty = Math.max(0, right.getOrDefault(DataComponents.REPAIR_COST, 0));
        long total = (long) leftPenalty + rightPenalty + work;
        if (total >= 40 && !event.getPlayer().getAbilities().instabuild) {
            event.setCanceled(true);
            return;
        }
        int nextPenalty = (int) Math.min(Integer.MAX_VALUE, 2L * Math.max(leftPenalty, rightPenalty) + 1L);
        result.set(DataComponents.REPAIR_COST, nextPenalty);
        event.setXpCost((int) Math.min(Integer.MAX_VALUE, total));
        event.setMaterialCost(units);
        event.setOutput(result);
    }
}
