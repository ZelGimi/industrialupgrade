package com.denfop.blocks.blockitem;

import com.denfop.IUCore;
import com.denfop.blocks.BlockCore;
import com.denfop.blocks.BlockRaws;
import com.denfop.blocks.ItemBlockCore;
import com.denfop.datagen.itemtag.IItemTag;
import net.minecraft.world.item.Item;

public class ItemBlockRaws extends ItemBlockCore<BlockRaws.Type> implements IItemTag {
    public ItemBlockRaws(BlockCore p_40565_, BlockRaws.Type element) {
        super(p_40565_, element, new Properties(), IUCore.RecourseTab);
    }

    @Override
    public Item getItem() {
        return this;
    }


    @Override
    public String[] getTags() {
        String name = getElement().getName();
        return new String[]{"c:storage_blocks/" + name, "c:storage_blocks"};
    }

}
