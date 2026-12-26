package com.denfop.blocks.blockitem;

import com.denfop.IUCore;
import com.denfop.tabs.IItemTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class ItemBlockRubberSapling extends BlockItem implements IItemTab {
    public ItemBlockRubberSapling(Block p_40565_) {
        super(p_40565_, new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, p_40565_.builtInRegistryHolder().key().identifier()))
                .overrideDescription("iu.sapling"));
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.IUTab;
    }

}
