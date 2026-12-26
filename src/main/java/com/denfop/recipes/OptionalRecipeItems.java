package com.denfop.recipes;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

final class OptionalRecipeItems {

    private OptionalRecipeItems() {}

    static List<Item> resolve(String namespace, String... paths) {
        List<Item> items = new ArrayList<>(paths.length);
        List<Identifier> missing = new ArrayList<>();
        for (String path : paths) {
            Identifier id = Identifier.fromNamespaceAndPath(namespace, path);
            BuiltInRegistries.ITEM.get(id).ifPresentOrElse(
                    holder -> items.add(holder.value()),
                    () -> missing.add(id));
        }
        if (!missing.isEmpty()) {
            LogUtils.getLogger().warn("Skipping Industrial Upgrade recipes for {}. Missing items {}", namespace, missing);
            return List.of();
        }
        return List.copyOf(items);
    }
}
