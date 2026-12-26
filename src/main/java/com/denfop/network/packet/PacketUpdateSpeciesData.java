package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.crop.CropInit;
import com.denfop.datagen.loader.SpeciesDataLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class PacketUpdateSpeciesData implements IPacket {
    private CustomPacketBuffer buffer;

    public PacketUpdateSpeciesData() {}

    public PacketUpdateSpeciesData(ServerPlayer player) {
        buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeByte(getId());
        buffer.writeString(SpeciesDataLoader.networkSnapshot());
        IUCore.network.getServer().sendPacket(this, buffer, player);
    }

    @Override
    public byte getId() {
        return 76;
    }

    @Override
    public CustomPacketBuffer getPacketBuffer() {
        return buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer buffer) {
        this.buffer = buffer;
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.SERVER;
    }

    @Override
    public void readPacket(CustomPacketBuffer buffer, Player player) {
        SpeciesDataLoader.acceptNetworkSnapshot(buffer.readString());
        if (player != null && !com.denfop.api.crop.CropRegistryData.hasServer())
            CropInit.refreshBiomes(player.level().registryAccess().registryOrThrow(Registries.BIOME));
    }
}
