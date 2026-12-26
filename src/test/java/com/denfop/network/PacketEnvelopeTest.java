package com.denfop.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PacketEnvelopeTest {

    @Test
    void roundTripsSignedIdAndKeepsSenderReaderIndex() {
        byte id = -120;
        ByteBuf body = Unpooled.wrappedBuffer(new byte[] {99, id, 0, 123});
        ByteBuf wire = Unpooled.buffer();
        try {
            body.readByte();
            PacketEnvelope.writeBody(wire, body, id, false);
            assertEquals(1, body.readerIndex());
            assertArrayEquals(new byte[] {0, 123}, PacketEnvelope.readBody(wire, id, false));
        } finally {
            body.release();
            wire.release();
        }
    }

    @Test
    void rejectsWrongIdentifiersDirectionAndTruncatedHeaders() {
        assertRejected(new byte[] {51, 1, 51}, (byte) 52);
        assertRejected(new byte[] {51, 1, 52}, (byte) 51);
        assertRejected(new byte[] {51, 0, 51}, (byte) 51);
        assertRejected(new byte[] {51, 2, 51}, (byte) 51);
        assertRejected(new byte[] {51, 1}, (byte) 51);
    }

    @Test
    void rejectsOutgoingBodyForOtherPacket() {
        ByteBuf body = Unpooled.wrappedBuffer(new byte[] {52});
        ByteBuf wire = Unpooled.buffer();
        try {
            assertThrows(
                    EncoderException.class,
                    () -> PacketEnvelope.writeBody(wire, body, (byte) 51, true));
            assertFalse(wire.isReadable());
        } finally {
            body.release();
            wire.release();
        }
    }

    private static void assertRejected(byte[] wire, byte id) {
        ByteBuf bytes = Unpooled.wrappedBuffer(wire);
        try {
            assertThrows(DecoderException.class, () -> PacketEnvelope.readBody(bytes, id, true));
        } finally {
            bytes.release();
        }
    }
}
