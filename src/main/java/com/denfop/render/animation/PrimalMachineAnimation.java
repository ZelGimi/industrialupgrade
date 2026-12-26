package com.denfop.render.animation;

import com.denfop.Constants;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.BlockEntityMacerator;
import com.denfop.blockentity.mechanism.BlockEntityPrimalWireInsulator;
import com.denfop.blocks.mechanism.BlockPrimalWireInsulatorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class PrimalMachineAnimation {
    public enum Machine {
        COMPRESSOR,
        MACERATOR,
        SQUEEZER,
        ROLLING,
        WIRE
    }

    private static final int[] NO_TINTS = new int[0];
    private static final List<String> METALS = List.of("copper", "gold", "iron", "tin");
    private static final Map<String, PartModel> MODELS = new LinkedHashMap<>();
    private static final Map<BlockEntityBase, Motion> MOTIONS = new WeakHashMap<>();

    static {
        for (String name :
                List.of(
                        "compressor/piston",
                        "macerator/piston",
                        "squeezer/handle",
                        "rolling/left",
                        "rolling/right",
                        "rolling/left_rod",
                        "rolling/right_rod")) {
            MODELS.put(name, new PartModel(name));
        }
        for (String metal : METALS) {
            MODELS.put("wire/" + metal, new PartModel("wire/" + metal));
            MODELS.put("wire/" + metal + "_coat", new PartModel("wire/" + metal + "_coat"));
        }
    }

    private PrimalMachineAnimation() {}

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        for (PartModel model : MODELS.values()) event.register(model.key, model);
    }

    public static void installModels(ModelEvent.ModifyBakingResult event) {
        for (PartModel model : MODELS.values()) {
            var baked = event.getBakingResult().standaloneModels().get(model.key);
            model.parts = baked == null ? List.of() : baked;
        }
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                BlockPrimalWireInsulatorEntity.primal_wire_insulator.getBlockType(),
                WireRenderer::new);
    }

    public static AABB bounds(BlockEntityBase tile) {
        return new AABB(tile.getBlockPos()).inflate(1, 2, 1);
    }

    public static float yaw(Direction facing) {
        return switch (facing) {
            case EAST -> -90;
            case SOUTH -> 180;
            case WEST -> 90;
            default -> 0;
        };
    }

    public static class State extends BlockEntityRenderState {
        private final List<PartPlacement> parts = new ArrayList<>(4);

        public void extractParts(
                BlockEntityBase tile, Machine machine, float partial, double phase) {
            parts.clear();
            if (tile.getLevel() == null) return;

            long tick = tile.getLevel().getGameTime();
            double time = tick + ManualWorkCycle.clamp(partial);
            var pose = new PoseStack();
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(yaw(tile.getFacing())));
            pose.translate(-.5, -.5, -.5);
            double pressure = ManualWorkCycle.pressure(phase);
            switch (machine) {
                case COMPRESSOR -> translate(pose, "compressor/piston", 0, -2.1 * pressure / 16);
                case MACERATOR ->
                        translate(
                                pose,
                                "macerator/piston",
                                0,
                                -2 * motion(tile, tick).movement.sample(time) / 16);
                case SQUEEZER -> {
                    pose.translate(16.25 / 16, 8.0 / 16, -1.0 / 16);
                    pose.mulPose(Axis.ZP.rotationDegrees((float) -ManualWorkCycle.degrees(phase)));
                    pose.translate(-16.25 / 16, -8.0 / 16, 1.0 / 16);
                    capture(pose, "squeezer/handle");
                }
                case ROLLING -> {
                    translate(pose, "rolling/left", pressure / 16, 0);
                    translate(pose, "rolling/right", -pressure / 16, 0);
                    stretchRod(pose, "rolling/left_rod", -5.8 / 16, pressure);
                    stretchRod(pose, "rolling/right_rod", 21.8 / 16, pressure);
                }
                case WIRE -> {
                    var motion = motion(tile, tick);
                    if (motion.metal.isEmpty()) break;
                    double feed = motion.feed.sample(time);
                    if (feed > .001) stretchWire(pose, "wire/" + motion.metal, 4.0 / 16, feed);
                    double coat =
                            Math.min(Math.max(0, (8 * feed - 1) / 6), motion.coating.sample(time));
                    if (coat > .001 && tile.active.endsWith("_final")) {
                        stretchWire(pose, "wire/" + motion.metal + "_coat", 5.0 / 16, coat);
                    }
                }
            }
        }

        private void translate(PoseStack pose, String name, double x, double y) {
            pose.pushPose();
            pose.translate(x, y, 0);
            capture(pose, name);
            pose.popPose();
        }

        private void stretchRod(PoseStack pose, String name, double anchor, double pressure) {
            pose.pushPose();
            pose.translate(anchor, 0, 0);
            pose.scale((float) (1 + pressure / 9.9), 1, 1);
            pose.translate(-anchor, 0, 0);
            capture(pose, name);
            pose.popPose();
        }

        private void stretchWire(PoseStack pose, String name, double anchor, double amount) {
            pose.pushPose();
            pose.translate(0, 0, anchor);
            pose.scale(1, 1, (float) amount);
            pose.translate(0, 0, -anchor);
            capture(pose, name);
            pose.popPose();
        }

        private void capture(PoseStack pose, String name) {
            var models = MODELS.get(name).parts;
            if (!models.isEmpty())
                parts.add(new PartPlacement(models, new Matrix4f(pose.last().pose())));
        }

        public void submitParts(PoseStack pose, SubmitNodeCollector collector) {
            for (var part : parts) {
                pose.pushPose();
                try {
                    pose.mulPose(part.transform);
                    collector.submitBlockModel(
                            pose,
                            RenderTypes.cutoutMovingBlock(),
                            part.models,
                            NO_TINTS,
                            lightCoords,
                            OverlayTexture.NO_OVERLAY,
                            0);
                } finally {
                    pose.popPose();
                }
            }
        }
    }

    private static Motion motion(BlockEntityBase tile, long tick) {
        Motion motion = MOTIONS.get(tile);
        if (motion == null || tick < motion.lastTick) {
            motion = new Motion();
            motion.feed.reset(1, tick);
            if (tile instanceof BlockEntityPrimalWireInsulator) motion.metal = metal(tile.active);
            MOTIONS.put(tile, motion);
        }
        motion.lastTick = tick;
        if (tile instanceof BlockEntityMacerator) {
            boolean hit =
                    tile.primalVisualTick() != Long.MIN_VALUE && tick - tile.primalVisualTick() < 4;
            motion.movement.aim(hit ? 1 : 0, tick, hit ? 2 : 4);
        } else if (tile instanceof BlockEntityPrimalWireInsulator wire) {
            String metal = metal(tile.active);
            if (!metal.equals(motion.metal)) {
                motion.feed.reset(metal.isEmpty() ? 0 : .05, tick);
                motion.feed.aim(metal.isEmpty() ? 0 : 1, tick, 5);
                motion.coating.reset(0, tick);
                motion.metal = metal;
            }
            boolean finished = !wire.outputSlot.isEmpty();
            double fraction = tile.primalVisualProgress() / 1000.0;
            double coverage =
                    finished ? 1 : tile.active.endsWith("_final") && fraction < 1 ? fraction : 0;
            motion.coating.aim(coverage, tick, 5);
        }
        return motion;
    }

    private static String metal(String active) {
        for (String metal : METALS) {
            if (active.equals(metal) || active.equals(metal + "_final")) return metal;
        }
        return "";
    }

    private static final class Motion {
        final SmoothMechanicalValue movement = new SmoothMechanicalValue();
        final SmoothMechanicalValue coating = new SmoothMechanicalValue();
        final SmoothMechanicalValue feed = new SmoothMechanicalValue();
        String metal = "";
        long lastTick = Long.MIN_VALUE;
    }

    private record PartPlacement(List<BlockStateModelPart> models, Matrix4f transform) {}

    private static final class PartModel
            implements UnbakedStandaloneModel<List<BlockStateModelPart>> {
        private final Identifier model;
        private final StandaloneModelKey<List<BlockStateModelPart>> key;
        private volatile List<BlockStateModelPart> parts = List.of();

        PartModel(String name) {
            model =
                    Identifier.fromNamespaceAndPath(
                            Constants.MOD_ID, "block/animation/primal/" + name);
            key = new StandaloneModelKey<>(model::toString);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(model);
        }

        @Override
        public List<BlockStateModelPart> bake(ModelBaker baker, ModelDebugName debugName) {
            var resolved = baker.getModel(model);
            var textures = resolved.getTopTextureSlots();
            return List.of(
                    new SimpleModelWrapper(
                            resolved.bakeTopGeometry(
                                    textures,
                                    baker,
                                    Variant.SimpleModelState.DEFAULT.asModelState()),
                            resolved.getTopAmbientOcclusion(),
                            resolved.resolveParticleMaterial(textures, baker)));
        }
    }

    private static final class WireRenderer implements BlockEntityRenderer<BlockEntityBase, State> {
        WireRenderer(BlockEntityRendererProvider.Context context) {}

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public AABB getRenderBoundingBox(BlockEntityBase tile) {
            return bounds(tile);
        }

        @Override
        public void extractRenderState(
                BlockEntityBase tile,
                State state,
                float partial,
                Vec3 camera,
                @Nullable CrumblingOverlay breakProgress) {
            BlockEntityRenderer.super.extractRenderState(
                    tile, state, partial, camera, breakProgress);
            state.extractParts(tile, Machine.WIRE, partial, 0);
        }

        @Override
        public void submit(
                State state,
                PoseStack pose,
                SubmitNodeCollector collector,
                CameraRenderState camera) {
            state.submitParts(pose, collector);
        }
    }
}
