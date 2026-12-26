package com.denfop.datagen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

public final class StackComponent extends DataComponentIngredient {
    public static final Codec<StackComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("stack").forGetter(StackComponent::stack)
    ).apply(instance, StackComponent::new));

    private final ItemStack stack;

    public StackComponent(ItemStack stack) {
        super(HolderSet.direct(stack.typeHolder()), DataComponentPatch.EMPTY, false);
        this.stack = stack.copy();
    }

    public ItemStack stack() {
        return this.stack.copy();
    }

    @Override
    public SlotDisplay display() {
        return new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(this.stack));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StackComponent component && ItemStack.isSameItem(this.stack, component.stack);
    }

    @Override
    public int hashCode() {
        return this.stack.getItem().hashCode();
    }
}
