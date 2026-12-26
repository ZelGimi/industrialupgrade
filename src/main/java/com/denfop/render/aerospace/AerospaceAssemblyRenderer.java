package com.denfop.render.aerospace;

import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.BlockEntityRocketAssembler;
import com.denfop.blockentity.mechanism.BlockEntitySatelliteAssembler;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;

import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AerospaceAssemblyRenderer
        implements BlockEntityRenderer<BlockEntityBase, AerospaceAssemblyRenderer.State> {

    private static final List<String> ASSEMBLERS = List.of("rocket", "satellite", "probe");
    private static final Map<String, AerospaceRig.Arm[]> ARMS = new HashMap<>();
    private static final Map<String, AerospaceRig.Product> PRODUCTS = new HashMap<>();
    private static final int[] NO_TINTS = new int[0];
    private static final StandaloneModelKey<Map<String, List<BlockStateModelPart>>> MODEL_KEY =
            new StandaloneModelKey<>(() -> Constants.MOD_ID + ":aerospace_assembly");
    private static volatile Map<String, List<BlockStateModelPart>> models = Map.of();
    private static final Set<Long> sparkTiles = new HashSet<>();
    private static long budgetTick = Long.MIN_VALUE;
    private static WeakReference<Object> budgetLevel = new WeakReference<>(null);

    static {
        for (String kind : ASSEMBLERS) {
            ARMS.put(kind, AerospaceRig.arms(kind));
            for (String tier : List.of("", "adv_", "imp_", "per_")) {
                PRODUCTS.put(tier + kind, AerospaceRig.product(tier + kind));
            }
        }
    }

    public AerospaceAssemblyRenderer(BlockEntityRendererProvider.Context context) {}

    private static Identifier modelId(String path) {
        return Identifier.fromNamespaceAndPath(
                Constants.MOD_ID, "block/animation/aerospace/" + path);
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        event.register(
                MODEL_KEY,
                new UnbakedStandaloneModel<>() {
                    @Override
                    public void resolveDependencies(Resolver resolver) {
                        for (String key : AerospaceRig.KEYS) resolver.markDependency(modelId(key));
                    }

                    @Override
                    public Map<String, List<BlockStateModelPart>> bake(
                            ModelBaker baker, ModelDebugName debugName) {
                        Map<String, List<BlockStateModelPart>> baked = new HashMap<>();
                        for (String key : AerospaceRig.KEYS) {
                            var model = baker.getModel(modelId(key));
                            var textures = model.getTopTextureSlots();
                            var quads =
                                    model.bakeTopGeometry(
                                            textures,
                                            baker,
                                            Variant.SimpleModelState.DEFAULT.asModelState());
                            baked.put(
                                    key,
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

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                BlockBaseMachine3Entity.rocket_assembler.getBlockType(),
                AerospaceAssemblyRenderer::new);
        event.registerBlockEntityRenderer(
                BlockBaseMachine3Entity.satellite_assembler.getBlockType(),
                AerospaceAssemblyRenderer::new);
        event.registerBlockEntityRenderer(
                BlockBaseMachine3Entity.probe_assembler.getBlockType(),
                AerospaceAssemblyRenderer::new);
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
        return new AABB(tile.getBlockPos()).inflate(1.25);
    }

    @Override
    public void extractRenderState(
            BlockEntityBase tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        var level = tile.getLevel();
        if (level == null) return;
        state.kind =
                tile instanceof BlockEntityRocketAssembler
                        ? "rocket"
                        : tile instanceof BlockEntitySatelliteAssembler ? "satellite" : "probe";
        state.yaw =
                switch (tile.getFacing()) {
                    case EAST -> -90;
                    case SOUTH -> 180;
                    case WEST -> 90;
                    default -> 0;
                };
        state.time = level.getGameTime() + AerospaceMotion.clamp(partialTicks);
        double distance = cameraPosition.distanceToSqr(Vec3.atCenterOf(tile.getBlockPos()));
        state.near = distance <= 24 * 24;
        state.medium = distance <= 48 * 48;

        var visual = AerospaceSync.visual(tile);
        if (visual == null) return;
        boolean completed = visual.timeline.flash(state.time);
        state.progress =
                completed ? 1 : AerospaceMotion.clamp(visual.timeline.progress(state.time));
        state.work = visual.timeline.intensity(state.time);
        String product = name(completed ? visual.completedResult : visual.result);
        state.product = product.endsWith(state.kind) ? PRODUCTS.get(product) : null;
        state.show =
                state.product != null && (state.progress > .01 || state.work > .01 || completed);
        state.sparks =
                state.near
                        && state.show
                        && state.work >= .05
                        && state.progress >= .1
                        && state.progress < .8
                        && allowance(level, tile.getBlockPos().asLong(), level.getGameTime());
    }

    private static String name(ItemStack s) {
        if (s.isEmpty()) return "";
        var i = s.getItem();
        if (i == IUItem.rocket.getItem()) return "rocket";
        if (i == IUItem.adv_rocket.getItem()) return "adv_rocket";
        if (i == IUItem.imp_rocket.getItem()) return "imp_rocket";
        if (i == IUItem.per_rocket.getItem()) return "per_rocket";
        if (i == IUItem.satellite.getItem()) return "satellite";
        if (i == IUItem.adv_satellite.getItem()) return "adv_satellite";
        if (i == IUItem.imp_satellite.getItem()) return "imp_satellite";
        if (i == IUItem.per_satellite.getItem()) return "per_satellite";
        if (i == IUItem.probe.getItem()) return "probe";
        if (i == IUItem.adv_probe.getItem()) return "adv_probe";
        if (i == IUItem.imp_probe.getItem()) return "imp_probe";
        if (i == IUItem.per_probe.getItem()) return "per_probe";
        return "";
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        double p = state.progress;
        double work = state.work;
        var product = state.product;
        boolean show = state.show;
        boolean near = state.near;
        boolean medium = state.medium;
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(state.yaw));
            pose.translate(-.5, -.5, -.5);
            var arms = ARMS.get(state.kind);
            int selected = AerospaceMotion.activeArm(p, arms.length);
            double scanYaw = AerospaceMotion.scanYaw(p);
            double[] tool = null, target = null;
            for (int i = 0; i < arms.length; i++) {
                AerospaceRig.Arm arm = arms[i];
                double strength =
                        medium && show && i == selected
                                ? AerospaceMotion.armPower(p, arms.length, i) * work
                                : 0;
                double a = arm.a() * strength, b = arm.b() * strength;
                double[] wrist =
                        AerospaceMotion.tip(
                                arm.wrist(), arm.shoulder(), arm.elbow(), arm.axis(), a, b);
                double[] hit =
                        show && strength > 0 && p >= product.parts()[0].start()
                                ? surface(product, p, wrist, scanYaw)
                                : null;
                double[] local =
                        hit == null
                                ? arm.tip()
                                : AerospaceMotion.inverseTip(
                                        hit, arm.shoulder(), arm.elbow(), arm.axis(), a, b);
                double blend = AerospaceMotion.ramp(strength, 0, .16);
                AerospaceMotion.Aim aim =
                        AerospaceMotion.aim(
                                arm.wrist(),
                                arm.restYaw(),
                                arm.restPitch(),
                                arm.length(),
                                local,
                                blend);
                pose.pushPose();
                try {
                    pivot(pose, arm.shoulder(), arm.axis(), a);
                    draw(arm.key() + "_base", state, pose, collector);
                    pivot(pose, arm.elbow(), arm.axis(), b);
                    draw(arm.key() + "_fore", state, pose, collector);

                    pivot(pose, arm.wrist(), 'y', aim.yaw());
                    pivot(pose, arm.wrist(), 'x', aim.pitch() - arm.restPitch());
                    pivot(pose, arm.wrist(), 'y', -arm.restYaw());
                    draw(arm.key() + "_head", state, pose, collector);
                } finally {
                    pose.popPose();
                }
                if (hit != null && strength >= .16) {
                    double[] muzzle =
                            AerospaceMotion.tip(
                                    aim.muzzle(), arm.shoulder(), arm.elbow(), arm.axis(), a, b);
                    if (AerospaceMotion.distance(wrist, hit) > arm.length() + .008) {
                        tool = muzzle;
                        target = hit;
                    }
                }
            }
            if (!show || !medium) return;
            pose.pushPose();
            try {
                pose.translate(.5, product.height(), .5);
                pivot(pose, new double[] {0, 0, 0}, 'y', scanYaw);
                float scale = (float) product.scale();
                pose.scale(scale, scale, scale);
                double[] center = product.center();
                pose.translate(-center[0], -center[1], -center[2]);
                for (AerospaceRig.Part part : product.parts()) {
                    if (p < part.start()) continue;
                    double install = AerospaceMotion.ramp(p, part.start(), part.start() + .07);
                    double hinge = 0;
                    if (part.key().contains("/panel"))
                        hinge =
                                part.angle()
                                        * (1
                                                - AerospaceMotion.ramp(p, .70, .84)
                                                + AerospaceMotion.ramp(p, .90, .99));
                    else if (part.key().contains("/dish"))
                        hinge =
                                part.angle()
                                        * AerospaceMotion.pulse(p, .80, .97)
                                        * Math.sin(p * 90);
                    pose.pushPose();
                    try {
                        pose.translate(0, .05 * (1 - install), 0);
                        pivot(pose, part.pivot(), part.axis(), hinge);
                        String lod = part.key() + "_lod";
                        draw(
                                !near && models.containsKey(lod) ? lod : part.key(),
                                state,
                                pose,
                                collector);
                    } finally {
                        pose.popPose();
                    }
                }
            } finally {
                pose.popPose();
            }
            if (work < .05 || p < .10 || p > .98) return;
            if (tool != null && target != null) {
                drawBeam(collector, pose, tool, target, state);
            }

        } finally {
            pose.popPose();
        }
    }

    private static double[] surface(
            AerospaceRig.Product product, double p, double[] tool, double scanYaw) {
        tool = AerospaceMotion.rotate(tool, new double[] {.5, product.height(), .5}, 'y', -scanYaw);
        AerospaceRig.Part part = product.parts()[0];
        for (AerospaceRig.Part candidate : product.parts())
            if (p >= candidate.start() && candidate.start() >= part.start()) part = candidate;
        double install = AerospaceMotion.ramp(p, part.start(), part.start() + .07),
                offset = .05 * (1 - install),
                angle = 0;
        if (part.key().contains("/panel"))
            angle =
                    part.angle()
                            * (1
                                    - AerospaceMotion.ramp(p, .70, .84)
                                    + AerospaceMotion.ramp(p, .90, .99));
        else if (part.key().contains("/dish"))
            angle = part.angle() * AerospaceMotion.pulse(p, .80, .97) * Math.sin(p * 90);
        double sc = product.scale();
        double[] origin = product.center();
        double[] local = {
            origin[0] + (tool[0] - .5) / sc,
            origin[1] + (tool[1] - product.height() - offset) / sc,
            origin[2] + (tool[2] - .5) / sc
        };
        local = AerospaceMotion.rotate(local, part.pivot(), part.axis(), -angle);
        double[] c = part.center(),
                h = part.half(),
                d = {local[0] - c[0], local[1] - c[1], local[2] - c[2]};
        d = AerospaceMotion.rotate(d, new double[] {0, 0, 0}, 'y', 24 * Math.sin(p * 8 * Math.PI));
        double t = 1;
        for (int i = 0; i < 3; i++)
            if (Math.abs(d[i]) > 1e-7) t = Math.min(t, Math.max(.001, h[i]) / Math.abs(d[i]));
        double[] hit =
                AerospaceMotion.rotate(
                        new double[] {c[0] + d[0] * t, c[1] + d[1] * t, c[2] + d[2] * t},
                        part.pivot(),
                        part.axis(),
                        angle);
        return AerospaceMotion.rotate(
                new double[] {
                    .5 + (hit[0] - origin[0]) * sc,
                    product.height() + offset + (hit[1] - origin[1]) * sc,
                    .5 + (hit[2] - origin[2]) * sc
                },
                new double[] {.5, product.height(), .5},
                'y',
                scanYaw);
    }

    private static boolean allowance(Object level, long pos, long tick) {
        if (budgetLevel.get() != level || budgetTick != tick) {
            budgetLevel = new WeakReference<>(level);
            budgetTick = tick;
            sparkTiles.clear();
        }
        if (sparkTiles.contains(pos)) return true;
        return sparkTiles.size() < 32 && sparkTiles.add(pos);
    }

    private static void drawBeam(
            SubmitNodeCollector collector,
            PoseStack pose,
            double[] tool,
            double[] target,
            State state) {
        double time = state.time;
        boolean sparks = state.sparks && state.progress < .80;
        collector.submitCustomGeometry(
                pose,
                RenderTypes.lightning(),
                (transform, out) -> {
                    beam(
                            out, transform, tool[0], tool[1], tool[2], target[0], target[1],
                            target[2], .008, 0xBDEFFF, 190);
                    if (sparks) {
                        for (int j = 0; j < 3; j++) {
                            double t = (time * .13 + j * .31) % 1;
                            double angle = j * 2.39996 + Math.floor(time / 4) * .9;
                            double radius = .035 + .11 * t;
                            beam(
                                    out,
                                    transform,
                                    target[0] + radius * Math.cos(angle),
                                    target[1] + .05 * t,
                                    target[2] + radius * Math.sin(angle),
                                    target[0] + (radius + .025) * Math.cos(angle),
                                    target[1] + .065 * t,
                                    target[2] + (radius + .025) * Math.sin(angle),
                                    .004,
                                    0xFFD7A1,
                                    (int) (180 * (1 - t)));
                        }
                    }
                });
    }

    private static void pivot(PoseStack pose, double[] p, char axis, double a) {
        if (Math.abs(a) < 1e-7) return;
        pose.translate(p[0], p[1], p[2]);
        switch (axis) {
            case 'x' -> pose.mulPose(Axis.XP.rotationDegrees((float) a));
            case 'y' -> pose.mulPose(Axis.YP.rotationDegrees((float) a));
            default -> pose.mulPose(Axis.ZP.rotationDegrees((float) a));
        }
        pose.translate(-p[0], -p[1], -p[2]);
    }

    private static void draw(
            String key, State state, PoseStack pose, SubmitNodeCollector collector) {
        var parts = models.get(key);
        if (parts != null) {
            collector.submitBlockModel(
                    pose,
                    RenderTypes.cutoutMovingBlock(),
                    parts,
                    NO_TINTS,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY,
                    0);
        }
    }

    private static void beam(
            VertexConsumer out,
            PoseStack.Pose pose,
            double x,
            double y,
            double z,
            double X,
            double Y,
            double Z,
            double w,
            int c,
            int a) {
        if (a < 2) return;
        for (int k = 0; k < 2; k++) {
            double dx = k == 0 ? w : 0, dy = k == 1 ? w : 0, dz = k == 0 ? 0 : w;
            vertex(out, pose, x - dx, y - dy, z - dz, c, a);
            vertex(out, pose, x + dx, y + dy, z + dz, c, a);
            vertex(out, pose, X + dx, Y + dy, Z + dz, c, a);
            vertex(out, pose, X - dx, Y - dy, Z - dz, c, a);
            vertex(out, pose, X - dx, Y - dy, Z - dz, c, a);
            vertex(out, pose, X + dx, Y + dy, Z + dz, c, a);
            vertex(out, pose, x + dx, y + dy, z + dz, c, a);
            vertex(out, pose, x - dx, y - dy, z - dz, c, a);
        }
    }

    private static void vertex(
            VertexConsumer out, PoseStack.Pose pose, double x, double y, double z, int c, int a) {
        out.addVertex(pose.pose(), (float) x, (float) y, (float) z)
                .setColor((c >> 16) & 255, (c >> 8) & 255, c & 255, a);
    }

    public static final class State extends BlockEntityRenderState {
        private String kind = "rocket";
        private float yaw;
        private double time;
        private double progress;
        private double work;
        private AerospaceRig.Product product;
        private boolean show;
        private boolean near;
        private boolean medium;
        private boolean sparks;
    }
}
