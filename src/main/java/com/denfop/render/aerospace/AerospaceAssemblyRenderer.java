package com.denfop.render.aerospace;
import com.denfop.IUItem;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.*;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.render.animation.EnergyMatterVisual;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import com.mojang.math.Axis;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import java.util.Map;
import java.util.HashMap;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class AerospaceAssemblyRenderer implements BlockEntityRenderer<BlockEntityBase> {
    private static final Map<String, ModelResourceLocation> KEYS = new HashMap<>();
    private static final Map<String, AerospaceRig.Arm[]> ARMS = new HashMap<>();
    private static final Map<String, AerospaceRig.Product> PRODUCTS = new HashMap<>();
    static {
        for (String k : AerospaceRig.KEYS)
            KEYS.put(k, key(k));
        for (String kind : new String[]{"rocket", "satellite", "probe"}) {
            ARMS.put(kind, AerospaceRig.arms(kind));
            for (String tier : new String[]{"", "adv_", "imp_", "per_"})
                PRODUCTS.put(tier + kind, AerospaceRig.product(tier + kind));
        }
    }
    private static volatile Map<String, BakedModel> models = Map.of();
    private static long budgetTick = Long.MIN_VALUE;
    private static Object budgetLevel;
    private static final java.util.Set<Long> sparkTiles = new java.util.HashSet<>();

    public AerospaceAssemblyRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelResourceLocation key(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("industrialupgrade",
                "block/animation/aerospace/" + name));
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (var k : KEYS.values())
            event.register(k);
    }

    @SubscribeEvent
    public static void baked(ModelEvent.BakingCompleted event) {
        Map<String, BakedModel> next = new HashMap<>();
        for (var e : KEYS.entrySet()) {
            BakedModel m = event.getModels().get(e.getValue());
            if (m != null && m != event.getModelManager().getMissingModel())
                next.put(e.getKey(), m);
        }
        models = Map.copyOf(next);
    }

    @SubscribeEvent
    public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.rocket_assembler.getBlockType(), AerospaceAssemblyRenderer::new);
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.satellite_assembler.getBlockType(), AerospaceAssemblyRenderer::new);
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.probe_assembler.getBlockType(), AerospaceAssemblyRenderer::new);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityBase tile) {
        return new AABB(tile.getBlockPos()).inflate(1.25);
    }

    private static String name(ItemStack s) {
        if (s.isEmpty())
            return "";
        var i = s.getItem();
        if (i == IUItem.rocket.getItem())
            return "rocket";
        if (i == IUItem.adv_rocket.getItem())
            return "adv_rocket";
        if (i == IUItem.imp_rocket.getItem())
            return "imp_rocket";
        if (i == IUItem.per_rocket.getItem())
            return "per_rocket";
        if (i == IUItem.satellite.getItem())
            return "satellite";
        if (i == IUItem.adv_satellite.getItem())
            return "adv_satellite";
        if (i == IUItem.imp_satellite.getItem())
            return "imp_satellite";
        if (i == IUItem.per_satellite.getItem())
            return "per_satellite";
        if (i == IUItem.probe.getItem())
            return "probe";
        if (i == IUItem.adv_probe.getItem())
            return "adv_probe";
        if (i == IUItem.imp_probe.getItem())
            return "imp_probe";
        if (i == IUItem.per_probe.getItem())
            return "per_probe";
        return "";
    }

    @Override
    public void render(BlockEntityBase tile, float partial, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        if (tile.getLevel() == null || tile.getLevel() != Minecraft.getInstance().level)
            return;
        String kind = tile instanceof BlockEntityRocketAssembler ? "rocket" : tile instanceof BlockEntitySatelliteAssembler
                ? "satellite" : "probe";
        EnergyMatterVisual visual = AerospaceSync.visual(tile);
        if (visual == null)
            return;
        double time = tile.getLevel().getGameTime() + AerospaceMotion.clamp(partial),
                p = AerospaceMotion.clamp(visual.timeline.progress(time));
        boolean done = visual.timeline.flash(time);
        double work = visual.timeline.intensity(time);
        if (done)
            p = 1;
        double distance = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(tile.getBlockPos()
                .getX() + .5, tile.getBlockPos().getY() + .5, tile.getBlockPos().getZ() + .5);
        boolean near = distance <= 24 * 24, medium = distance <= 48 * 48;
        float yaw = switch (tile.getFacing()) {
            case EAST -> -90;
            case SOUTH -> 180;
            case WEST -> 90;
            default -> 0;
        };
        String name = name(done ? visual.completedResult : visual.result);
        AerospaceRig.Product product = PRODUCTS.get(name);
        boolean show = product != null && name.endsWith(kind) && (p > .01 || work > .01 || done);
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(-.5, -.5, -.5);
            AerospaceRig.Arm[] arms = ARMS.get(kind);
            int selected = AerospaceMotion.activeArm(p, arms.length);
            double scanYaw = AerospaceMotion.scanYaw(p);
            double[] tool = null, target = null;
            for (int i = 0; i < arms.length; i++) {
                AerospaceRig.Arm arm = arms[i];
                double strength = medium && show && i == selected ? AerospaceMotion.armPower(p, arms.length,
                        i) * work : 0;
                double a = arm.a() * strength, b = arm.b() * strength;
                double[] wrist = AerospaceMotion.tip(arm.wrist(), arm.shoulder(), arm.elbow(), arm.axis(),
                        a, b);
                double[] hit = show && strength > 0 && p >= product.parts()[0].start() ? surface(product, p,
                        wrist, scanYaw) : null;
                double[] local = hit == null ? arm.tip() : AerospaceMotion.inverseTip(hit, arm.shoulder(),
                        arm.elbow(), arm.axis(), a, b);
                double blend = AerospaceMotion.ramp(strength, 0, .16);
                AerospaceMotion.Aim aim = AerospaceMotion.aim(arm.wrist(), arm.restYaw(), arm.restPitch(),
                        arm.length(), local, blend);
                pose.pushPose();
                try {
                    pivot(pose, arm.shoulder(), arm.axis(), a);
                    draw(arm.key() + "_base", tile, pose, buffers, light, overlay);
                    pivot(pose, arm.elbow(), arm.axis(), b);
                    draw(arm.key() + "_fore", tile, pose, buffers, light, overlay);

                    pivot(pose, arm.wrist(), 'y', aim.yaw());
                    pivot(pose, arm.wrist(), 'x', aim.pitch() - arm.restPitch());
                    pivot(pose, arm.wrist(), 'y', -arm.restYaw());
                    draw(arm.key() + "_head", tile, pose, buffers, light, overlay);
                } finally {
                    pose.popPose();
                }
                if (hit != null && strength >= .16) {
                    double[] muzzle = AerospaceMotion.tip(aim.muzzle(), arm.shoulder(), arm.elbow(), arm.axis(),
                            a, b);
                    if (AerospaceMotion.distance(wrist, hit) > arm.length() + .008) {
                        tool = muzzle;
                        target = hit;
                    }
                }
            }
            if (!show || !medium)
                return;
            pose.pushPose();
            try {
                pose.translate(.5, product.height(), .5);
                pivot(pose, new double[]{0, 0, 0}, 'y', scanYaw);
                float scale = (float) product.scale();
                pose.scale(scale, scale, scale);
                double[] center = product.center();
                pose.translate(-center[0], -center[1], -center[2]);
                for (AerospaceRig.Part part : product.parts()) {
                    if (p < part.start())
                        continue;
                    double install = AerospaceMotion.ramp(p, part.start(), part.start() + .07);
                    double hinge = 0;
                    if (part.key().contains("/panel"))
                        hinge = part.angle() * (1 - AerospaceMotion.ramp(p, .70, .84) + AerospaceMotion.ramp(p,
                                .90, .99));
                    else if (part.key().contains("/dish"))
                        hinge = part.angle() * AerospaceMotion.pulse(p, .80, .97) * Math.sin(p * 90);
                    pose.pushPose();
                    try {
                        pose.translate(0, .05 * (1 - install), 0);
                        pivot(pose, part.pivot(), part.axis(), hinge);
                        String lod = part.key() + "_lod";
                        draw(!near && models.containsKey(lod) ? lod : part.key(), tile, pose, buffers, light,
                                overlay);
                    } finally {
                        pose.popPose();
                    }
                }
            } finally {
                pose.popPose();
            }
            if (work < .05 || p < .10 || p > .98)
                return;
            if (tool != null && target != null) {
                double targetY = target[1];
                VertexConsumer out = buffers.getBuffer(RenderType.lightning());
                beam(out, pose, tool[0], tool[1], tool[2], target[0], targetY, target[2], .008, 0xBDEFFF, 190);
                if (near && p < .80 && allowance(tile, time)) {
                    for (int j = 0; j < 3; j++) {
                        double u = (time * .13 + j * .31) % 1,
                                ang = j * 2.39996 + Math.floor(time / 4) * .9,
                                r = .035 + .11 * u;
                        beam(out, pose, target[0] + r * Math.cos(ang), targetY + .05 * u, target[2] + r * Math.sin(ang),
                                target[0] + (r + .025) * Math.cos(ang), targetY + .065 * u, target[2] + (r
                                + .025) * Math.sin(ang), .004, 0xFFD7A1,(int)(180 * (1 - u)));
                    }
                }
            }
        } finally {
            pose.popPose();
        }
    }

    private static double[] surface(AerospaceRig.Product product, double p, double[] tool, double scanYaw) {
        tool = AerospaceMotion.rotate(tool, new double[]{.5, product.height(), .5}, 'y', -scanYaw);
        AerospaceRig.Part part = product.parts()[0];
        for (AerospaceRig.Part candidate : product.parts())
            if (p >= candidate.start() && candidate.start() >= part.start())
                part = candidate;
        double install = AerospaceMotion.ramp(p, part.start(), part.start() + .07),
                offset = .05 * (1 - install), angle = 0;
        if (part.key().contains("/panel"))
            angle = part.angle() * (1 - AerospaceMotion.ramp(p, .70, .84) + AerospaceMotion.ramp(p, .90, .99));
        else if (part.key().contains("/dish"))
            angle = part.angle() * AerospaceMotion.pulse(p, .80, .97) * Math.sin(p * 90);
        double sc = product.scale();
        double[] origin = product.center();
        double[] local = {origin[0] + (tool[0] - .5) / sc, origin[1] + (tool[1] - product.height() - offset) / sc,
                    origin[2] + (tool[2] - .5) / sc};
        local = AerospaceMotion.rotate(local, part.pivot(), part.axis(), -angle);
        double[] c = part.center(), h = part.half(), d = {local[0] - c[0], local[1] - c[1], local[2] - c[2]};
        d = AerospaceMotion.rotate(d, new double[]{0, 0, 0}, 'y', 24 * Math.sin(p * 8 * Math.PI));
        double t = 1;
        for (int i = 0; i < 3; i++)
            if (Math.abs(d[i]) > 1e-7)
                t = Math.min(t, Math.max(.001, h[i]) / Math.abs(d[i]));
        double[] hit = AerospaceMotion.rotate(new double[]{c[0] + d[0] * t, c[1] + d[1] * t, c[2] + d[2] * t},
                part.pivot(), part.axis(), angle);
        return AerospaceMotion.rotate(new double[]{.5 + (hit[0] - origin[0]) * sc, product.height() + offset
                    + (hit[1] - origin[1]) * sc, .5 + (hit[2] - origin[2]) * sc}, new double[]{.5, product.height(),
                    .5}, 'y', scanYaw);
    }

    private static boolean allowance(BlockEntityBase tile, double t) {
        long tick = (long) t;
        if (budgetLevel != tile.getLevel() || budgetTick != tick) {
            budgetLevel = tile.getLevel();
            budgetTick = tick;
            sparkTiles.clear();
        }
        long pos = tile.getBlockPos().asLong();
        if (sparkTiles.contains(pos))
            return true;
        if (sparkTiles.size() >= 32)
            return false;
        sparkTiles.add(pos);
        return true;
    }

    private static void pivot(PoseStack pose, double[] p, char axis, double a) {
        if (Math.abs(a) < 1e-7)
            return;
        pose.translate(p[0], p[1], p[2]);
        switch (axis) {
            case 'x' -> pose.mulPose(Axis.XP.rotationDegrees((float) a));
            case 'y' -> pose.mulPose(Axis.YP.rotationDegrees((float) a));
            default -> pose.mulPose(Axis.ZP.rotationDegrees((float) a));
        }
        pose.translate(-p[0], -p[1], -p[2]);
    }

    private static void draw(String name, BlockEntityBase tile, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        BakedModel model = models.get(name);
        if (model != null)
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType
                    .cutout()), tile.getBlockState(), model, 1, 1, 1, light, overlay);
    }

    private static void beam(VertexConsumer out, PoseStack pose, double x, double y, double z, double X, double Y,
            double Z, double w, int c, int a) {
        if (a < 2)
            return;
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

    private static void vertex(VertexConsumer out, PoseStack pose, double x, double y, double z, int c, int a) {
        out.addVertex(pose.last().pose(),(float) x,(float) y,(float) z).setColor((c >> 16) & 255,(c >> 8) & 255,
                c & 255, a);
    }
}
