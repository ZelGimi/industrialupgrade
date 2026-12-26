package com.denfop.render.gascombiner;

import com.denfop.blockentity.mechanism.BlockEntityGasCombiner;
import com.denfop.blockentity.mechanism.GasCombinerVisualState;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;
import org.jspecify.annotations.Nullable;

import com.denfop.client.fluid.FluidAppearance;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public final class GasCombinerRenderer
        implements BlockEntityRenderer<BlockEntityGasCombiner, GasCombinerRenderer.State> {
    private static final List<String> PARTS = List.of("needle1", "needle2", "needle3", "needle4");
    private static final StandaloneModelKey<Map<String, List<BlockStateModelPart>>> MODEL_KEY =
            new StandaloneModelKey<>(() -> "industrialupgrade:gas_combiner");
    private static volatile Map<String, List<BlockStateModelPart>> models = Map.of();
    private static final int[] NO_TINTS = new int[0];
    private static final Identifier WHITE =
            Identifier.fromNamespaceAndPath(
                    "industrialupgrade", "textures/models/gas_combiner_tint.png");

    public static final class State extends BlockEntityRenderState {
        final float[] gauges = new float[4];
        float yaw, inlet, outlet, clock, mix;
        int inputA, inputB, product;
    }

    private static final float[][] PIVOTS = {
        {6.853F, 12.063F, 3.763F},
        {4.465F, 15.5F, 12.736F},
        {8.013F, 15.483F, 13.884F},
        {7.455F, 15.474F, 11.383F}
    };
    private static final String[] GAUGES = {"needle4", "needle1", "needle2", "needle3"};
    private final Map<Integer, Integer> colors = new HashMap<>();
    private final ModelPart glass =
            part(CubeListBuilder.create().texOffs(0, 0).addBox(-.39F, -.39F, -.5F, .78F, .78F, 1F));
    private final ModelPart core =
            part(CubeListBuilder.create().texOffs(0, 0).addBox(-.23F, -.23F, -.5F, .46F, .46F, 1F));
    private final ModelPart handwheel =
            part(
                    CubeListBuilder.create()
                            .texOffs(0, 0)
                            .addBox(-.23F, -.15F, -.23F, .46F, .3F, .46F)
                            .addBox(-.92F, -.10F, -.14F, 1.84F, .20F, .28F)
                            .addBox(-.14F, -.10F, -.92F, .28F, .20F, 1.84F)
                            .addBox(-.92F, -.10F, -.92F, 1.84F, .20F, .20F)
                            .addBox(-.92F, -.10F, .72F, 1.84F, .20F, .20F)
                            .addBox(-.92F, -.10F, -.72F, .20F, .20F, 1.44F)
                            .addBox(.72F, -.10F, -.72F, .20F, .20F, 1.44F));

    public GasCombinerRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelPart part(CubeListBuilder cubes) {
        return new MeshDefinition()
                .getRoot()
                .addOrReplaceChild("part", cubes, PartPose.ZERO)
                .bake(16, 16);
    }

    private static Identifier modelId(String part) {
        return Identifier.fromNamespaceAndPath(
                "industrialupgrade", "block/animation/gas_combiner/" + part);
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        event.register(
                MODEL_KEY,
                new UnbakedStandaloneModel<>() {
                    @Override
                    public void resolveDependencies(Resolver resolver) {
                        for (String part : PARTS) resolver.markDependency(modelId(part));
                    }

                    @Override
                    public Map<String, List<BlockStateModelPart>> bake(
                            ModelBaker baker, ModelDebugName debugName) {
                        Map<String, List<BlockStateModelPart>> baked = new HashMap<>();
                        for (String part : PARTS) {
                            var model = baker.getModel(modelId(part));
                            var textures = model.getTopTextureSlots();
                            var quads =
                                    model.bakeTopGeometry(
                                            textures,
                                            baker,
                                            Variant.SimpleModelState.DEFAULT.asModelState());
                            baked.put(
                                    part,
                                    List.of(
                                            new SimpleModelWrapper(
                                                    quads,
                                                    model.getTopAmbientOcclusion(),
                                                    model.resolveParticleMaterial(
                                                            textures, baker))));
                        }
                        return Map.copyOf(baked);
                    }
                });
    }

    public static void installModels(ModelEvent.ModifyBakingResult event) {
        models = event.getBakingResult().standaloneModels().get(MODEL_KEY);
    }

    @SuppressWarnings("unchecked")
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                (BlockEntityType<? extends BlockEntityGasCombiner>)
                        BlockBaseMachine3Entity.gas_combiner.getBlockType(),
                GasCombinerRenderer::new);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityGasCombiner tile,
            State state,
            float partial,
            Vec3 camera,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partial, camera, breakProgress);
        var visual = tile.gasVisual;
        state.yaw =
                switch (tile.getFacing()) {
                    case EAST -> -90F;
                    case SOUTH -> 180F;
                    case WEST -> 90F;
                    default -> 0F;
                };
        for (int i = 0; i < state.gauges.length; i++) state.gauges[i] = visual.gauge(i, partial);
        state.inlet = visual.inlet(partial);
        state.outlet = visual.outlet(partial);
        state.clock = visual.motion(partial);
        state.mix = visual.mix();
        state.inputA = color(visual.inputA());
        state.inputB = color(visual.inputB());
        state.product = color(visual.product());
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        int overlay = 0;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(state.yaw));
        pose.translate(-.5, 0, -.5);
        for (int i = 0; i < 4; i++) {
            var parts = models.get(GAUGES[i]);
            if (parts == null) continue;
            float[] p = PIVOTS[i];
            pose.pushPose();
            pose.translate(p[0] / 16F, p[1] / 16F, p[2] / 16F);
            pose.mulPose(Axis.YP.rotationDegrees(-110F + 220F * state.gauges[i]));
            pose.translate(-p[0] / 16F, -p[1] / 16F, -p[2] / 16F);
            collector.submitBlockModel(
                    pose, RenderTypes.cutoutMovingBlock(), parts, NO_TINTS, light, overlay, 0);
            pose.popPose();
        }
        float inlet = state.inlet, outlet = state.outlet, clock = state.clock;
        wheel(pose, collector, light, overlay, 9.15F, 13.3F, 6F, inlet);
        wheel(pose, collector, light, overlay, 11.5F, 16.7F, 12.5F, outlet);
        int a = state.inputA, b = state.inputB, out = state.product;
        int mixed = blend(a, b, .5F);
        float mix = state.mix;

        sight(
                pose, collector, light, overlay, 9.07738F, 12.81515F, 6.6271F, 7.7771F, inlet,
                clock, a, b, mix);
        sight(
                pose,
                collector,
                light,
                overlay,
                11.5F,
                16.1F,
                10.3F,
                11.7F,
                outlet,
                clock + .35F,
                blend(mixed, out, mix),
                out,
                1F);
        pose.popPose();
    }

    private int color(int id) {
        if (id <= 0) return 0xB5C0C6;
        return colors.computeIfAbsent(
                id,
                k -> {
                    Fluid fluid = BuiltInRegistries.FLUID.byId(k - 1);
                    if (fluid == null) return 0xB5C0C6;
                    return FluidAppearance.of(fluid).tint() & 0xFFFFFF;
                });
    }

    private static int blend(int a, int b, float t) {
        return (Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t) << 16)
                | (Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t) << 8)
                | Math.round((a & 255) * (1 - t) + (b & 255) * t);
    }

    private void wheel(
            PoseStack pose,
            SubmitNodeCollector collector,
            int light,
            int overlay,
            float x,
            float y,
            float z,
            float open) {
        pose.pushPose();
        pose.translate(x / 16F, y / 16F, z / 16F);
        pose.mulPose(Axis.YP.rotationDegrees(160F * open));
        tint(
                handwheel,
                pose,
                collector,
                RenderTypes.entityCutout(WHITE),
                light,
                overlay,
                0x6B7379,
                1F);
        pose.popPose();
    }

    private void sight(
            PoseStack pose,
            SubmitNodeCollector collector,
            int light,
            int overlay,
            float x,
            float y,
            float start,
            float end,
            float open,
            float clock,
            int a,
            int b,
            float mix) {
        var type = RenderTypes.entityTranslucent(WHITE);
        float length = end - start;
        if (open > .015F) {

            for (int i = 0; i < 4; i++) {
                float u = clock + i * .25F;
                u -= (float) Math.floor(u);
                float fade = Math.min(1F, Math.min(u, 1F - u) * 8F);
                float half = Math.min(.13F, Math.min(u, 1F - u));
                if (half < .005F) continue;
                int tint = blend((i & 1) == 0 ? a : b, blend(a, b, .5F), mix * .85F);
                pose.pushPose();
                pose.translate(x / 16F, y / 16F, (start + u * length) / 16F);
                pose.scale(1F, 1F, 2F * half * length);
                tint(core, pose, collector, type, light, overlay, tint, .85F * open * fade);
                pose.popPose();
            }
        }
        pose.pushPose();
        pose.translate(x / 16F, y / 16F, (start + end) / 32F);
        pose.scale(1F, 1F, length);
        tint(glass, pose, collector, type, light, overlay, 0xB9D9E3, .21F);
        pose.popPose();
    }

    private static void tint(
            ModelPart part,
            PoseStack pose,
            SubmitNodeCollector collector,
            net.minecraft.client.renderer.rendertype.RenderType type,
            int light,
            int overlay,
            int color,
            float alpha) {
        collector.submitModelPart(
                part,
                pose,
                type,
                light,
                overlay,
                null,
                (Math.round(alpha * 255F) << 24) | (color & 0xFFFFFF),
                null);
    }
}
