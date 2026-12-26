package com.denfop.render.animation;

import com.denfop.Constants;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.base.BlockEntityConverterSolidMatter;
import com.denfop.blockentity.base.BlockEntitySunnariumMaker;
import com.denfop.blocks.mechanism.BlockConverterMatterEntity;
import com.denfop.blocks.mechanism.BlockSunnariumPanelMakerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class EnergyMatterRenderer
        implements BlockEntityRenderer<BlockEntityBase, EnergyMatterRenderer.State> {

    private static final int[] NO_TINTS = new int[0];
    private static final int[] COLORS = {
        0xE2DED4, 0xFFD064, 0x62C5F1, 0xF17B4E, 0x8178D7, 0x9DC477, 0xCA9EFF, 0xB9E7E2
    };
    private static final CoreModel SOLAR = new CoreModel("solar");
    private static final CoreModel MATTER = new CoreModel("matter");
    private final ItemModelResolver itemModels;

    public EnergyMatterRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModels = context.itemModelResolver();
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        for (CoreModel core : List.of(SOLAR, MATTER)) event.register(core.key, core);
    }

    public static void installModels(ModelEvent.ModifyBakingResult event) {
        for (CoreModel core : List.of(SOLAR, MATTER)) {
            var baked = event.getBakingResult().standaloneModels().get(core.key);
            core.parts = baked == null ? List.of() : baked;
        }
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                BlockSunnariumPanelMakerEntity.gen_sunnarium.getBlockType(),
                EnergyMatterRenderer::new);
        event.registerBlockEntityRenderer(
                BlockConverterMatterEntity.converter_matter.getBlockType(),
                EnergyMatterRenderer::new);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityBase tile) {
        return new AABB(tile.getBlockPos()).inflate(.15);
    }

    @Override
    public void extractRenderState(
            BlockEntityBase tile,
            State state,
            float partial,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partial, cameraPosition, breakProgress);
        var level = tile.getLevel();
        state.item.clear();
        state.ready = level != null;
        if (!state.ready) return;
        state.solar = tile instanceof BlockEntitySunnariumMaker;
        var visual =
                state.solar
                        ? ((BlockEntitySunnariumMaker) tile).energyMatterVisual
                        : ((BlockEntityConverterSolidMatter) tile).energyMatterVisual;
        var clock = visual.timeline;
        double time = level.getGameTime() + EnergyMatterTimeline.clamp(partial);
        double distance = cameraPosition.distanceToSqr(Vec3.atCenterOf(tile.getBlockPos()));
        state.near = distance <= 24 * 24;
        state.medium = distance <= 48 * 48;
        state.facing = tile.getFacing();
        state.angle = clock.angle(time);
        state.progress = EnergyMatterTimeline.clamp(clock.progress(time));
        state.intensity = clock.intensity(time);
        state.flash = clock.flashStrength(time);
        boolean complete = clock.flash(time);
        state.phase = EnergyMatterTimeline.phase(state.progress, complete);
        state.glow = Math.max(state.intensity * (.35 + .65 * state.progress), state.flash);
        state.reconstruct =
                !state.solar && (state.progress > 0 || state.intensity > .01 || complete);
        state.itemMix = complete ? 1 : EnergyMatterTimeline.range(state.progress, .85, 1);
        state.mask = complete ? visual.completedMask : visual.mask;
        if (state.medium && state.reconstruct && state.phase >= 4 && state.itemMix > .10) {
            var result = complete ? visual.completedResult : visual.result;
            itemModels.updateForTopItem(
                    state.item, result, ItemDisplayContext.FIXED, level, null, 0);
        }
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.ready) return;
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            switch (state.facing) {
                case EAST -> pose.mulPose(Axis.YP.rotationDegrees(-90));
                case SOUTH -> pose.mulPose(Axis.YP.rotationDegrees(180));
                case WEST -> pose.mulPose(Axis.YP.rotationDegrees(90));
                case UP -> pose.mulPose(Axis.XP.rotationDegrees(90));
                case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(-90));
                default -> {}
            }
            pose.translate(-.5, -.5, -.5);
            submitCore(state, pose, collector);
            if (state.medium && state.glow >= .015) {
                var effects =
                        new Effects(
                                state.solar,
                                state.near,
                                state.angle,
                                state.glow,
                                state.flash,
                                state.phase,
                                state.mask);
                collector.submitCustomGeometry(pose, RenderTypes.lightning(), effects::render);
            }
        } finally {
            pose.popPose();
        }
    }

    private static void submitCore(State state, PoseStack pose, SubmitNodeCollector collector) {
        pose.pushPose();
        try {
            double angle = state.medium ? state.angle : 0;
            int light = glowLight(state.lightCoords, state.medium ? state.glow : 0);
            if (!state.item.isEmpty()) {
                pose.translate(.5, .53125, .5);
                pose.mulPose(Axis.YP.rotationDegrees((float) (angle * .7)));
                float scale = (float) (.20 + .25 * state.itemMix);
                pose.scale(scale, scale, scale);
                state.item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            } else {
                double form = EnergyMatterTimeline.range(state.progress, .40, .85);
                float scale =
                        (float)
                                (!state.medium
                                        ? 1
                                        : state.solar
                                                ? 1
                                                        + .045
                                                                * state.intensity
                                                                * Math.sin(angle * Math.PI / 90)
                                                : state.reconstruct ? .24 + .72 * form : 1);
                double centerY = state.solar ? .5 : .53125;
                pose.translate(.5, centerY, .5);
                pose.mulPose(Axis.YP.rotationDegrees((float) angle));
                pose.scale(scale, scale, scale);
                pose.translate(-.5, -centerY, -.5);
                var parts = (state.solar ? SOLAR : MATTER).parts;
                if (!parts.isEmpty()) {
                    collector.submitBlockModel(
                            pose,
                            RenderTypes.cutoutMovingBlock(),
                            parts,
                            NO_TINTS,
                            light,
                            OverlayTexture.NO_OVERLAY,
                            0);
                }
            }
        } finally {
            pose.popPose();
        }
    }

    private static int glowLight(int light, double glow) {
        int block =
                Math.max(
                        LightCoordsUtil.block(light),
                        (int) Math.round(15 * EnergyMatterTimeline.clamp(glow)));
        return LightCoordsUtil.withBlock(light, block);
    }

    private record Effects(
            boolean solar,
            boolean near,
            double angle,
            double glow,
            double flash,
            int phase,
            int mask) {
        void render(PoseStack.Pose pose, VertexConsumer out) {
            double radians = Math.toRadians(angle);
            int detail = near ? 8 : 4;
            for (int i = 0; i < (near ? 3 : 1); i++) {
                double offset = i * Math.PI * 2 / 3;
                arc(
                        out,
                        pose,
                        radians + offset,
                        false,
                        .43,
                        .55,
                        detail,
                        solar ? 0xFFD365 : 0xB0A0DE,
                        glow);
                arc(
                        out,
                        pose,
                        -radians + offset,
                        true,
                        .43,
                        .55,
                        detail,
                        solar ? 0xFFF0AD : 0xA9C5F4,
                        glow);
            }
            if (!solar && phase >= 2) {
                double flow = glow * (phase == 4 ? .45 : 1);
                for (int i = 0; i < COLORS.length; i++) {
                    if ((mask & (1 << i)) != 0) {
                        stream(
                                out,
                                pose,
                                i * Math.PI / 4,
                                (angle / 360 + i * .137) % 1,
                                COLORS[i],
                                flow,
                                near ? 6 : 3);
                    }
                }
            }
            if (flash > 0 && near) {
                arc(
                        out,
                        pose,
                        radians,
                        false,
                        .12 + .25 * (1 - flash),
                        Math.PI * 2,
                        16,
                        solar ? 0xFFF4B6 : 0xE5D8FF,
                        flash);
            }
        }
    }

    private static final class CoreModel
            implements UnbakedStandaloneModel<List<BlockStateModelPart>> {
        private final Identifier model;
        private final StandaloneModelKey<List<BlockStateModelPart>> key;
        private volatile List<BlockStateModelPart> parts = List.of();

        private CoreModel(String name) {
            this.model =
                    Identifier.fromNamespaceAndPath(
                            Constants.MOD_ID, "block/animation/energy_matter/" + name + "/core");
            this.key = new StandaloneModelKey<>(model::toString);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(model);
        }

        @Override
        public List<BlockStateModelPart> bake(ModelBaker baker, ModelDebugName debugName) {
            var resolved = baker.getModel(model);
            var textures = resolved.getTopTextureSlots();
            var quads =
                    resolved.bakeTopGeometry(
                            textures, baker, Variant.SimpleModelState.DEFAULT.asModelState());
            return List.of(
                    new SimpleModelWrapper(
                            quads,
                            resolved.getTopAmbientOcclusion(),
                            resolved.resolveParticleMaterial(textures, baker)));
        }
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private Direction facing;
        private boolean ready, solar, near, medium, reconstruct;
        private double angle, progress, intensity, glow, flash, itemMix;
        private int phase, mask;
    }

    private static void arc(
            VertexConsumer out,
            PoseStack.Pose pose,
            double angle,
            boolean vertical,
            double radius,
            double length,
            int steps,
            int color,
            double power) {
        for (int i = 0; i < steps; i++) {
            double a = angle + length * i / steps, b = angle + length * (i + 1) / steps;
            double alpha = power * Math.sin(Math.PI * (i + .5) / steps);
            float w = .015f;
            if (vertical)
                quad(
                        out,
                        pose,
                        .5 + radius * Math.cos(a),
                        .5 + radius * Math.sin(a),
                        .5,
                        .5 + radius * Math.cos(b),
                        .5 + radius * Math.sin(b),
                        .5,
                        w,
                        0,
                        color,
                        alpha);
            else
                quad(
                        out,
                        pose,
                        .5 + radius * Math.cos(a),
                        .5,
                        .5 + radius * Math.sin(a),
                        .5 + radius * Math.cos(b),
                        .5,
                        .5 + radius * Math.sin(b),
                        w,
                        1,
                        color,
                        alpha);
        }
    }

    private static void stream(
            VertexConsumer out,
            PoseStack.Pose pose,
            double a,
            double phase,
            int color,
            double power,
            int steps) {
        for (int i = 0; i < steps; i++) {
            double u = Math.min(1, phase + i * .20 / steps),
                    v = Math.min(1, phase + (i + 1) * .20 / steps);
            if (v <= u) break;
            double r = .43 - .31 * u, s = .43 - .31 * v;
            quad(
                    out,
                    pose,
                    .5 + r * Math.cos(a + u * .6),
                    .53125 + .075 * Math.sin(u * Math.PI),
                    .5 + r * Math.sin(a + u * .6),
                    .5 + s * Math.cos(a + v * .6),
                    .53125 + .075 * Math.sin(v * Math.PI),
                    .5 + s * Math.sin(a + v * .6),
                    .012f,
                    1,
                    color,
                    power * Math.sin(Math.PI * (i + .5) / steps));
        }
    }

    private static void quad(
            VertexConsumer out,
            PoseStack.Pose pose,
            double x,
            double y,
            double z,
            double X,
            double Y,
            double Z,
            float w,
            int plane,
            int color,
            double power) {
        double length = plane == 0 ? Math.hypot(X - x, Y - y) : Math.hypot(X - x, Z - z);
        double dx = plane == 0 ? -w * (Y - y) / (length + 1e-8) : w * (Z - z) / (length + 1e-8);
        double dy = plane == 0 ? w * (X - x) / (length + 1e-8) : 0;
        double dz = plane == 0 ? 0 : -w * (X - x) / (length + 1e-8);
        int a = (int) (210 * EnergyMatterTimeline.clamp(power));
        if (a < 2) return;
        vertex(out, pose, x - dx, y - dy, z - dz, color, a);
        vertex(out, pose, x + dx, y + dy, z + dz, color, a);
        vertex(out, pose, X + dx, Y + dy, Z + dz, color, a);
        vertex(out, pose, X - dx, Y - dy, Z - dz, color, a);
        vertex(out, pose, X - dx, Y - dy, Z - dz, color, a);
        vertex(out, pose, X + dx, Y + dy, Z + dz, color, a);
        vertex(out, pose, x + dx, y + dy, z + dz, color, a);
        vertex(out, pose, x - dx, y - dy, z - dz, color, a);

        dx = 0;
        dy = plane == 0 ? 0 : w;
        dz = plane == 0 ? w : 0;
        vertex(out, pose, x - dx, y - dy, z - dz, color, a);
        vertex(out, pose, x + dx, y + dy, z + dz, color, a);
        vertex(out, pose, X + dx, Y + dy, Z + dz, color, a);
        vertex(out, pose, X - dx, Y - dy, Z - dz, color, a);
        vertex(out, pose, X - dx, Y - dy, Z - dz, color, a);
        vertex(out, pose, X + dx, Y + dy, Z + dz, color, a);
        vertex(out, pose, x + dx, y + dy, z + dz, color, a);
        vertex(out, pose, x - dx, y - dy, z - dz, color, a);
    }

    private static void vertex(
            VertexConsumer out, PoseStack.Pose pose, double x, double y, double z, int c, int a) {
        out.addVertex(pose.pose(), (float) x, (float) y, (float) z)
                .setColor((c >> 16) & 255, (c >> 8) & 255, c & 255, a);
    }
}
