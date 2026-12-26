package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.blockentity.storage.BlockEntityCraftMonitor;
import com.denfop.blockentity.storage.BlockEntityFluidMonitor;
import com.denfop.blockentity.storage.BlockEntityMonitor;
import com.denfop.blockentity.storage.BlockEntityPatternMonitor;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.utils.FluidHandlerFix;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.io.IOException;
import java.util.UUID;

public class PacketAddStack implements IPacket {
    public PacketAddStack() {
    }

    public PacketAddStack(Player player, ItemStack stack, BlockPos pos) {
        CustomPacketBuffer buffer = new CustomPacketBuffer();
        buffer.writeByte(getId());

        try {
            EncoderHandler.encode(buffer, pos);
            EncoderHandler.encode(buffer, player.getUUID());
            EncoderHandler.encode(buffer, stack);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        IUCore.network.getClient().sendPacket(buffer);
    }

    public PacketAddStack(Player player, FluidStack stack, BlockPos pos) {
        CustomPacketBuffer buffer = new CustomPacketBuffer();
        buffer.writeByte(getId());

        try {
            EncoderHandler.encode(buffer, pos);
            EncoderHandler.encode(buffer, player.getUUID());
            EncoderHandler.encode(buffer, stack);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        IUCore.network.getClient().sendPacket(buffer);
    }

    @Override
    public byte getId() {
        return 114;
    }

    @Override
    public void readPacket(
            final CustomPacketBuffer buffer,
            final Player player
    ) {
        try {
            BlockPos pos = (BlockPos) DecoderHandler.decode(buffer);
            UUID uuid = (UUID) DecoderHandler.decode(buffer);

            if (!player.getUUID().equals(uuid)) {
                return;
            }

            var blockEntity = player.level().getBlockEntity(pos);

            if (blockEntity instanceof BlockEntityFluidMonitor controller) {
                FluidStack requested =
                        (FluidStack) DecoderHandler.decode(buffer);

                if (controller.network != null && !requested.isEmpty()) {
                    handleFluidStack(player, controller, requested);
                }

                return;
            }

            if (blockEntity instanceof BlockEntityPatternMonitor controller) {
                ItemStack stack =
                        (ItemStack) DecoderHandler.decode(buffer);

                if (controller.network == null || stack.isEmpty()) {
                    return;
                }

                ItemStack carried = player.containerMenu.getCarried();

                if (carried.isEmpty()) {
                    return;
                }

                int count = Math.min(
                        Math.min(controller.network.canAdd(stack), stack.getCount()),
                        carried.getCount()
                );

                if (count <= 0) {
                    return;
                }

                ItemStack accepted = stack.copy();
                accepted.setCount(count);

                controller.network.addStack(
                        accepted.getItem(),
                        accepted.getTag(),
                        count
                );

                ItemStack remaining = carried.copy();
                remaining.shrink(count);
                player.containerMenu.setCarried(remaining);

                new PackerUpdateClientAddStack(player, accepted);
                return;
            }
            if (blockEntity instanceof BlockEntityCraftMonitor controller) {
                ItemStack stack =
                        (ItemStack) DecoderHandler.decode(buffer);

                if (controller.network == null || stack.isEmpty()) {
                    return;
                }

                ItemStack carried = player.containerMenu.getCarried();

                if (carried.isEmpty()) {
                    return;
                }

                int count = Math.min(
                        Math.min(controller.network.canAdd(stack), stack.getCount()),
                        carried.getCount()
                );

                if (count <= 0) {
                    return;
                }

                ItemStack accepted = stack.copy();
                accepted.setCount(count);

                controller.network.addStack(
                        accepted.getItem(),
                        accepted.getTag(),
                        count
                );

                ItemStack remaining = carried.copy();
                remaining.shrink(count);
                player.containerMenu.setCarried(remaining);

                new PackerUpdateClientAddStack(player, accepted);
                return;
            }

            if (blockEntity instanceof BlockEntityMonitor controller) {
                ItemStack stack =
                        (ItemStack) DecoderHandler.decode(buffer);

                if (controller.network == null || stack.isEmpty()) {
                    return;
                }

                ItemStack carried = player.containerMenu.getCarried();

                if (carried.isEmpty()) {
                    return;
                }

                int count = Math.min(
                        Math.min(controller.network.canAdd(stack), stack.getCount()),
                        carried.getCount()
                );

                if (count <= 0) {
                    return;
                }

                ItemStack accepted = stack.copy();
                accepted.setCount(count);

                controller.network.addStack(
                        accepted.getItem(),
                        accepted.getTag(),
                        count
                );

                ItemStack remaining = carried.copy();
                remaining.shrink(count);
                player.containerMenu.setCarried(remaining);

                new PackerUpdateClientAddStack(player, accepted);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void handleFluidStack(
            Player player,
            BlockEntityFluidMonitor controller,
            FluidStack requested
    ) {
        ItemStack carried = player.containerMenu.getCarried();

        if (carried.isEmpty() || requested.isEmpty()) {
            return;
        }

        int carriedCount = carried.getCount();

        ItemStack singleContainer = carried.copy();
        singleContainer.setCount(1);

        if (!FluidHandlerFix.hasFluidHandler(singleContainer)) {
            return;
        }

        IFluidHandlerItem simulatedHandler =
                FluidHandlerFix.getFluidHandler(singleContainer);

        if (simulatedHandler == null) {
            return;
        }

        FluidStack contained = simulatedHandler.drain(
                Integer.MAX_VALUE,
                IFluidHandler.FluidAction.SIMULATE
        );

        if (contained == null
                || contained.isEmpty()
                || !contained.isFluidEqual(requested)) {
            return;
        }

        int requestedAmount = Math.min(
                requested.getAmount(),
                contained.getAmount()
        );

        if (requestedAmount <= 0) {
            return;
        }

        FluidStack toInsert = contained.copy();
        toInsert.setAmount(requestedAmount);

        int acceptedAmount = Math.max(
                0,
                Math.min(
                        controller.network.canAdd(toInsert),
                        requestedAmount
                )
        );

        if (acceptedAmount <= 0) {
            return;
        }

        ItemStack workingContainer = carried.copy();
        workingContainer.setCount(1);

        if (!FluidHandlerFix.hasFluidHandler(workingContainer)) {
            return;
        }

        IFluidHandlerItem executeHandler =
                FluidHandlerFix.getFluidHandler(workingContainer);

        if (executeHandler == null) {
            return;
        }

        FluidStack drainRequest = contained.copy();
        drainRequest.setAmount(acceptedAmount);

        FluidStack drained = executeHandler.drain(
                drainRequest,
                IFluidHandler.FluidAction.EXECUTE
        );

        if (drained == null
                || drained.isEmpty()
                || drained.getAmount() != acceptedAmount
                || !drained.isFluidEqual(requested)) {
            return;
        }

        ItemStack resultContainer = executeHandler.getContainer().copy();

        controller.network.addStack(
                drained.getFluid(),
                drained.getTag(),
                drained.getAmount()
        );

        if (carriedCount == 1) {
            player.containerMenu.setCarried(resultContainer);
        } else {
            ItemStack remaining = carried.copy();
            remaining.shrink(1);

            player.containerMenu.setCarried(remaining);

            if (!resultContainer.isEmpty()) {
                ItemStack returnedContainer = resultContainer.copy();

                if (!player.getInventory().add(returnedContainer)
                        && !returnedContainer.isEmpty()) {
                    player.drop(returnedContainer, false);
                }
            }
        }

        player.containerMenu.broadcastChanges();

        new PackerUpdateClientAddStack(
                player,
                player.containerMenu.getCarried().copy(),
                true
        );
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
