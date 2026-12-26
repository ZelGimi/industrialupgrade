package com.denfop.items.energy;

import com.denfop.IUCore;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.tabs.IItemTab;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import static net.minecraft.tags.ItemTags.PICKAXES;

public class ItemPickaxe extends Item implements IItemTab, IItemTag {

    public ItemPickaxe(String name) {
        super(IUTiers.properties(name, "item." + name)
                .pickaxe(IUTiers.RUBY.material(), IUTiers.RUBY.material().attackDamageBonus(), IUTiers.RUBY.material().speed()));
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
        return new String[]{PICKAXES.location().toString()};
    }

}
