package com.denfop.items.energy;

import com.denfop.IUCore;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.tabs.IItemTab;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;

public class ItemToolIU extends Item implements IItemTab, IItemTag {
    protected ItemToolIU(TagKey<Block> mineable, String path, String translationKey, ToolMaterial material,
                         boolean enchantable, boolean addDefaultTags) {
        super(toolProperties(mineable, path, translationKey, material, enchantable));
        if (addDefaultTags) {
            ItemTagProvider.list.add(this);
        }
    }

    private static Properties toolProperties(TagKey<Block> mineable, String path, String translationKey,
                                             ToolMaterial material, boolean enchantable) {
        Properties properties = IUTiers.properties(path, translationKey)
                .tool(material, mineable, material.attackDamageBonus(), -3.0F, 0.0F)
                .component(DataComponents.REPAIRABLE, null);
        if (!enchantable) {
            properties.component(DataComponents.ENCHANTABLE, null);
        }
        return properties;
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
        return new String[0];
    }
}
