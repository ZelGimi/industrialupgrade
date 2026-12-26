package com.denfop.network.packet;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

record MenuTileCommand(MenuTileAddress address, double action) {

    void write(FriendlyByteBuf output) {
        this.address.write(output);
        output.writeDouble(this.action);
    }

    static MenuTileCommand read(FriendlyByteBuf input) {
        MenuTileAddress address = MenuTileAddress.read(input);
        double action = input.readDouble();
        if (!Double.isFinite(action) || input.isReadable()) {
            throw new DecoderException("Invalid Industrial Upgrade machine command");
        }
        return new MenuTileCommand(address, action);
    }
}
