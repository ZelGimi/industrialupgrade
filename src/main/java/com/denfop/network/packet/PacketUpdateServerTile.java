package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.network.IUpdatableTileEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

public class PacketUpdateServerTile implements IPacket {

    private CustomPacketBuffer buffer;

    public PacketUpdateServerTile() {

    }

    public PacketUpdateServerTile(BlockEntity te, double event) {
        var level = te.getLevel();
        Player player = IUCore.proxy.getPlayerInstance();
        if (level == null || player == null || !Double.isFinite(event)
                || !(player.containerMenu instanceof ContainerMenuBase<?> menu) || menu.base != te) {
            return;
        }
        CustomPacketBuffer buffer = new CustomPacketBuffer(64, level.registryAccess());
        buffer.writeByte(this.getId());
        new MenuTileCommand(new MenuTileAddress(menu.containerId, level.dimension(), te.getBlockPos()), event).write(buffer);
        this.buffer = buffer;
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
        return 5;
    }

    @Override
    public void readPacket(final CustomPacketBuffer is, final Player entityPlayer) {
        MenuTileCommand command = MenuTileCommand.read(is);
        if (!(entityPlayer instanceof ServerPlayer player)
                || !(player.containerMenu instanceof ContainerMenuBase<?> menu)
                || !(menu.base instanceof BlockEntity tile)
                || !(tile instanceof IUpdatableTileEvent target)
                || !menu.stillValid(player)) {
            return;
        }
        var level = player.level();
        if (tile.getLevel() == level && command.address().matches(menu.containerId, level.dimension(), tile.getBlockPos())
                && level.hasChunkAt(tile.getBlockPos()) && level.getBlockEntity(tile.getBlockPos()) == tile) {
            target.updateTileServer(player, command.action());
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }


}
