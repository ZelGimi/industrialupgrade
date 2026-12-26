package com.denfop.blocks;

import net.minecraft.world.item.ItemStack;
import java.util.List;

public interface IDeposits {

    List<String> getInformationFromMeta();

    ItemStack getOreDisplayStack();

}
