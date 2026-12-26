package com.denfop.items.energy;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.item.energy.EnergyItem;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.ElectricItem;
import com.denfop.utils.ModUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ItemBatterySU extends Item implements IItemTab {
    public int capacity;
    public int tier;

    public ItemBatterySU(int capacity1, int tier1) {
        super(new Properties().setId(ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "single_use_battery")))
                .overrideDescription("iu.single_use_battery"));
        this.capacity = capacity1;
        this.tier = tier1;
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = ModUtils.get(player, hand);
        double energy = this.capacity;

        for (int i = 0; i < 9 && energy > 0.0; ++i) {
            ItemStack target = player.getInventory().getNonEquipmentItems().get(i);
            if (!target.isEmpty() && target != stack && target.getItem() instanceof EnergyItem) {
                energy -= ElectricItem.manager.charge(target, energy, this.tier, true, false);
            }
        }

        return InteractionResult.PASS;
    }


    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.RecourseTab;
    }
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.translatable("iu.battery.energy_tier", tier));
    }

}
