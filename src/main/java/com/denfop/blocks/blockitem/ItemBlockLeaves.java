package com.denfop.blocks.blockitem;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class ItemBlockLeaves extends BlockItem {
    public ItemBlockLeaves(Block p_40565_) {
        super(p_40565_, new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, p_40565_.builtInRegistryHolder().key().identifier()))
                .overrideDescription("iu.leaves.rubber"));
    }

}
