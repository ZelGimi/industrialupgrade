package com.denfop.render.oilquarry;

import com.denfop.Constants;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.base.BlockEntityQuarryVein;
import com.denfop.blockentity.mechanism.BlockEntityOilPump;
import com.denfop.blocks.mechanism.BlockPetrolQuarryEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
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
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

public final class MachineryRenderer
        implements BlockEntityRenderer<BlockEntityBase, MachineryRenderer.State> {
    private static final List<String> DRILL_PARTS =
            List.of("drive", "spindle", "middle", "tip", "rest");
    private static final List<String> PUMP_PARTS =
            List.of("beam", "rods", "crank", "cables", "polished", "fan", "rest");
    private static final int[] NO_TINTS = new int[0];
    private static final Map<String, PartModel> MODELS = new LinkedHashMap<>();
    private static final Map<BlockEntityBase, Entry> MOTION = new WeakHashMap<>();
    private static final MechanicalAnimationState.Quality QUALITY = readQuality();
    private static final int ANIMATED_DISTANCE =
            switch (QUALITY) {
                case LOW -> 24;
                case MEDIUM -> 40;
                case HIGH -> 64;
                case ULTRA -> 96;
            };
    private static long ticks;

    static {
        for (int tier = 1; tier <= 4; tier++) {
            for (String part : DRILL_PARTS) add("drill_" + tier + "/" + part);
        }
        for (String part : PUMP_PARTS) add("pump/" + part);
    }

    public MachineryRenderer(BlockEntityRendererProvider.Context context) {}

    private static void add(String path) {
        MODELS.put(path, new PartModel(path));
    }

    private static MechanicalAnimationState.Quality readQuality() {
        String setting = System.getProperty("industrialupgrade.mechanicalAnimation", "HIGH");
        try {
            return MechanicalAnimationState.Quality.valueOf(setting.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return MechanicalAnimationState.Quality.HIGH;
        }
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        for (PartModel model : MODELS.values()) event.register(model.key, model);
    }

    public static void installModels(ModelEvent.ModifyBakingResult event) {
        for (PartModel model : MODELS.values()) {
            var parts = event.getBakingResult().standaloneModels().get(model.key);
            model.parts = parts == null ? List.of() : parts;
        }
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                BlockPetrolQuarryEntity.petrol_quarry.getBlockType(), MachineryRenderer::new);
    }

    public static void tickClient() {
        var client = Minecraft.getInstance();
        if (client.level == null) {
            MOTION.clear();
            return;
        }
        if (client.isPaused()) return;
        ticks++;
        var entries = MOTION.entrySet().iterator();
        while (entries.hasNext()) {
            var item = entries.next();
            var tile = item.getKey();
            var entry = item.getValue();
            if (tile == null
                    || tile.isRemoved()
                    || tile.getLevel() != client.level
                    || ticks - entry.seen > 200) {
                entries.remove();
                continue;
            }
            advance(tile, entry.motion);
            if (ticks - entry.seen < 5
                    && QUALITY.ordinal() >= MechanicalAnimationState.Quality.HIGH.ordinal()
                    && ticks % (QUALITY == MechanicalAnimationState.Quality.ULTRA ? 2 : 4) == 0
                    && tile instanceof BlockEntityQuarryVein drill
                    && drill.isSurveyWorking()
                    && tile.getFacing().getAxis().isHorizontal()
                    && entry.motion.extension(1) > .5
                    && client.player != null
                    && distanceSquared(tile, client.player.position()) < 256) {
                var pos = tile.getBlockPos();
                var ground = client.level.getBlockState(pos.below());
                if (!ground.isAir()) {
                    double angle = ticks * 2.399963 + pos.asLong() % 19;
                    double x = Math.cos(angle);
                    double z = Math.sin(angle);
                    client.level.addParticle(
                            new BlockParticleOption(ParticleTypes.BLOCK, ground),
                            pos.getX() + .5 + x * .07,
                            pos.getY() + .07,
                            pos.getZ() + .5 + z * .07,
                            x * .08,
                            .08,
                            z * .08);
                }
            }
        }
    }

    private static void advance(BlockEntityBase tile, MechanicalAnimationState state) {
        if (tile instanceof BlockEntityQuarryVein drill) {
            state.tick(
                    drill.isSurveyWorking(),
                    drill.isAreaScanCompleted() || drill.progress >= 1200,
                    true,
                    drill.levelMech,
                    drill.progress / 1200.0);
        } else if (tile instanceof BlockEntityOilPump pump) {
            state.tick(pump.getActive(), false, false, pump.levelMech, 0);
        }
    }

    static double distanceSquared(BlockEntityBase tile, Vec3 camera) {
        return camera.distanceToSqr(Vec3.atCenterOf(tile.getBlockPos()));
    }

    static int viewDistance() {
        int chunks = Minecraft.getInstance().options.renderDistance().get();
        return Math.max(128, (int) Math.ceil((chunks + 2) * 16 * Math.sqrt(2)) + 64);
    }

    static AABB bounds(BlockEntityBase tile) {
        return new AABB(tile.getBlockPos()).inflate(2);
    }

    @Override
    public int getViewDistance() {
        return viewDistance();
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityBase tile) {
        return bounds(tile);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityBase tile,
            State state,
            float partial,
            Vec3 camera,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partial, camera, breakProgress);
        extractMachine(tile, state, partial, camera);
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        submitMachine(state, pose, collector);
    }

    static void extractMachine(BlockEntityBase tile, State state, float partial, Vec3 camera) {
        state.parts.clear();
        if (tile.getLevel() == null || tile.getLevel() != Minecraft.getInstance().level) return;
        double distance = distanceSquared(tile, camera);
        var pose = new PoseStack();
        var facing = tile.getFacing();
        float yaw =
                switch (facing) {
                    case EAST -> -90;
                    case SOUTH -> 180;
                    case WEST -> 90;
                    default -> 0;
                };
        pose.translate(.5, .5, .5);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (facing == Direction.UP) pose.mulPose(Axis.XP.rotationDegrees(90));
        if (facing == Direction.DOWN) pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.translate(-.5, -.5, -.5);

        String prefix =
                tile instanceof BlockEntityQuarryVein drill
                        ? "drill_" + Math.clamp(drill.levelMech, 1, 4) + "/"
                        : "pump/";
        if (distance > ANIMATED_DISTANCE * ANIMATED_DISTANCE) {
            capture(state, pose, prefix + "rest");
            return;
        }
        var entry =
                MOTION.computeIfAbsent(
                        tile,
                        machine -> {
                            var result =
                                    new Entry(
                                            new MechanicalAnimationState(
                                                    machine.getBlockPos().asLong()));
                            advance(machine, result.motion);
                            return result;
                        });
        entry.seen = ticks;
        if (tile instanceof BlockEntityQuarryVein) {
            extractDrill(state, prefix, entry.motion, partial, pose, distance);
        } else {
            extractPump(state, entry.motion, partial, pose, distance);
        }
    }

    private static void extractDrill(
            State state,
            String prefix,
            MechanicalAnimationState motion,
            float partial,
            PoseStack pose,
            double distance) {
        double angle = motion.angle(partial);
        double lift = 1 - motion.extension(partial);
        pose.pushPose();
        if (QUALITY.ordinal() >= MechanicalAnimationState.Quality.HIGH.ordinal()
                && distance < 256
                && motion.velocity() > 0) {
            double vibration = Math.toRadians(angle * 3);
            pose.translate(Math.sin(vibration) * .002, 0, Math.cos(vibration) * .002);
        }
        capture(state, pose, prefix + "drive");
        pose.popPose();

        pose.pushPose();
        pivot(pose, 8, 0, 8, Axis.YP, angle);
        capture(state, pose, prefix + "spindle");
        pose.pushPose();
        pose.translate(0, lift * .75 / 16, 0);
        capture(state, pose, prefix + "middle");
        pose.popPose();
        pose.translate(0, lift * 1.5 / 16, 0);
        capture(state, pose, prefix + "tip");
        pose.popPose();
    }

    private static void extractPump(
            State state,
            MechanicalAnimationState motion,
            float partial,
            PoseStack pose,
            double distance) {
        double angle = motion.angle(partial);
        var mechanism = MechanicalAnimationState.PumpJackKinematics.solve(angle);

        pose.pushPose();
        pivot(pose, 8, 26, 8, Axis.XP, mechanism.beamAngle());
        capture(state, pose, "pump/beam");
        pose.popPose();

        pose.pushPose();
        pose.translate(0, mechanism.crankY() / 16, mechanism.crankZ() / 16);
        pose.mulPose(Axis.XP.rotationDegrees((float) mechanism.rodAngle()));
        pose.translate(0, -10.5 / 16, -19.025 / 16);
        capture(state, pose, "pump/rods");
        pose.popPose();

        pose.pushPose();
        pivot(pose, 8, 10.5, 19.025, Axis.XP, angle);
        capture(state, pose, "pump/crank");
        pose.popPose();

        pose.pushPose();
        pose.translate(0, 3.5 / 16, 0);
        pose.scale(1, (float) Math.max(.05, (mechanism.cableTopY() - 3.5) / 16), 1);
        pose.translate(0, -3.5 / 16, 0);
        capture(state, pose, "pump/cables");
        pose.popPose();

        pose.pushPose();
        pose.scale(1, (float) Math.max(.2, (5 + mechanism.cableTopY() - 19.5) / 5), 1);
        capture(state, pose, "pump/polished");
        pose.popPose();

        pose.pushPose();
        pivot(
                pose,
                8,
                8,
                21.3,
                Axis.ZP,
                QUALITY == MechanicalAnimationState.Quality.LOW || distance > 1024 ? 0 : angle * 8);
        capture(state, pose, "pump/fan");
        pose.popPose();
    }

    private static void pivot(
            PoseStack pose, double x, double y, double z, Axis axis, double angle) {
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(axis.rotationDegrees((float) angle));
        pose.translate(-x / 16, -y / 16, -z / 16);
    }

    private static void capture(State state, PoseStack pose, String name) {
        var parts = MODELS.get(name).parts;
        if (!parts.isEmpty())
            state.parts.add(new Placement(parts, new Matrix4f(pose.last().pose())));
    }

    static void submitMachine(State state, PoseStack pose, SubmitNodeCollector collector) {
        for (var placement : state.parts) {
            pose.pushPose();
            try {
                pose.mulPose(placement.transform);
                collector.submitBlockModel(
                        pose,
                        RenderTypes.cutoutMovingBlock(),
                        placement.parts,
                        NO_TINTS,
                        state.lightCoords,
                        OverlayTexture.NO_OVERLAY,
                        0);
            } finally {
                pose.popPose();
            }
        }
    }

    public static class State extends BlockEntityRenderState {
        private final List<Placement> parts = new ArrayList<>(6);
    }

    private record Placement(List<BlockStateModelPart> parts, Matrix4f transform) {}

    private static final class Entry {
        private final MechanicalAnimationState motion;
        private long seen;

        Entry(MechanicalAnimationState motion) {
            this.motion = motion;
        }
    }

    private static final class PartModel
            implements UnbakedStandaloneModel<List<BlockStateModelPart>> {
        private final Identifier model;
        private final StandaloneModelKey<List<BlockStateModelPart>> key;
        private volatile List<BlockStateModelPart> parts = List.of();

        PartModel(String name) {
            model =
                    Identifier.fromNamespaceAndPath(
                            Constants.MOD_ID, "block/animation/machinery/" + name);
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
}
