package com.denfop.blockentity.mechanism.quarry;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Objects;

public class QuarryItem {
    private final ItemStack stack;
    private TagKey<Item> oreDict;

    public QuarryItem(ItemStack stack) {
        this.stack = stack;
        List<TagKey<Item>> list = stack.getTags().toList();
        try {
            oreDict = list.get(0);
        } catch (Exception e) {
            oreDict = TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation("", "unknown"));
        }
    }

    public QuarryItem(ItemStack stack, TagKey<Item> oreDict) {
        this.stack = stack;
        this.oreDict = oreDict;
    }
    public QuarryItem(TagKey<Item> oreDict, int amount) {
        this.oreDict = oreDict;
        this.stack = Registry.ITEM.getTag(this.oreDict)
                .flatMap(named -> named.stream().findFirst())
                .map(Holder::value)
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY).copy();

        ;
        this.stack.setCount(amount);
    }

    public QuarryItem(String oreDict) {
        this.oreDict = TagKey.create(Registry.ITEM_REGISTRY, new ResourceLocation(oreDict));
        this.stack = ForgeRegistries.ITEMS.tags()
                .getTag(this.oreDict)
                .stream()
                .findFirst()
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        QuarryItem that = (QuarryItem) o;
        return this.stack.getItem() == that.getStack().getItem();
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(stack.getItem());
    }

    public ItemStack getStack() {
        return stack;
    }

    public TagKey<Item> getOreDict() {
        return oreDict;
    }

    public boolean isGem() {
        return this.getOreDict().location().getPath().startsWith("gem");
    }

    public boolean isShard() {
        return this.getOreDict().location().getPath().startsWith("shard");
    }
}
