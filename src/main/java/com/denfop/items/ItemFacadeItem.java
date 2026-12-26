package com.denfop.items;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerLevel;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.IUCore;
import com.denfop.blockentity.transport.tiles.BlockEntityMultiCable;
import net.minecraft.world.item.context.UseOnContext;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.datacomponent.ContainerItem;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.ModUtils;
import net.minecraft.util.Util;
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

public class ItemFacadeItem extends Item implements IItemStackInventory, IItemTab {
    private final int slots;
    private String nameItem;

    public ItemFacadeItem(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemFacadeItem")).stacksTo(1));
        this.slots = 1;
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.ItemTab;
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
            this.nameItem = "iu.facadeitem";
        }

        return this.nameItem;
    }

    public CustomWorldContainer getInventory(Player player, ItemStack stack) {
        return new FacadeItemInventory(player, stack, this.slots);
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
            if (!containerItem.isInOriginalSlot(player, stack) && !world.isClientSide() && !stack.isEmpty() && player.containerMenu instanceof ContainerMenuFacadeItem) {
                FacadeItemInventory toolbox = ((ContainerMenuFacadeItem) player.containerMenu).base;
                if (toolbox.isThisContainer(stack)) {
                    toolbox.saveAsThrown(stack);
                    player.closeContainer();
                    containerItem.updateOpen(stack, false);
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

        super.appendHoverText(stack, world, display, tooltip, flag);
    }

    @Override
    public boolean onDroppedByPlayer(@Nonnull ItemStack stack, @Nonnull Player player) {
        if (!player.level().isClientSide() && !stack.isEmpty() && player.containerMenu instanceof ContainerMenuFacadeItem) {
            FacadeItemInventory toolbox = ((ContainerMenuFacadeItem) player.containerMenu).base;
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
        if (!world.isClientSide()) {
            save(stack, player);

            CustomPacketBuffer growingBuffer = new CustomPacketBuffer(player.registryAccess());

            growingBuffer.writeByte(1);

            growingBuffer.flip();
            player.openMenu(getInventory(player, player.getItemInHand(hand)), buf -> buf.writeBytes(growingBuffer));
        }

        return InteractionResult.SUCCESS.heldItemTransformedTo(player.getItemInHand(hand));

    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof BlockEntityMultiCable cable) {
            return cable.useFacadeTool(context.getItemInHand(), context.getClickedFace(),
                    context.getPlayer().isSecondaryUseActive());
        }
        return InteractionResult.PASS;
    }

    public boolean canInsert(Player player, ItemStack stack, ItemStack stack1) {

        return true;
    }

}
