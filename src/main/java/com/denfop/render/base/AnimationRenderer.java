package com.denfop.render.base;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;

import java.util.List;

public abstract class AnimationRenderer {

    public static float yaw(Direction facing) {
        return switch (facing) {
            case EAST -> -90;
            case SOUTH -> 180;
            case WEST -> 90;
            default -> 0;
        };
    }

    protected static void vertex(
            VertexConsumer out, PoseStack.Pose pose, double x, double y, double z, int color, int alpha) {
        out.addVertex(pose.pose(), (float) x, (float) y, (float) z)
                .setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha);
    }

    protected static double smooth(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }

    protected static final class PartModel implements UnbakedStandaloneModel<List<BlockStateModelPart>> {
        private final Identifier model;
        private final StandaloneModelKey<List<BlockStateModelPart>> key;
        private volatile List<BlockStateModelPart> parts = List.of();

        public PartModel(Identifier model) {
            this.model = model;
            this.key = new StandaloneModelKey<>(model::toString);
        }

        public void register(ModelEvent.RegisterStandalone event) {
            event.register(key, this);
        }

        public void install(ModelEvent.ModifyBakingResult event) {
            var baked = event.getBakingResult().standaloneModels().get(key);
            parts = baked == null ? List.of() : baked;
        }

        public List<BlockStateModelPart> parts() {
            return parts;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(model);
        }

        @Override
        public List<BlockStateModelPart> bake(ModelBaker baker, ModelDebugName debugName) {
            var resolved = baker.getModel(model);
            var textures = resolved.getTopTextureSlots();
            return List.of(new SimpleModelWrapper(
                    resolved.bakeTopGeometry(textures, baker, Variant.SimpleModelState.DEFAULT.asModelState()),
                    resolved.getTopAmbientOcclusion(),
                    resolved.resolveParticleMaterial(textures, baker)));
        }
    }
}
