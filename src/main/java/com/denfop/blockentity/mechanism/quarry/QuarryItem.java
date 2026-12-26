package com.denfop.blockentity.mechanism.quarry;


import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public class QuarryItem {

    private final ItemStack stack;
    private TagKey<Item> oreDict;

    private static final List<String> VALID_ORE_TYPES = List.of(
            "ores",
            "raw_materials",
            "ingots",
            "shards",
            "gems"
    );



    public QuarryItem(ItemStack stack) {
        this.stack = stack.copy();

        List<TagKey<Item>> tags = stack.typeHolder().tags().toList();


        oreDict = tags.stream()
                .filter(tag -> {
                    String path = tag.location().getPath();

                    int slash = path.indexOf('/');

                    if (slash == -1 || slash == path.length() - 1) {
                        return false;
                    }

                    String category = path.substring(0, slash);

                    return VALID_ORE_TYPES.contains(category);
                })
                .findFirst()
                .orElseGet(() -> tags.stream()
                        .filter(tag -> VALID_ORE_TYPES.contains(
                                tag.location().getPath()
                        ))
                        .findFirst()
                        .orElseGet(() -> tags.stream()
                                .findFirst()
                                .orElseGet(() -> TagKey.create(
                                        Registries.ITEM,
                                         Identifier.tryBuild(
                                                "minecraft",
                                                "unknown"
                                        )
                                ))
                        )
                );

    }

    public QuarryItem(ItemStack stack, TagKey<Item> oreDict) {
        this.stack = stack;
        this.oreDict = oreDict;
    }

    public QuarryItem(String oreDict) {
        this.oreDict = TagKey.create(Registries.ITEM,  Identifier.tryParse(oreDict));
        this.stack = BuiltInRegistries.ITEM.get(this.oreDict)
                .flatMap(named -> named.stream().findFirst())
                .map(Holder::value)
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY);
        ;

    }
    public QuarryItem(TagKey<Item> oreDict, int amount) {
        this.oreDict = oreDict;
        this.stack = BuiltInRegistries.ITEM.get(this.oreDict)
                .flatMap(named -> named.stream().findFirst())
                .map(Holder::value)
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY).copy();

        ;
        this.stack.setCount(amount);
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
        return this.stack.is(that.getStack().getItem());
    }

    @Override
    public int hashCode() {
        return Objects.hash(stack, oreDict);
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
