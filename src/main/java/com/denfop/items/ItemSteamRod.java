package com.denfop.items;

import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.api.steam.ISteamBlade;
import com.denfop.items.reactors.ItemDamage;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemSteamRod extends ItemDamage implements ISteamBlade, IItemTab {
    private final double percent;
    private final int level;
    private final Identifier resourceLocation;

    public ItemSteamRod(ResourceKey<Item> key, int level, double percent, int damage, Identifier resourceLocation) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemMain")).stacksTo(1), damage);
        this.percent = percent;
        this.level = level;
        this.resourceLocation = resourceLocation;
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ItemTab;
    }

    public int getLevel() {
        return level;
    }

    @Override
    public double getCoef() {
        return percent;
    }

    @Override
    public boolean damageBlade(final ItemStack stack) {
        return applyCustomDamage(stack, 1, null);
    }

    @Override
    public Identifier getTexture() {
        return resourceLocation;
    }

    @Override
    public void appendHoverText(
            @Nonnull final ItemStack stack,
            @Nullable final TooltipContext world,
            TooltipDisplay display,
            @Nonnull final Consumer<Component> tooltip,
            @Nonnull final TooltipFlag flag
    ) {
        super.appendHoverText(stack, world, display, tooltip, flag);
        tooltip.accept(Component.translatable("iu.steam_blade.output",
                String.format(java.util.Locale.ROOT, "%.2f", this.percent * 15 * 1.5)));
        tooltip.accept(Component.translatable("iu.steam_blade.output_max",
                String.format(java.util.Locale.ROOT, "%.2f", this.percent * 240 * 10 * 1.5)));
        tooltip.accept(Component.translatable("iu.steam_blade.operation"));
        double hours = 0;
        double minutes = 0;
        double seconds = 0;
        final List<Double> time = ModUtils.Time(this.getMaxCustomDamage(stack) - this.getCustomDamage(stack));
        if (time.size() > 0) {
            hours = time.get(0);
            minutes = time.get(1);
            seconds = time.get(2);
        }

        String time1 = hours > 0 ? ModUtils.getString(hours) + Localization.translate("iu.hour") : "";
        String time2 = minutes > 0 ? ModUtils.getString(minutes) + Localization.translate("iu.minutes") : "";
        String time3 = seconds > 0 ? ModUtils.getString(seconds) + Localization.translate("iu.seconds") : "";

        tooltip.accept(Component.literal(Localization.translate("iu.timetoend") + time1 + time2 + time3));
        tooltip.accept(Component.translatable("iu.reactoritem.durability")
                .append(" " + (this.getMaxCustomDamage(stack) - this.getCustomDamage(stack)) + "/" + this.getMaxCustomDamage(stack)));

        tooltip.accept(Component.translatable("reactor.component_level")
                .append(String.valueOf(this.level + 1)));
    }

}
