package com.denfop.client;

import com.denfop.Constants;
import com.denfop.items.IProperties;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public record IndustrialItemProperty(String name) implements RangeSelectItemModelProperty {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "item_property");
    public static final MapCodec<IndustrialItemProperty> CODEC =
            Codec.STRING.fieldOf("name").xmap(IndustrialItemProperty::new, IndustrialItemProperty::name);

    @Override
    public MapCodec<IndustrialItemProperty> type() {
        return CODEC;
    }

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        if (stack.getItem() instanceof IProperties properties) {
            LivingEntity entity = owner instanceof LivingEntity living ? living : null;
            return properties.getItemProperty(stack, level, entity, seed, name);
        }
        return Float.NEGATIVE_INFINITY;
    }
}
