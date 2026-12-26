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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

import java.io.IOException;
import java.util.UUID;

public class PacketAddStack implements IPacket {
    private CustomPacketBuffer buffer;

    public PacketAddStack() {
    }

    public PacketAddStack(Player player, ItemStack stack, BlockPos pos) {
        CustomPacketBuffer customPacketBuffer =
                new CustomPacketBuffer(player.registryAccess());

        customPacketBuffer.writeByte(getId());

        try {
            EncoderHandler.encode(customPacketBuffer, pos);
            EncoderHandler.encode(customPacketBuffer, player.getUUID());
            EncoderHandler.encode(customPacketBuffer, stack);
        } catch (IOException e) {
            throw new RuntimeException("Failed to encode item stack for PacketAddStack", e);
        }

        this.buffer = customPacketBuffer;
        IUCore.network.getClient().sendPacket(this, customPacketBuffer);
    }

    public PacketAddStack(Player player, FluidStack stack, BlockPos pos) {
        CustomPacketBuffer customPacketBuffer =
                new CustomPacketBuffer(player.registryAccess());

        customPacketBuffer.writeByte(getId());

        try {
            EncoderHandler.encode(customPacketBuffer, pos);
            EncoderHandler.encode(customPacketBuffer, player.getUUID());
            EncoderHandler.encode(customPacketBuffer, stack);
        } catch (IOException e) {
            throw new RuntimeException("Failed to encode fluid stack for PacketAddStack", e);
        }

        this.buffer = customPacketBuffer;
        IUCore.network.getClient().sendPacket(this, customPacketBuffer);
    }

    @Override
    public CustomPacketBuffer getPacketBuffer() {
        return buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer customPacketBuffer) {
        this.buffer = customPacketBuffer;
    }

    @Override
    public byte getId() {
        return 114;
    }

    @Override
    public void readPacket(
            final CustomPacketBuffer customPacketBuffer,
            final Player entityPlayer
    ) {
        try {
            BlockPos pos = (BlockPos) DecoderHandler.decode(customPacketBuffer);
            UUID uuid = (UUID) DecoderHandler.decode(customPacketBuffer);

            if (!entityPlayer.getUUID().equals(uuid)) {
                return;
            }

            if (entityPlayer.level().getBlockEntity(pos)
                    instanceof BlockEntityFluidMonitor controller) {
                FluidStack stack =
                        (FluidStack) DecoderHandler.decode(customPacketBuffer);

                if (controller.network != null && !stack.isEmpty()) {
                    handleFluidStack(entityPlayer, controller, stack);
                }

                return;
            }

            if (entityPlayer.level().getBlockEntity(pos)
                    instanceof BlockEntityPatternMonitor controller) {
                ItemStack stack =
                        (ItemStack) DecoderHandler.decode(customPacketBuffer);

                if (controller.network != null) {
                    int count = controller.network.canAdd(stack);

                    if (count > 0) {
                        stack.setCount(count);

                        controller.network.addStack(
                                stack.getItem(),
                                stack.getComponents(),
                                count
                        );

                        int count1 =
                                entityPlayer.containerMenu.getCarried().getCount() - count;

                        entityPlayer.containerMenu.setCarried(
                                entityPlayer.containerMenu.getCarried().split(count1)
                        );

                        new PackerUpdateClientAddStack(entityPlayer, stack);
                    }
                }

                return;
            }

            if (entityPlayer.level().getBlockEntity(pos)
                    instanceof BlockEntityCraftMonitor controller) {
                ItemStack stack =
                        (ItemStack) DecoderHandler.decode(customPacketBuffer);

                if (controller.network != null) {
                    int count = controller.network.canAdd(stack);

                    if (count > 0) {
                        stack.setCount(count);

                        controller.network.addStack(
                                stack.getItem(),
                                stack.getComponents(),
                                count
                        );

                        int count1 =
                                entityPlayer.containerMenu.getCarried().getCount() - count;

                        entityPlayer.containerMenu.setCarried(
                                entityPlayer.containerMenu.getCarried().split(count1)
                        );

                        new PackerUpdateClientAddStack(entityPlayer, stack);
                    }
                }

                return;
            }

            if (entityPlayer.level().getBlockEntity(pos)
                    instanceof BlockEntityMonitor controller) {
                ItemStack stack =
                        (ItemStack) DecoderHandler.decode(customPacketBuffer);

                if (controller.network != null) {
                    int count = controller.network.canAdd(stack);

                    if (count > 0) {
                        stack.setCount(count);

                        controller.network.addStack(
                                stack.getItem(),
                                stack.getComponents(),
                                count
                        );

                        int count1 =
                                entityPlayer.containerMenu.getCarried().getCount() - count;

                        entityPlayer.containerMenu.setCarried(
                                entityPlayer.containerMenu.getCarried().split(count1)
                        );

                        new PackerUpdateClientAddStack(entityPlayer, stack);
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to decode PacketAddStack", e);
        }
    }

    private void handleFluidStack(
            Player player,
            BlockEntityFluidMonitor controller,
            FluidStack requested
    ) {
        if (requested == null || requested.isEmpty()) {
            return;
        }

        ItemStack carried = player.containerMenu.getCarried();

        if (carried.isEmpty()) {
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

        if (contained == null || contained.isEmpty()) {
            return;
        }

        if (!FluidStack.isSameFluidSameComponents(contained, requested)) {
            return;
        }

        int desiredAmount = Math.min(
                requested.getAmount(),
                contained.getAmount()
        );

        if (desiredAmount <= 0) {
            return;
        }

        FluidStack toInsert = contained.copy();
        toInsert.setAmount(desiredAmount);

        int acceptedAmount = controller.network.canAdd(toInsert);
        acceptedAmount = Math.max(
                0,
                Math.min(acceptedAmount, desiredAmount)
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

        if (drained == null || drained.isEmpty()) {
            return;
        }

        if (drained.getAmount() != acceptedAmount) {
            return;
        }

        if (!FluidStack.isSameFluidSameComponents(drained, requested)) {
            return;
        }

        ItemStack resultContainer = executeHandler.getContainer();

        if (resultContainer == null) {
            return;
        }

        resultContainer = resultContainer.copy();

        controller.network.addStack(
                drained.getFluid(),
                drained.getComponents(),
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
