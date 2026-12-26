package com.denfop.render.base;

import com.denfop.Constants;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.item.DynamicFluidContainerModel.Unbaked;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;


public final class DynamicFluidContainerModel {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "fluid_container");
    private static final Identifier NATIVE_BASE = Identifier.withDefaultNamespace("item/generated");

    private DynamicFluidContainerModel() {}

    public static WithDisplay read(Identifier base, JsonObject descriptor) {
        Unbaked container = Unbaked.MAP_CODEC.codec().parse(JsonOps.INSTANCE, descriptor).getOrThrow();
        return new WithDisplay(base, container);
    }

    public static CuboidModel readDisplayBase(JsonObject descriptor, JsonDeserializationContext context) {
        if (!"neoforge:item/default".equals(GsonHelper.getAsString(descriptor, "parent", ""))) {
            return context.deserialize(descriptor, CuboidModel.class);
        }
        JsonObject displayBase = descriptor.deepCopy();
        displayBase.addProperty("parent", NATIVE_BASE.toString());
        return context.deserialize(displayBase, CuboidModel.class);
    }

    public record WithDisplay(Identifier base, Unbaked container) implements ItemModel.Unbaked {
        public static final MapCodec<WithDisplay> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
                Identifier.CODEC.fieldOf("base").forGetter(WithDisplay::base),
                Unbaked.MAP_CODEC.codec().fieldOf("container").forGetter(WithDisplay::container)
        ).apply(builder, WithDisplay::new));

        @Override
        public MapCodec<WithDisplay> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolver.markDependency(base);
            container.resolveDependencies(resolver);
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            var baker = context.blockModelBaker();
            var vanilla = baker.getModel(NATIVE_BASE).getTopTransforms();
            var authored = baker.getModel(base).getTopTransforms();
            Map<ItemDisplayContext, ItemModel> byDisplay = new EnumMap<>(ItemDisplayContext.class);
            Map<Matrix4fc, ItemModel> byMatrix = new HashMap<>();
            for (var display : ItemDisplayContext.values()) {
                Matrix4fc matrix = displayCorrection(vanilla.getTransform(display), authored.getTransform(display),
                        display.leftHand()).mul(transformation);
                byDisplay.put(display, byMatrix.computeIfAbsent(matrix, key -> container.bake(context, key)));
            }
            return (output, stack, resolver, display, level, owner, seed) ->
                    byDisplay.get(display).update(output, stack, resolver, display, level, owner, seed);
        }
    }

    static Matrix4f displayCorrection(ItemTransform nativeTransform, ItemTransform authoredTransform, boolean leftHand) {
        if (nativeTransform.equals(authoredTransform)) {
            return new Matrix4f();
        }
        PoseStack.Pose standard = new PoseStack.Pose();
        nativeTransform.apply(leftHand, standard);
        if (standard.pose().determinant3x3() == 0) {
            return new Matrix4f();
        }
        PoseStack.Pose authored = new PoseStack.Pose();
        authoredTransform.apply(leftHand, authored);
        return standard.pose().invertAffine().mul(authored.pose());
    }
}
