package com.denfop.blocks.blockitem;

import com.denfop.IUCore;
import com.denfop.blocks.BlockCore;
import com.denfop.blocks.BlocksAlloy;
import com.denfop.blocks.ItemBlockCore;
import com.denfop.datagen.itemtag.IItemTag;
import net.minecraft.world.item.Item;

public class ItemBlockAlloy extends ItemBlockCore<BlocksAlloy.Type> implements IItemTag {
    public ItemBlockAlloy(BlockCore p_40565_, BlocksAlloy.Type element) {
        super(p_40565_, element, new Properties(), IUCore.RecourseTab, "iu." + element.getName() + "_block.name");
    }


    @Override
    public Item getItem() {
        return this;
    }


    @Override
    public String[] getTags() {
        return new String[]{"c:storage_blocks/" + getElement().getName().replace("_", "").replace("_", ""), "c:storage_blocks"};
    }
}
