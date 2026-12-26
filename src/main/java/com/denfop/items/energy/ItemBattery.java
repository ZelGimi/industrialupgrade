package com.denfop.items.energy;

import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerLevel;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.client.Minecraft;

import com.denfop.IUCore;
import com.denfop.api.item.energy.EnergyItem;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.items.BaseEnergyItem;
import com.denfop.items.IProperties;
import com.denfop.utils.ElectricItem;
import com.denfop.utils.ModUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;


public class ItemBattery extends BaseEnergyItem implements IProperties {

    private static final int maxLevel = 4;
    public final boolean wirelessCharge;

    public ItemBattery(ResourceKey<Item> key, double maxCharge, double transferLimit, int tier, boolean wirelessCharge) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemBattery")).component(DataComponentsInit.MODE, 0), maxCharge, transferLimit, tier);
        this.wirelessCharge = wirelessCharge;
        IUCore.proxy.addProperties(this);
    }

    public ItemBattery(ResourceKey<Item> key, double maxCharge, double transferLimit, int tier) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemBattery")).component(DataComponentsInit.MODE, 0), maxCharge, transferLimit, tier);
        this.wirelessCharge = false;
        IUCore.proxy.addProperties(this);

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


    @Override
    public void appendHoverText(
            ItemStack stack, @Nullable TooltipContext world, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag
    ) {
        if (this.wirelessCharge) {
            int mode = stack.getOrDefault(DataComponentsInit.MODE, 0);
            if (mode > 4 || mode < 0) {
                mode = 0;
            }

            tooltip.accept(Component.translatable("message.text.mode")
                    .append(": ")
                    .append(Component.translatable("message.battery.mode." + mode))
                    .withStyle(ChatFormatting.GREEN));

            if (!Minecraft.getInstance().hasShiftDown()) {
                tooltip.accept(Component.translatable("press.lshift"));
            } else {
                tooltip.accept(Component.translatable("iu.changemode_key")
                        .append(Component.translatable("iu.changemode_rcm1")));
            }
        }
        super.appendHoverText(stack, world, display, tooltip, flag);
        tooltip.accept(Component.translatable("iu.battery.energy_tier", getTierItem(stack)));
    }


    @Override
    public void inventoryTick(ItemStack itemStack, ServerLevel world, net.minecraft.world.entity.Entity entity, @Nullable EquipmentSlot slot) {
        if (!(entity instanceof Player player) || world.isClientSide() || !wirelessCharge) {
            return;
        }

        int mode = itemStack.getOrDefault(DataComponentsInit.MODE, 0);
        if (mode < 1 || mode > 4) return;

        if (world.getGameTime() % ((mode == 4) ? 40 : 10) == 0) {
            boolean transferred = false;

            switch (mode) {
                case 1 -> transferred = chargeItems(player.getInventory().getNonEquipmentItems().subList(0, Inventory.getSelectionSize()), itemStack);
                case 2 -> transferred = chargeItems(player.getInventory().getNonEquipmentItems(), itemStack);
                case 3 -> transferred = chargeItems(ModUtils.getArmorItems(player), itemStack);
                case 4 -> {
                    transferred = chargeItems(ModUtils.getArmorItems(player), itemStack);
                    transferred |= chargeItems(player.getInventory().getNonEquipmentItems(), itemStack);
                }
            }

            if (transferred) {
                player.containerMenu.broadcastChanges();
            }
        }
    }

    private boolean chargeItems(Iterable<ItemStack> inventory, ItemStack battery) {
        boolean transferred = false;
        for (ItemStack stack : inventory) {
            if (!stack.isEmpty() && stack.getItem() instanceof EnergyItem && !(stack.getItem() instanceof ItemBattery)) {
                double transfer = ElectricItem.manager.discharge(battery, 2.0D * this.transferLimit, Integer.MAX_VALUE, true, true, true);
                if (transfer > 0) {
                    transfer = ElectricItem.manager.charge(stack, transfer, Integer.MAX_VALUE, true, false);
                    if (transfer > 0) {
                        ElectricItem.manager.discharge(battery, transfer, Integer.MAX_VALUE, true, true, false);
                        transferred = true;
                    }
                }
            }
        }
        return transferred;
    }

    public boolean canProvideEnergy(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (wirelessCharge && IUCore.keyboard.isChangeKeyDown(player)) {
            if (world.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            int mode = (stack.getOrDefault(DataComponentsInit.MODE, 0) + 1) % 5;
            stack.set(DataComponentsInit.MODE, mode);
            player.getCooldowns().addCooldown(stack, 10);
            player.sendOverlayMessage(Component.translatable("message.text.mode").append(": ")
                    .append(Component.translatable("message.battery.mode." + mode)).withStyle(ChatFormatting.GREEN));
            return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
        }

        if (!world.isClientSide() && ModUtils.getSize(stack) == 1) {
            if (ElectricItem.manager.getCharge(stack) > 0.0D) {
                boolean transferred = false;

                for (int i = 0; i < Inventory.getSelectionSize(); ++i) {
                    ItemStack target = player.getInventory().getNonEquipmentItems().get(i);
                    if (!target.isEmpty() && target.getItem() instanceof EnergyItem && target != stack &&
                            !(ElectricItem.manager.discharge(target, Double.POSITIVE_INFINITY, Integer.MAX_VALUE, true, true, true) > 0.0D)) {
                        double transfer = ElectricItem.manager.discharge(stack, 2.0D * this.transferLimit, Integer.MAX_VALUE, true, true, true);
                        if (transfer > 0.0D) {
                            transfer = ElectricItem.manager.charge(target, transfer, this.tier, true, false);
                            if (transfer > 0.0D) {
                                ElectricItem.manager.discharge(stack, transfer, Integer.MAX_VALUE, true, true, false);
                                transferred = true;
                            }
                        }
                    }
                }

                if (transferred) {
                    player.containerMenu.broadcastChanges();
                }
            }

            return InteractionResult.SUCCESS_SERVER.heldItemTransformedTo(stack);
        } else {
            return InteractionResult.PASS;
        }
    }


    @Override
    public String[] properties() {
        return new String[]{"level"};
    }

    @Override
    public float getItemProperty(ItemStack stack, Level level, LivingEntity entity, int p174679, String property) {
        double damage = ElectricItem.manager.getCharge(stack);
        double maxDamage = ElectricItem.manager.getMaxCharge(stack);
        return (float) ((int) (ItemBattery.maxLevel * damage / maxDamage) * 0.25);
    }


}
