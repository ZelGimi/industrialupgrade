package com.denfop.items.energy;

import com.denfop.IUCore;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.tabs.IItemTab;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;

import static net.minecraft.tags.ItemTags.SHOVELS;

public class ItemShovel extends ShovelItem implements IItemTab, IItemTag {

    public ItemShovel(String name) {
        super(IUTiers.RUBY.material(), IUTiers.RUBY.material().attackDamageBonus(), IUTiers.RUBY.material().speed(),
                IUTiers.properties(name, "item." + name));
        ItemTagProvider.list.add(this);
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
    }

    @Override
    public Item getItem() {
        return this;
    }

    @Override
    public String[] getTags() {
        return new String[]{SHOVELS.location().toString()};
    }

}
