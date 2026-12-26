package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.space.IBody;
import com.denfop.api.space.SpaceNet;
import com.denfop.containermenu.ContainerMenuResearchTableSpace;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.util.UUID;

public class PacketCreateColony implements IPacket {
    private CustomPacketBuffer buffer;

    ;

    public PacketCreateColony() {
    }

    public PacketCreateColony(Player player, IBody iBody) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer(player.registryAccess());
        customPacketBuffer.writeByte(getId());
        try {
            EncoderHandler.encode(customPacketBuffer, player.getUUID());
            customPacketBuffer.writeBoolean(iBody != null);
            if (iBody != null) {
                customPacketBuffer.writeString(iBody.getName());
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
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
        return 45;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        try {
            UUID uuid = (UUID) DecoderHandler.decode(customPacketBuffer);
            if (entityPlayer.getUUID().equals(uuid)) {
                boolean hasBody = customPacketBuffer.readBoolean();
                if (hasBody) {
                    String body = customPacketBuffer.readString();
                    IBody body1 = SpaceNet.instance.getBodyFromName(body);
                    if (!(entityPlayer.containerMenu instanceof ContainerMenuResearchTableSpace menu)
                            || !entityPlayer.getUUID().equals(menu.base.getPlayer())) {
                        entityPlayer.displayClientMessage(Component.translatable("iu.space.colony.create.owner"),
                                false);
                        return;
                    }
                    if (body1 == null) {
                        entityPlayer.displayClientMessage(Component.translatable("iu.space.colony.create.unsupported"),
                                false);
                        return;
                    }
                    menu.base.body = body1;
                    menu.base.timer = 5;
                    SpaceNet.instance.getColonieNet().addColony(body1, entityPlayer);
                    if (entityPlayer instanceof ServerPlayer serverPlayer) {
                        new PacketUpdateFieldContainerTile(menu.base, serverPlayer);
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
