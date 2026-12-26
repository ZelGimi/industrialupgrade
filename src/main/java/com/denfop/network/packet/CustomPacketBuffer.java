package com.denfop.network.packet;

import com.google.common.collect.Lists;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamDecoder;
import net.minecraft.network.codec.StreamEncoder;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.function.IntFunction;

public class CustomPacketBuffer extends RegistryFriendlyByteBuf {

    private static final Charset utf8 = StandardCharsets.UTF_8;

    public CustomPacketBuffer(final ByteBuf wrapped, RegistryAccess p_319803_) {
        super(wrapped, p_319803_);
    }

    public CustomPacketBuffer(final RegistryFriendlyByteBuf wrapped) {
        super(wrapped, wrapped.registryAccess());
    }



    public CustomPacketBuffer(final int size, RegistryAccess p_319803_) {
        super(Unpooled.buffer().capacity(size), p_319803_);
    }

    public CustomPacketBuffer(byte[] data, RegistryAccess p_319803_) {
        this(p_319803_);
        this.writeBytes(data);
    }

    public CustomPacketBuffer(RegistryAccess p_319803_) {
        super(Unpooled.buffer(), p_319803_);
    }


    public <T> void writeCollections(Collection<T> p_236829_, StreamEncoder<? super RegistryFriendlyByteBuf, T> p_319902_) {
        this.writeVarInt(p_236829_.size());

        for (T t : p_236829_) {
            p_319902_.encode(this, t);
        }

    }
    public <T> List<T> readLists(StreamDecoder<? super RegistryFriendlyByteBuf, T> p_320744_) {
        return this.readCollections(Lists::newArrayListWithCapacity, p_320744_);
    }
    public <T, C extends Collection<T>> C readCollections(IntFunction<C> p_236839_, StreamDecoder<? super RegistryFriendlyByteBuf, T> p_320606_) {
        int count = this.readElementCount(Integer.MAX_VALUE);
        C result = p_236839_.apply(count);
        for (int i = 0; i < count; i++) {
            result.add(p_320606_.decode(this));
        }
        return result;
    }


    public int readElementCount(int limit) {
        int count = this.readVarInt();
        if (count < 0 || count > limit || count > this.readableBytes()) {
            throw new DecoderException("Invalid Industrial Upgrade collection size " + count);
        }
        return count;
    }
    public CustomPacketBuffer writeString(String s) {
        byte[] bytes = s.getBytes(utf8);
        this.writeVarInt(bytes.length);
        this.writeBytes(bytes);
        return this;
    }


    public String readString() {
        int len = this.readVarInt();
        if (len < 0 || len > this.readableBytes()) {
            throw new DecoderException("Invalid Industrial Upgrade string length " + len);
        }
        byte[] bytes = new byte[len];
        this.readBytes(bytes);
        return new String(bytes, utf8);
    }

    public void flip() {
        this.readerIndex(0);
    }

    public ByteBuf toByteBuf() {
        if (!isReadable()) {
            return Unpooled.EMPTY_BUFFER;
        }

        return this.slice(readerIndex(), readableBytes());
    }

}
