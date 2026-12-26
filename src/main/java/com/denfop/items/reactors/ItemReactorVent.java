package com.denfop.items.reactors;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.reactors.EnumTypeComponent;
import com.denfop.api.reactors.IAdvReactor;
import com.denfop.api.reactors.IReactorItem;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;


public class ItemReactorVent extends ItemDamage implements IReactorItem, IItemTab {
    private final int level;
    private final int heat_to_damage;
    private final double heat_damage;
    private final int autoRepair;

    public ItemReactorVent(ResourceKey<Item> key, final int maxDamage, int level, int heat_to_damage, double heat_damage, int autoRepair) {
        super(new Item.Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemReactorVent")).stacksTo(1), maxDamage);
        this.level = level;
        this.heat_to_damage = heat_to_damage;
        this.heat_damage = heat_damage;
        this.autoRepair = autoRepair;
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ReactorsTab;
    }

    protected String getOrCreateDescriptionId() {
        if (this.nameItem == null) {
            Identifier res = BuiltInRegistries.ITEM.getKey(this);
            StringBuilder pathBuilder = new StringBuilder(Util.makeDescriptionId("iu", res));
            String targetString = res.getNamespace() + ".";
            String replacement = "";
            if (replacement != null) {
                int index = pathBuilder.indexOf(targetString);
                while (index != -1) {
                    pathBuilder.replace(index, index + targetString.length(), replacement);
                    index = pathBuilder.indexOf(targetString, index + replacement.length());
                }
            }
            this.nameItem = res.getNamespace().startsWith(Constants.MOD_ID) ? "iu." + pathBuilder.toString().split("\\.")[2] : res.getNamespace() + "." + pathBuilder.toString().split("\\.")[2];
        }

        return this.nameItem;
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, @Nullable TooltipContext p_41422_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_41422_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.reactoritem.durability") + " " + (this.getMaxCustomDamage(p_41421_) - this.getCustomDamage(
                p_41421_)) + "/" + this.getMaxCustomDamage(p_41421_)));
        p_41423_.accept(Component.literal(Localization.translate("reactor.vent", this.autoRepair)));
        p_41423_.accept(Component.literal((Localization.translate("reactor.vent1", 1, this.heat_to_damage))));
        p_41423_.accept(Component.literal(Localization.translate("reactor.vent2", (int) Math.ceil((1.0 - this.heat_damage) * 100), "%")));
        p_41423_.accept(Component.literal(Localization.translate("reactor.component_level") + this.level));
        p_41423_.accept(Component.literal(Localization.translate("reactor.component_level1")));

    }

    @Override
    public EnumTypeComponent getType() {
        return EnumTypeComponent.HEAT_SINK;
    }

    @Override
    public int getLevel() {
        return this.level;
    }

    @Override
    public int getAutoRepair(final IAdvReactor reactor) {
        return (int) (autoRepair * reactor.getModuleComponentVent());
    }

    @Override
    public int getRepairOther(final IAdvReactor reactor) {
        return 0;
    }

    @Override
    public boolean needClear(ItemStack stack) {
        return this.getMaxCustomDamage(stack) - this.getCustomDamage(
                stack) == 0;
    }

    @Override
    public int getDamageCFromHeat(final int heat, final IAdvReactor reactor) {
        return heat_to_damage;
    }

    @Override
    public int getHeat(final IAdvReactor reactor) {
        return 0;
    }

    @Override
    public double getHeatRemovePercent(final IAdvReactor reactor) {
        return heat_damage * reactor.getModuleVent();
    }

    @Override
    public void damageItem(final ItemStack stack, final int damage) {
        applyCustomDamage(stack, damage, null);
    }

    @Override
    public boolean updatableItem() {
        return true;
    }

    @Override
    public boolean caneExtractHeat() {
        return true;
    }

    @Override
    public double getEnergyProduction(final IAdvReactor reactor) {
        return 0;
    }
}
