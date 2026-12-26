package com.denfop.network;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;


final class PacketEnvelope {

    private static final int HEADER_SIZE = 3;

    private PacketEnvelope() {}

    static byte[] readBody(ByteBuf input, byte expectedId, boolean serverbound) {
        if (input.readableBytes() < HEADER_SIZE
                || input.readByte() != expectedId
                || input.readUnsignedByte() != (serverbound ? 1 : 0)
                || input.readByte() != expectedId) {
            throw new DecoderException("Invalid Industrial Upgrade payload header for packet " + expectedId);
        }
        byte[] body = new byte[input.readableBytes()];
        input.readBytes(body);
        return body;
    }

    static void writeBody(ByteBuf output, ByteBuf legacyBody, byte id, boolean serverbound) {
        if (!legacyBody.isReadable() || legacyBody.getByte(legacyBody.readerIndex()) != id) {
            throw new EncoderException("Invalid Industrial Upgrade payload body for packet " + id);
        }
        output.writeByte(id);
        output.writeBoolean(serverbound);
        output.writeBytes(legacyBody, legacyBody.readerIndex(), legacyBody.readableBytes());
    }
}
