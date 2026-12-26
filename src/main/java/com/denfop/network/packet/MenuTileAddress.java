package com.denfop.network.packet;

import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

record MenuTileAddress(int menuId, ResourceKey<Level> dimension, BlockPos position) {

    void write(FriendlyByteBuf output) {
        output.writeVarInt(this.menuId);
        output.writeResourceKey(this.dimension);
        output.writeBlockPos(this.position);
    }

    static MenuTileAddress read(FriendlyByteBuf input) {
        int menuId = input.readVarInt();
        ResourceKey<Level> dimension = input.readResourceKey(Registries.DIMENSION);
        BlockPos position = input.readBlockPos();
        if (menuId < 0) {
            throw new DecoderException("Invalid Industrial Upgrade menu ID");
        }
        return new MenuTileAddress(menuId, dimension, position);
    }

    boolean matches(int menuId, ResourceKey<Level> dimension, BlockPos position) {
        return this.menuId == menuId && this.dimension.equals(dimension) && this.position.equals(position);
    }
}
