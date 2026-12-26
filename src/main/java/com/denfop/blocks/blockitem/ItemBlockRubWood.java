package com.denfop.blocks.blockitem;

import com.denfop.IUCore;
import com.denfop.blocks.BlockCore;
import com.denfop.blocks.BlockRubWood;
import com.denfop.blocks.ItemBlockCore;

public class ItemBlockRubWood extends ItemBlockCore<BlockRubWood.RubberWoodState> {
    public ItemBlockRubWood(BlockCore p_40565_, BlockRubWood.RubberWoodState element) {
        super(p_40565_, element, new Properties(), IUCore.IUTab, "iu.rubber_wood");
    }

}
