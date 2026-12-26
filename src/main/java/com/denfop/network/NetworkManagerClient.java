package com.denfop.network;

import com.denfop.IUCore;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.EnumTypePacket;
import com.denfop.network.packet.IPacket;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

public class NetworkManagerClient extends NetworkManager {


    public NetworkManagerClient() {
        IUCore.context.addListener(this::registerClientHandlers);
    }

    private void registerClientHandlers(RegisterClientPayloadHandlersEvent event) {
        for (IPacket packet : packetMap.values()) {
            if (packet.getPacketType() == EnumTypePacket.SERVER) {
                event.register(packet.type(), (payload, context) ->
                        payload.readPacket(payload.getPacketBuffer(), context.player()));
            }
        }
    }

    @Override
    public void sendPacket(IPacket buffer) {
        ClientPacketDistributor.sendToServer(makePacket(buffer));

    }

    public void sendPacket(IPacket packet, Player player, CustomPacketBuffer buffer) {
        ClientPacketDistributor.sendToServer(makePacket(packet, buffer));
    }

    protected boolean isClient() {
        return true;
    }


    public void onTickEnd(WorldData worldData) {
    }
}
