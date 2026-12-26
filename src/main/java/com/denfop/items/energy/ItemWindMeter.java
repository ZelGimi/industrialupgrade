package com.denfop.items.energy;


import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.config.ModConfig;
import com.denfop.IUCore;
import com.denfop.api.windsystem.WindSystem;
import com.denfop.items.BaseEnergyItem;
import com.denfop.utils.ElectricItem;
import com.denfop.utils.Localization;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;


public class ItemWindMeter extends BaseEnergyItem {
    public ItemWindMeter(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemWindMeter")), ModConfig.itemDouble("wind_meter_energy_capacity", 5000.0D), ModConfig.itemDouble("wind_meter_transfer_limit", 500.0D), 1);
    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_339594_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.wind_meter.info1")));
        p_41423_.accept(Component.translatable("iu.wind_meter.optimal_height"));
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand p_41434_) {
        ItemStack stack = player.getItemInHand(p_41434_);


        if (world.isClientSide() || world.dimension() != Level.OVERWORLD) {
            return InteractionResult.PASS;
        }


        if (!ElectricItem.manager.canUse(stack, 10)) {
            return InteractionResult.PASS;
        }


        ElectricItem.manager.use(stack, 10, player);


        IUCore.proxy.messagePlayer(
                player,
                Localization.translate("iu.wind_meter.info") + String.format(
                        "%.1f",
                        WindSystem.windSystem.getWind_Strength()
                ) + " m/s"
        );


        return InteractionResult.SUCCESS_SERVER.heldItemTransformedTo(stack);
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
            this.nameItem = "item." + pathBuilder.toString().split("\\.")[2];
        }

        return this.nameItem;
    }
}
