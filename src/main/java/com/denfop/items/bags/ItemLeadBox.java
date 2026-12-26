package com.denfop.items.bags;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerLevel;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.client.Minecraft;

import com.denfop.IUCore;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.containermenu.ContainerMenuLeadBox;
import com.denfop.datacomponent.ContainerItem;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.items.IItemStackInventory;
import com.denfop.items.reactors.IRadioactiveItemType;
import com.denfop.items.reactors.ItemBaseRod;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.potion.IUPotion;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemLeadBox extends Item implements IItemStackInventory, IItemTab {
    private final int slots;
    private String nameItem;

    public ItemLeadBox(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemLeadBox")).stacksTo(1));
        this.slots = 27;
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            p_41392_.add(new ItemStack(this, 1));
        }
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.EnergyTab;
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

    public CustomWorldContainer getInventory(Player player, ItemStack stack) {
        return new ItemStackLeadBox(player, stack, this.slots);
    }

    public void save(ItemStack stack, Player player) {
        ContainerItem containerItem = ContainerItem.getContainer(stack);
        containerItem = containerItem.updateOpen(stack, true);
        containerItem.updateSlot(stack, player.getInventory().getSelectedSlot());
    }

    @Override
    public void inventoryTick(
            ItemStack stack,
            ServerLevel world,
            Entity entity,
            @Nullable EquipmentSlot equipmentSlot
    ) {
        super.inventoryTick(stack, world, entity, equipmentSlot);

        if (!(entity instanceof Player)) {
            return;
        }
        Player player = (Player) entity;

        ContainerItem containerItem = ContainerItem.getContainer(stack);

        if (containerItem.open()) {
            if (!containerItem.isInOriginalSlot(player, stack) && !world.isClientSide() && !stack.isEmpty() && player.containerMenu instanceof ContainerMenuLeadBox) {
                ItemStackLeadBox toolbox = ((ContainerMenuLeadBox) player.containerMenu).base;
                if (toolbox.isThisContainer(stack)) {
                    toolbox.saveAsThrown(stack);
                    player.closeContainer();
                    containerItem.updateOpen(stack, false);
                }
            }
        }

        if (world.getGameTime() % 40 == 0) {
            if (!(player.containerMenu instanceof ContainerMenuLeadBox)) {
                boolean rod = stack.getOrDefault(DataComponentsInit.ACTIVE, false);
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack currentStack = player.getInventory().getItem(i);
                    if (currentStack.getItem() instanceof IRadioactiveItemType) {
                        if (!rod && currentStack.getItem() instanceof ItemBaseRod) {
                            continue;
                        }
                        ItemStackLeadBox box = (ItemStackLeadBox) getInventory(player, stack);
                        if (box.canAdd(currentStack)) {
                            box.add(currentStack);
                            player.removeEffect(IUPotion.rad);
                            player.getInventory().setItem(i, ItemStack.EMPTY);
                            player.containerMenu.broadcastChanges();
                            box.setChanged();
                        }
                    }
                }
            }
        }
    }


    @Override
    public void appendHoverText(
            ItemStack stack,
            @Nullable TooltipContext world,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag flag
    ) {
        tooltip.accept(Component.translatable("iu.radiationbox"));

        boolean rod = stack.getOrDefault(DataComponentsInit.ACTIVE, false);
        tooltip.accept(Component.translatable("message.text.mode_no_instrument").append(": ")
                .append(rod ? Component.translatable("message.leadbox.enable") : Component.translatable("message.leadbox.disable")));

        if (!Minecraft.getInstance().hasShiftDown()) {
            tooltip.accept(Component.translatable("press.lshift"));
        } else {
            tooltip.accept(Component.translatable("iu.changemode_key").append(Component.translatable("iu.changemode_rcm1")).append(" + SHIFT"));
        }
        super.appendHoverText(stack, world, display, tooltip, flag);
    }

    @Override
    public boolean onDroppedByPlayer(@Nonnull ItemStack stack, @Nonnull Player player) {
        if (!player.level().isClientSide() && !stack.isEmpty() && player.containerMenu instanceof ContainerMenuLeadBox) {
            ItemStackLeadBox toolbox = ((ContainerMenuLeadBox) player.containerMenu).base;
            if (toolbox.isThisContainer(stack)) {
                toolbox.saveAndThrow(stack);
                player.closeContainer();
            }
        }
        return true;
    }

    @Override
    @Nonnull
    public InteractionResult use(@Nonnull Level world, @Nonnull Player player, @Nonnull InteractionHand hand) {
        ItemStack stack = ModUtils.get(player, hand);

        if (!world.isClientSide() && !player.isShiftKeyDown()) {
            save(stack, player);

            CustomPacketBuffer growingBuffer = new CustomPacketBuffer(world.registryAccess());

            growingBuffer.writeByte(1);

            growingBuffer.flip();
            player.openMenu(getInventory(player, player.getItemInHand(hand)), buf -> buf.writeBytes(growingBuffer));


            return InteractionResult.SUCCESS_SERVER.heldItemTransformedTo(player.getItemInHand(hand));

        } else if (!world.isClientSide() && player.isShiftKeyDown()) {
            boolean rod = !stack.getOrDefault(DataComponentsInit.ACTIVE, false);
            stack.set(DataComponentsInit.ACTIVE, rod);

            if (rod) {
                IUCore.proxy.messagePlayer(
                        player,
                        ChatFormatting.GREEN + Localization.translate("message.text.mode_no_instrument") + ": "
                                + Localization.translate("message.leadbox.enable")
                );
            } else {
                IUCore.proxy.messagePlayer(
                        player,
                        ChatFormatting.RED + Localization.translate("message.text.mode_no_instrument") + ": "
                                + Localization.translate("message.leadbox.disable")
                );
            }
            return InteractionResult.SUCCESS_SERVER.heldItemTransformedTo(stack);
        }

        return InteractionResult.PASS;
    }

    public boolean canInsert(Player player, ItemStack stack, ItemStack stack1) {
        ItemStackLeadBox box = (ItemStackLeadBox) getInventory(player, stack);
        boolean rod = stack.getOrDefault(DataComponentsInit.ACTIVE, false);
        if (stack1.getItem() instanceof IRadioactiveItemType) {
            if (!rod) {
                return !(stack1.getItem() instanceof ItemBaseRod);
            } else {
                return box.canAdd(stack1);
            }
        }
        return false;
    }

    public void insert(Player player, ItemStack stack, ItemStack stack1) {
        ItemStackLeadBox box = (ItemStackLeadBox) getInventory(player, stack);
        box.add(stack1);
        box.setChanged();
    }
}
