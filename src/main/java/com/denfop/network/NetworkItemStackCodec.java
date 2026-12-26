package com.denfop.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;


public final class NetworkItemStackCodec {

    public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> STACK = new StreamCodec<>() {
        @Override
        public ItemStack decode(RegistryFriendlyByteBuf buffer) {
            int count = buffer.readVarInt();
            if (count == 0) return ItemStack.EMPTY;
            if (count < 0) throw new DecoderException("Negative Industrial Upgrade item quantity");

            ItemResource resource = ItemResource.STREAM_CODEC.decode(buffer);
            if (resource.isEmpty()) throw new DecoderException("Missing resource for nonempty Industrial Upgrade stack");
            return resource.toStack(count);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, ItemStack stack) {
            buffer.writeVarInt(stack.getCount());
            if (!stack.isEmpty()) {
                ItemResource.STREAM_CODEC.encode(buffer, ItemResource.of(stack));
            }
        }
    };

    private NetworkItemStackCodec() {}
}
