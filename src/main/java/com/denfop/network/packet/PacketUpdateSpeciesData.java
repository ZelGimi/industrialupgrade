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
        buffer.writeUtf(SpeciesDataLoader.networkSnapshot(), SpeciesDataLoader.MAX_SNAPSHOT_SIZE);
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
        SpeciesDataLoader.acceptNetworkSnapshot(
                buffer.readUtf(SpeciesDataLoader.MAX_SNAPSHOT_SIZE));
        if (player != null && !SpeciesDataLoader.hasServer())
            CropInit.initBiomes(player.level().registryAccess().lookupOrThrow(Registries.BIOME));
        IUCore.proxy.refreshCropModels();
    }
}
