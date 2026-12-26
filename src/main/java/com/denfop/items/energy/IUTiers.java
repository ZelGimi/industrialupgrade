package com.denfop.items.energy;

import com.denfop.Constants;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

public enum IUTiers {

    RUBY(new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 625, 2.0F, 3.0F, 10,
            ItemTags.create(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "gem_tool_repair_materials")))),
    IRON(new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 750, 6.0F, 2.0F, 14,
            ItemTags.IRON_TOOL_MATERIALS));

    private final ToolMaterial material;

    IUTiers(ToolMaterial material) {
        this.material = material;
    }

    public ToolMaterial material() {
        return this.material;
    }

    static Item.Properties properties(String path, String translationKey) {
        return new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, path)))
                .overrideDescription(translationKey);
    }

    static boolean isSaberInHotbar(Inventory inventory, ItemStack stack) {
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (inventory.getItem(slot) == stack) {
                return true;
            }
        }
        return false;
    }

    static Tool saberTool() {
        var blocks = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
        return new Tool(List.of(
                Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F),
                Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)
        ), 1.0F, 2, true);
    }
}
