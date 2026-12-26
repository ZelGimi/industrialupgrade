package com.denfop.items.reactors;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.blockentity.reactors.graphite.ICapacitorItem;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;


public class ItemCapacitor extends ItemDamage implements ICapacitorItem, IItemTab {

    private final double percent;
    private final int level;

    public ItemCapacitor(ResourceKey<Item> key, int level, double percent, int damage) {
        super(new Item.Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemCapacitor")).stacksTo(1), damage);
        this.percent = percent;
        this.level = level;

    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ReactorsTab;
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            StringBuilder pathBuilder = new StringBuilder(Util.makeDescriptionId("iu", BuiltInRegistries.ITEM.getKey(this)));
            String targetString = "industrialupgrade.";
            String replacement = "";
            if (replacement != null) {
                int index = pathBuilder.indexOf(targetString);
                while (index != -1) {
                    pathBuilder.replace(index, index + targetString.length(), replacement);
                    index = pathBuilder.indexOf(targetString, index + replacement.length());
                }
            }
            this.nameItem = "iu.iu_" + pathBuilder.toString().split("\\.")[2];
        }

        return this.nameItem;
    }

    @Override
    public double getPercent() {
        return percent;
    }


    @Override
    public int getLevelCapacitor() {
        return level;
    }


    @Override
    public void appendHoverText(ItemStack p_41421_, @Nullable TooltipContext p_41422_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        p_41423_.accept(Component.literal(Localization.translate("iu.timetoend").stripTrailing()
                + " " + getRemainingWorkTime(p_41421_)));
        super.appendHoverText(p_41421_, p_41422_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.reactoritem.durability") + " " + (this.getMaxCustomDamage(p_41421_) - this.getCustomDamage(
                p_41421_)) + "/" + this.getMaxCustomDamage(p_41421_)));
        p_41423_.accept(Component.literal(Localization.translate("reactor.component_level") + (this.level + 1)));
        p_41423_.accept(Component.literal(Localization.translate("reactor.component_level1")));


    }

    @Override
    public boolean damageItem(final ItemStack stack, final int damage) {
        return applyCustomDamage(stack, damage, null);
    }

}
