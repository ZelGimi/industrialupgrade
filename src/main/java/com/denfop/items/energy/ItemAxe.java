package com.denfop.items.energy;

import com.denfop.IUCore;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.tabs.IItemTab;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.*;

import static net.minecraft.tags.ItemTags.AXES;

public class ItemAxe extends AxeItem implements IItemTab, IItemTag {

    public ItemAxe(String name) {
        super(IUTiers.RUBY.material(), IUTiers.RUBY.material().attackDamageBonus(), IUTiers.RUBY.material().speed(),
                IUTiers.properties(name, "item." + name));
        ItemTagProvider.list.add(this);
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (allowedIn(p_41391_))
            p_41392_.add(new ItemStack(this));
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
        return new String[]{AXES.location().toString()};
    }

}
