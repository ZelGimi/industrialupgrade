package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.storage.StorageNetwork;
import com.denfop.containermenu.ContainerCraftMonitor;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMonitor;
import com.denfop.containermenu.ContainerPatternMonitor;
import com.denfop.network.NetworkItemStackCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;

public class PacketRemoveShiftStack implements IPacket {

    private CustomPacketBuffer buffer;

    public PacketRemoveShiftStack() {
    }

    public PacketRemoveShiftStack(Player player, ItemStack stack, Level level, BlockPos pos) {
        this.buffer = new CustomPacketBuffer(level.registryAccess());
        buffer.writeByte(getId());
        buffer.writeVarInt(player.containerMenu.containerId);
        buffer.writeBlockPos(pos);
        NetworkItemStackCodec.STACK.encode(buffer, stack);
        IUCore.network.getClient().sendPacket(this, buffer);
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
        return 116;
    }

    @Override
    public void readPacket(CustomPacketBuffer input, Player player) {
        int menuId = input.readVarInt();
        BlockPos pos = input.readBlockPos();
        if (!(player instanceof ServerPlayer serverPlayer)
                || !(player.containerMenu instanceof ContainerMenuBase<?> menu)
                || menu.containerId != menuId || !menu.stillValid(player)
                || !serverPlayer.level().hasChunkAt(pos)
                || serverPlayer.level().getBlockEntity(pos) != menu.base
                || !serverPlayer.isWithinBlockInteractionRange(pos, 4.0)) {
            return;
        }

        StorageNetwork network = switch (menu) {
            case ContainerMonitor monitor -> monitor.base.network;
            case ContainerPatternMonitor monitor -> monitor.base.network;
            case ContainerCraftMonitor monitor -> monitor.base.network;
            default -> null;
        };
        if (network == null) return;

        ItemStack request = NetworkItemStackCodec.STACK.decode(input);
        if (input.isReadable() || request.isEmpty()) return;
        if (network.withdrawMonitorItems(request, PlayerInventoryWrapper.of(player).getMainSlots()) > 0) {
            menu.broadcastChanges();
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
