package com.denfop.items.relocator;


import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import com.denfop.config.ModConfig;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.containermenu.ContainerMenuLeadBox;
import com.denfop.datacomponent.ContainerItem;
import com.denfop.items.BaseEnergyItem;
import com.denfop.items.IItemStackInventory;
import com.denfop.items.bags.ItemStackLeadBox;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.IUpdatableItemStackEvent;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.util.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

public class ItemRelocator extends BaseEnergyItem implements IItemStackInventory, IUpdatableItemStackEvent {
    public ItemRelocator(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemRelocator")), ModConfig.itemDouble("relocator_energy_capacity", 10000000.0D), ModConfig.itemDouble("relocator_transfer_limit", 8192.0D), 3);

    }

    @Override
    public void appendHoverText(ItemStack p_41421_, TooltipContext p_339594_, TooltipDisplay display, Consumer<Component> p_41423_, TooltipFlag p_41424_) {
        super.appendHoverText(p_41421_, p_339594_, display, p_41423_, p_41424_);
        p_41423_.accept(Component.literal(Localization.translate("iu.relocator.info")));
        p_41423_.accept(Component.literal(Localization.translate("iu.relocator.info1")));
        p_41423_.accept(Component.literal(Localization.translate("iu.relocator.info2")));
    }

    @Override
    public void updateField(final String name, final CustomPacketBuffer buffer, final ItemStack stack) {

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
            this.nameItem = "iu.relocator.name";
        }

        return this.nameItem;
    }

    @Override
    public void updateEvent(final int event, final ItemStack stack) {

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
        if (!world.isClientSide()) {
            save(stack, player);

            CustomPacketBuffer growingBuffer = new CustomPacketBuffer(world.registryAccess());

            growingBuffer.writeByte(1);

            growingBuffer.flip();
            player.openMenu(getInventory(player, player.getItemInHand(hand)), buf -> buf.writeBytes(growingBuffer));


            return InteractionResult.SUCCESS_SERVER.heldItemTransformedTo(player.getItemInHand(hand));


        }

        return InteractionResult.PASS;
    }

    public CustomWorldContainer getInventory(Player player, ItemStack stack) {
        return new ItemStackRelocator(player, stack);
    }

    public void save(ItemStack stack, Player player) {
        ContainerItem containerItem = ContainerItem.getContainer(stack);
        containerItem = containerItem.updateOpen(stack, true);
        containerItem.updateSlot(stack, player.getInventory().getSelectedSlot());
    }
}
