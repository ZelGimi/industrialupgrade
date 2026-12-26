package com.denfop.blocks.blockitem;

import com.denfop.IUCore;
import com.denfop.blocks.BlockCore;
import com.denfop.blocks.BlockIngots1;
import com.denfop.blocks.ItemBlockCore;
import com.denfop.datagen.itemtag.IItemTag;
import net.minecraft.world.item.Item;

public class ItemBlockIngot1 extends ItemBlockCore<BlockIngots1.Type> implements IItemTag {
    public ItemBlockIngot1(BlockCore p_40565_, BlockIngots1.Type element) {
        super(p_40565_, element, new Properties(), IUCore.RecourseTab, "iu." + element.getName() + "_block.name");
    }

    @Override
    public Item getItem() {
        return this;
    }

    @Override
    public String[] getTags() {
        String name = getElement().getName();
        return new String[]{"c:storage_blocks/" + name.replace("_", ""), "c:storage_blocks"};
    }
}
