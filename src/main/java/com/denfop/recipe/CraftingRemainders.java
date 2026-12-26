package com.denfop.recipe;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class CraftingRemainders {

    private CraftingRemainders() {}

    public static ItemStack create(ItemStack stack) {
        ItemStackTemplate remainder = stack.getCraftingRemainder();
        return remainder == null ? ItemStack.EMPTY : remainder.create();
    }

    public static @Nullable ItemStackTemplate afterToolUse(ItemInstance tool) {
        int damage = tool.getOrDefault(DataComponents.DAMAGE, 0);
        int maxDamage = tool.getOrDefault(DataComponents.MAX_DAMAGE, 0);
        if (tool.count() <= 0 || damage >= maxDamage - 1) {
            return null;
        }

        DataComponentPatch patch = switch (tool) {
            case ItemStack stack -> stack.getComponentsPatch();
            case ItemStackTemplate template -> template.components();
            default -> copyComponents(tool);
        };
        ItemStack damaged = new ItemStack(tool.typeHolder(), tool.count(), patch);
        damaged.setDamageValue(damage + 1);
        return ItemStackTemplate.fromNonEmptyStack(damaged);
    }

    private static DataComponentPatch copyComponents(ItemInstance item) {
        DataComponentPatch.Builder patch = DataComponentPatch.builder();
        for (DataComponentType<?> type : BuiltInRegistries.DATA_COMPONENT_TYPE) {
            copyComponent(item, type, patch);
        }
        return patch.build();
    }

    private static <T> void copyComponent(ItemInstance item, DataComponentType<T> type,
                                          DataComponentPatch.Builder patch) {
        T value = item.get(type);
        T defaultValue = item.typeHolder().value().components().get(type);
        if (!Objects.equals(value, defaultValue)) {
            if (value == null) {
                patch.remove(type);
            } else {
                patch.set(type, value);
            }
        }
    }
}
