package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.space.IBody;
import com.denfop.api.space.SpaceNet;
import com.denfop.api.space.colonies.api.IColony;
import com.denfop.containermenu.ContainerMenuResearchTableSpace;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class PacketDeleteColony implements IPacket {

    private static final int MAX_BODY_NAME_LENGTH = 256;
    private CustomPacketBuffer buffer;

    public PacketDeleteColony() {
    }

    public PacketDeleteColony(Player player, IBody body) {
        buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeByte(getId());
        buffer.writeVarInt(player.containerMenu.containerId);
        buffer.writeUtf(body.getName(), MAX_BODY_NAME_LENGTH);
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
        return 51;
    }

    @Override
    public void readPacket(CustomPacketBuffer input, Player player) {
        int menuId = input.readVarInt();
        String bodyName = input.readUtf(MAX_BODY_NAME_LENGTH);
        if (input.isReadable() || !(player instanceof ServerPlayer serverPlayer)
                || !(player.containerMenu instanceof ContainerMenuResearchTableSpace menu)
                || menu.containerId != menuId || !menu.stillValid(player)) {
            return;
        }

        var table = menu.base;
        IColony colony = table.colony;
        if (table.getLevel() != serverPlayer.level()
                || !serverPlayer.level().hasChunkAt(table.getBlockPos())
                || serverPlayer.level().getBlockEntity(table.getBlockPos()) != table
                || !serverPlayer.isWithinBlockInteractionRange(table.getBlockPos(), 4.0)
                || !player.getUUID().equals(table.getPlayer())
                || colony == null || !player.getUUID().equals(colony.getFakePlayer())
                || table.body != colony.getBody()
                || !colony.getBody().getName().equals(bodyName)) {
            return;
        }

        SpaceNet.instance.getColonieNet().removeColony(colony, player.getUUID());
        table.colony = null;
        table.setChanged();
        menu.broadcastChanges();
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
