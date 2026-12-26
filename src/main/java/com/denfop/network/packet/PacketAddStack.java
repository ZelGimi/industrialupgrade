package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.storage.StorageNetwork;
import com.denfop.containermenu.ContainerCraftMonitor;
import com.denfop.containermenu.ContainerFluidMonitor;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMonitor;
import com.denfop.containermenu.ContainerPatternMonitor;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.CarriedSlotWrapper;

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
            final Player player
    ) {
        try {
            BlockPos pos = (BlockPos) DecoderHandler.decode(customPacketBuffer);
            UUID uuid = (UUID) DecoderHandler.decode(customPacketBuffer);
            if (!player.getUUID().equals(uuid) || !(player.containerMenu instanceof ContainerMenuBase<?> menu)
                    || !menu.stillValid(player) || !player.isWithinBlockInteractionRange(pos, 4.0)
                    || !player.level().hasChunkAt(pos) || player.level().getBlockEntity(pos) != menu.base) return;

            StorageNetwork network = switch (menu) {
                case ContainerFluidMonitor monitor -> monitor.base.network;
                case ContainerMonitor monitor -> monitor.base.network;
                case ContainerPatternMonitor monitor -> monitor.base.network;
                case ContainerCraftMonitor monitor -> monitor.base.network;
                default -> null;
            };
            if (network == null || !network.hasFreeEnergy()) return;

            Object request = DecoderHandler.decode(customPacketBuffer);
            if (customPacketBuffer.isReadable()) return;
            if (menu instanceof ContainerFluidMonitor) {
                if (!(request instanceof FluidStack fluid)) return;
                ItemStack result = network.exchangeMonitorFluid(menu.getCarried(), fluid, true, stack -> true);
                if (result == null) return;
                menu.setCarried(result);
            } else {
                if (!(request instanceof ItemStack stack) || stack.isEmpty()) return;
                var cursor = CarriedSlotWrapper.of(menu);
                if (network.depositMonitorItems(stack, cursor, 0) == 0) return;
            }
            menu.broadcastChanges();
        } catch (IOException e) {
            throw new RuntimeException("Failed to decode PacketAddStack", e);
        }
    }


    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}