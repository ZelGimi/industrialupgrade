package com.denfop.network;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(EphemeralTestServerProvider.class)
class NetworkItemStackCodecTest {

    private static RegistryAccess registries;

    @BeforeAll
    static void loadRegistries(MinecraftServer server) {
        registries = server.registryAccess();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 64, 127, 128, 65_536, Integer.MAX_VALUE})
    void roundTripsStorageCountsAndComponentsWithoutMutatingSource(int count) {
        ItemStack original = new ItemStack(Items.DIAMOND, count);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("Storage batch"));
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            NetworkItemStackCodec.STACK.encode(buffer, original);
            ItemStack decoded = NetworkItemStackCodec.STACK.decode(buffer);
            assertEquals(count, decoded.getCount());
            assertEquals(count, original.getCount());
            assertTrue(ItemStack.isSameItemSameComponents(original, decoded));
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    @Test
    void handlesEmptyStacksAndRejectsNegativeCount() {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            NetworkItemStackCodec.STACK.encode(buffer, ItemStack.EMPTY);
            assertTrue(NetworkItemStackCodec.STACK.decode(buffer).isEmpty());
            buffer.writeVarInt(-1);
            assertThrows(DecoderException.class, () -> NetworkItemStackCodec.STACK.decode(buffer));
        } finally {
            buffer.release();
        }
    }
}
