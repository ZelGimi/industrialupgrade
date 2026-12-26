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
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.CarriedSlotWrapper;

import java.io.IOException;
import java.util.UUID;

public class PacketRemoveStack implements IPacket {

    private CustomPacketBuffer buffer;

    public PacketRemoveStack() {

    }

    public PacketRemoveStack(Player player, FluidStack stack, Level level, BlockPos pos) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer(level.registryAccess());
        customPacketBuffer.writeByte(getId());

        try {
            EncoderHandler.encode(customPacketBuffer, pos);
            EncoderHandler.encode(customPacketBuffer, level);
            EncoderHandler.encode(customPacketBuffer, player.getUUID());
            EncoderHandler.encode(customPacketBuffer, stack);
        } catch (IOException e) {
            throw new RuntimeException("Failed to encode PacketRemoveStack", e);
        }
        this.buffer = customPacketBuffer;
        IUCore.network.getClient().sendPacket(this, customPacketBuffer);
    }

    public PacketRemoveStack(Player player, ItemStack stack, Level level, BlockPos pos) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer(level.registryAccess());
        customPacketBuffer.writeByte(getId());

        try {
            EncoderHandler.encode(customPacketBuffer, pos);
            EncoderHandler.encode(customPacketBuffer, level);
            EncoderHandler.encode(customPacketBuffer, player.getUUID());
            EncoderHandler.encode(customPacketBuffer, stack);
        } catch (IOException e) {
            throw new RuntimeException("Failed to encode PacketRemoveStack", e);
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
        buffer = customPacketBuffer;
    }

    @Override
    public byte getId() {
        return 112;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player player) {
        try {
            BlockPos pos = (BlockPos) DecoderHandler.decode(customPacketBuffer);
            Level level = (Level) DecoderHandler.decode(customPacketBuffer);
            if (level == null || !level.dimension().equals(player.level().dimension())) return;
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
                ItemStack result = network.exchangeMonitorFluid(menu.getCarried(), fluid, false, stack -> true);
                if (result == null) return;
                menu.setCarried(result);
            } else {
                if (!(request instanceof ItemStack stack) || stack.isEmpty()) return;
                var cursor = CarriedSlotWrapper.of(menu);
                if (network.withdrawMonitorItems(stack, cursor) == 0) return;
            }
            menu.broadcastChanges();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
