package com.denfop.recipe;

import com.denfop.api.Recipes;
import com.denfop.utils.ModUtils;
import com.google.common.base.Suppliers;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

import java.util.List;
import java.util.function.Supplier;

public final class CraftingIngredients {
    private CraftingIngredients() {
    }

    public static Ingredient fromInput(IInputItemStack input) {
        if (input instanceof DeferredInput deferred) {
            return deferred.ingredient;
        }
        if (input.hasTag()) {
            return fromTag(input.getTag());
        }

        var stacks = input.getInputs().stream().filter(stack -> !stack.isEmpty()).toList();
        if (stacks.size() == 1) {
            ItemStack stack = stacks.getFirst();
            var components = DataComponentPatch.builder();
            stack.getComponents().stream()
                    .filter(component -> stack.hasNonDefault(component.type()) && !ModUtils.ignoredNbtKeys.contains(component.type()))
                    .forEach(components::set);
            DataComponentPatch required = components.build();
            if (!required.isEmpty()) {
                return new DataComponentIngredient(HolderSet.direct(stack.typeHolder()), required, false).toVanilla();
            }
        }
        return Ingredient.of(stacks.stream().map(ItemStack::getItem));
    }

    public static Ingredient fromTag(TagKey<Item> tag) {
        var items = BuiltInRegistries.ITEM;

        return Ingredient.of(items.get(tag).orElseGet(() -> HolderSet.emptyNamed(items, tag)));
    }


    public static IInputItemStack defer(Ingredient ingredient) {
        return new DeferredInput(ingredient);
    }

    private static final class DeferredInput implements IInputItemStack {
        private final Ingredient ingredient;
        private final Supplier<IInputItemStack> input;

        private DeferredInput(Ingredient ingredient) {
            this.ingredient = ingredient;
            this.input = Suppliers.memoize(() -> Recipes.inputFactory.getInput(ingredient));
        }

        @Override
        public boolean matches(ItemStack stack) {
            return ingredient.test(stack);
        }

        @Override
        public boolean matches(IInputItemStack other) {
            return input.get().matches(other instanceof DeferredInput deferred ? deferred.input.get() : other);
        }

        @Override
        public int getAmount() {
            return input.get().getAmount();
        }

        @Override
        public List<ItemStack> getInputs() {
            return input.get().getInputs();
        }

        @Override
        public boolean hasTag() {
            return getTag() != null;
        }

        @Override
        public TagKey<Item> getTag() {
            return ingredient.isCustom() ? null : ingredient.getValues().unwrapKey().orElse(null);
        }

        @Override
        public void growAmount(int count) {
            input.get().growAmount(count);
        }

        @Override
        public CompoundTag writeNBT(HolderLookup.Provider provider) {
            return input.get().writeNBT(provider);
        }

        @Override
        public IInputItemStack setToFluid(boolean toFluid) {
            input.get().setToFluid(toFluid);
            return this;
        }

        @Override
        public boolean isToFluid() {
            return input.get().isToFluid();
        }
    }
}
