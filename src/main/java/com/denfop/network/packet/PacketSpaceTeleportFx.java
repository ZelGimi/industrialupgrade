package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.client.space.SpaceTeleportClientState;
import com.denfop.items.space.teleport.SpaceTeleportFxType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class PacketSpaceTeleportFx implements IPacket {
    private CustomPacketBuffer buffer;

    public PacketSpaceTeleportFx() {
    }

    public PacketSpaceTeleportFx(
            final ServerPlayer player,
            final SpaceTeleportFxType type,
            final int durationTicks,
            final String bodyName,
            final boolean reverse
    ) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeByte(getId());
        buffer.writeInt(type.ordinal());
        buffer.writeInt(durationTicks);
        buffer.writeString(bodyName == null ? "" : bodyName);
        buffer.writeBoolean(reverse);
        this.buffer = buffer;
        IUCore.network.getServer().sendPacket(this, buffer, player);
        try {
        com.denfop.items.space.teleport.TeleportWorldFx.pulse(player, type);
        SpaceTeleportFxType observer = switch (type) {
                case OUTBOUND_CHARGE, RETURN_CHARGE -> SpaceTeleportFxType.OBSERVER_CHARGE;
                case ARRIVAL, RETURN_ARRIVAL -> SpaceTeleportFxType.OBSERVER_ARRIVAL;
                case NONE -> SpaceTeleportFxType.OBSERVER_CANCEL;
                default -> null;
            };
        if (observer != null) {
            for (ServerPlayer other : player.serverLevel().players()) {
                if (other != player && other.distanceToSqr(player) <= 4096D)
                        new PacketSpaceTeleportFx(other, observer, durationTicks, player.getUUID().toString(),
                                reverse);
                }
            }
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().warn("[IU/Teleport] Cosmetic observer effect failed", e);
        }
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
        return 94;
    }

    @Override
    public void readPacket(final CustomPacketBuffer buffer, final Player entityPlayer) {
        SpaceTeleportClientState.INSTANCE.startFx(
                SpaceTeleportFxType.byOrdinal(buffer.readInt()),
                buffer.readInt(),
                buffer.readString(),
                buffer.readBoolean()
        );
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.SERVER;
    }
}
