package com.denfop.datacomponent;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

record StoredItemStack(Holder<Item> item, int count, DataComponentPatch components) {

    private static final StoredItemStack EMPTY = new StoredItemStack(Items.AIR.builtInRegistryHolder(), 0, DataComponentPatch.EMPTY);
    private static final Codec<StoredItemStack> STACK = RecordCodecBuilder.create(builder -> builder.group(
            BuiltInRegistries.ITEM.holderByNameCodec().fieldOf("id").forGetter(StoredItemStack::item),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("count", 1).forGetter(StoredItemStack::count),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(StoredItemStack::components)
    ).apply(builder, StoredItemStack::new));

    static final Codec<StoredItemStack> CODEC = Codec.either(Codec.STRING, STACK).xmap(
            value -> value.map(ignored -> EMPTY, stack -> stack.isEmpty() ? EMPTY : stack),
            stack -> stack.isEmpty() ? Either.left("empty") : Either.right(stack));

    static StoredItemStack of(ItemStack stack) {
        return stack == null || stack.isEmpty() ? EMPTY
                : new StoredItemStack(stack.getItem().builtInRegistryHolder(), stack.getCount(), stack.getComponentsPatch());
    }

    ItemStack create() {
        return isEmpty() ? ItemStack.EMPTY : new ItemStack(item, count, components);
    }

    private boolean isEmpty() {
        return count == 0 || item.is(Items.AIR.builtInRegistryHolder());
    }
}
