package com.denfop.blocks.blockitem;

import com.denfop.IUCore;
import com.denfop.blocks.BlockCore;
import com.denfop.blocks.BlocksIngot;
import com.denfop.blocks.ItemBlockCore;
import com.denfop.datagen.itemtag.IItemTag;
import net.minecraft.world.item.Item;

public class ItemBlockIngot extends ItemBlockCore<BlocksIngot.Type> implements IItemTag {
    public ItemBlockIngot(BlockCore p_40565_, BlocksIngot.Type element) {
        super(p_40565_, element, new Properties(), IUCore.RecourseTab, "iu." + element.getName() + "_block.name");
    }

    @Override
    public Item getItem() {
        return this;
    }

    @Override
    public String[] getTags() {
        String name = getElement().getName();
        switch (this.getElement().getId()) {
            case 3:
                name = "tungsten";
                break;
            case 9:
                name = "platinum";
                break;
            case 13:
                name = "electrum";
                break;

        }
        return new String[]{"c:storage_blocks/" + name.replace("_", ""), "c:storage_blocks"};
    }
}
