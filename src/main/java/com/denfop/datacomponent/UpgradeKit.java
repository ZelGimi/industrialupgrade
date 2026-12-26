package com.denfop.datacomponent;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public record UpgradeKit(StoredItemStack inputTemplate, StoredItemStack outputTemplate) {

    public static final Codec<UpgradeKit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            StoredItemStack.CODEC.fieldOf("input").forGetter(UpgradeKit::inputTemplate),
            StoredItemStack.CODEC.fieldOf("output").forGetter(UpgradeKit::outputTemplate)
    ).apply(instance, UpgradeKit::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpgradeKit> STREAM_CODEC = StreamCodec.composite(
            ContainerItem.CUSTOM_ITEMSTACK_STREAM_CODEC, UpgradeKit::input,
            ContainerItem.CUSTOM_ITEMSTACK_STREAM_CODEC, UpgradeKit::output,
            UpgradeKit::new
    );

    public UpgradeKit(ItemStack input, ItemStack output) {
        this(StoredItemStack.of(input), StoredItemStack.of(output));
    }

    public ItemStack input() {
        return inputTemplate.create();
    }

    public ItemStack output() {
        return outputTemplate.create();
    }
}
