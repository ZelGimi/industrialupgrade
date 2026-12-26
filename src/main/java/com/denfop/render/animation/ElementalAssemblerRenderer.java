package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.base.BlockEntityBaseWorldCollector;
import com.denfop.blockentity.base.EnumTypeCollector;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ElementalAssemblerRenderer implements BlockEntityRenderer<BlockEntityBase> {
    private static final String[] PARTS = {"air/core", "water/low", "water/mid", "water/high",
                "earth/core", "earth/jaw_n", "earth/jaw_s", "earth/jaw_e", "earth/jaw_w",
                "end/ring_mid", "end/ring_top", "nether/core"};
    private static final Map<String, ModelResourceLocation> KEYS = new HashMap<>();
    static {
        for (String part : PARTS)
            KEYS.put(part, ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("industrialupgrade",
                    "block/animation/elemental/" + part)));
    }
    private static volatile Map<String, BakedModel> models = Map.of();
    private final BlockEntityRendererProvider.Context context;

    public ElementalAssemblerRenderer(BlockEntityRendererProvider.Context context) {
        this.context = context;
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (var key : KEYS.values())
            event.register(key);
    }

    @SubscribeEvent
    public static void baked(ModelEvent.BakingCompleted event) {
        Map<String, BakedModel> next = new HashMap<>();
        for (var e : KEYS.entrySet()) {
            BakedModel model = event.getModels().get(e.getValue());
            if (model != null && model != event.getModelManager().getMissingModel())
                next.put(e.getKey(), model);
        }
        models = Map.copyOf(next);
    }

    @SubscribeEvent
    public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.aer_assembler.getBlockType(), ElementalAssemblerRenderer::new);
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.aqua_assembler.getBlockType(), ElementalAssemblerRenderer::new);
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.earth_assembler.getBlockType(), ElementalAssemblerRenderer::new);
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.ender_assembler.getBlockType(), ElementalAssemblerRenderer::new);
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.nether_assembler.getBlockType(), ElementalAssemblerRenderer::new);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityBase tile) {
        return new AABB(tile.getBlockPos()).inflate(.45);
    }

    @Override
    public void render(BlockEntityBase base, float partial, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        if (!(base instanceof BlockEntityBaseWorldCollector tile) || tile.getLevel() == null || tile.getLevel() != Minecraft
                .getInstance().level)
            return;

        boolean activeModel = tile.getBlockState().getValue(tile.getBlock().typeProperty).equals(tile.getBlock().typeProperty
                .getState(tile.getTeBlock(), "active"));
        double now = tile.getLevel().getGameTime() + ElementalVisual.clamp(partial);
        double p = tile.elementalVisual.progress(now), flash = tile.elementalVisual.flash(now);
        if (!activeModel && flash <= 0)
            return;
        double t = (now + (tile.getBlockPos().asLong() & 255)) % 72000;
        double dist = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(Vec3.atCenterOf(tile
                .getBlockPos()));
        boolean near = dist <= 24 * 24, medium = dist <= 48 * 48;

        float yaw = switch (tile.getFacing()) {
            case EAST -> -90;
            case SOUTH -> 180;
            case WEST -> 90;
            default -> 0;
        };
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            if (tile.getFacing() == net.minecraft.core.Direction.UP)
                pose.mulPose(Axis.XP.rotationDegrees(90));
            else if (tile.getFacing() == net.minecraft.core.Direction.DOWN)
                pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.translate(-.5, -.5, -.5);
            float angle = (float)(t * 3);
            int glow = glow(light, .35 + .55 * p);
            if (activeModel)
                switch (tile.enumTypeCollector) {
                    case AER -> part("air/core", tile, pose, buffers, glow, overlay, .5, .5, .5, 0, 0, 0, angle * 2,
                            (float)(12 * Math.sin(t * .09)), 1, 1, 1);
                    case AQUA -> {
                        part("water/low", tile, pose, buffers, glow, overlay, .5, 5 / 16.0, .5, 0, .018 * Math.sin(t * .11),
                                0, -angle, 0, 1, 1, 1);
                        part("water/mid", tile, pose, buffers, glow, overlay, .5, .5, .5, 0, 0, 0, angle * 1.4f,
                                0, 1, 1, 1);
                        part("water/high", tile, pose, buffers, glow, overlay, .5, 11 / 16.0, .5, 0, -.018 * Math.sin(t * .11),
                                0, -angle, 0, 1, 1, 1);
                    }
                    case EARTH -> {
                        double stroke = .5 - .5 * Math.cos(t * .20);
                        part("earth/core", tile, pose, buffers, light, overlay, .5, .5, .5, 0, 0, 0, 0, 0,
                                1,(float)(1 - .23 * stroke), 1);
                        double slide = .035 * stroke;
                        part("earth/jaw_n", tile, pose, buffers, light, overlay, .5, .5, .5, 0, 0, slide, 0,
                                0, 1, 1, 1);
                        part("earth/jaw_s", tile, pose, buffers, light, overlay, .5, .5, .5, 0, 0, -slide,
                                0, 0, 1, 1, 1);
                        part("earth/jaw_e", tile, pose, buffers, light, overlay, .5, .5, .5, -slide, 0, 0,
                                0, 0, 1, 1, 1);
                        part("earth/jaw_w", tile, pose, buffers, light, overlay, .5, .5, .5, slide, 0, 0, 0,
                                0, 1, 1, 1);
                    }
                    case END -> {
                        part("end/ring_mid", tile, pose, buffers, glow, overlay, .5, .85, .5, 0, 0, 0, angle,
                                0, .90f, 1, .90f);
                        part("end/ring_top", tile, pose, buffers, glow, overlay, .5, .975, .5, 0, .015 * Math.sin(t * .10),
                                0, -angle * 1.2f, 0, .90f, 1, .90f);
                    }
                    case NETHER -> {
                        float pulse = (float)(.93 + .055 * Math.sin(t * .18));
                        part("nether/core", tile, pose, buffers, glow, overlay, .5, .47, .5, 0, 0, 0, -angle * .65f,
                                0, pulse, 1, pulse);
                    }
                    default -> {
                        return;
                    }
                }
            if (!medium)
                return;
            VertexConsumer aura = buffers.getBuffer(ElementalGeometry.AURA);
            if (activeModel)
                effects(tile.enumTypeCollector, aura, pose, t, p, near);
            ItemStack visualResult = flash > 0 ? tile.elementalVisual.completedResult : tile.elementalVisual.result;
            if (near && !visualResult.isEmpty() && (p > .86 || flash > 0)) {
                double q = Math.max(flash, ElementalVisual.clamp((p - .86) / .14));
                pose.pushPose();
                pose.translate(.5, 1.18 + .10 * Math.sin(t * .08), .5);
                pose.mulPose(Axis.YP.rotationDegrees(angle));
                float scale = (float)(.15 + .15 * q);
                pose.scale(scale, scale, scale);
                context.getItemRenderer().renderStatic(visualResult, net.minecraft.world.item.ItemDisplayContext.FIXED,
                        glow, overlay, pose, buffers, tile.getLevel(), 0);
                pose.popPose();
            }
            if (flash > 0)
                ElementalGeometry.ring(aura, pose, .18 + .38 * (1 - flash), 1.03, 0, Math.PI * 2, near ? 20
                        : 10, .012, color(tile.enumTypeCollector),(float)(.7 * flash));
        } finally {
            pose.popPose();
        }
    }

    private static int glow(int light, double level) {
        return (light & ~0xF0) | (Math.max((light >> 4) & 15,(int)(15 * level)) << 4);
    }

    private static int color(EnumTypeCollector type) {
        return switch (type) {
            case AER -> 0xC5FFF4;
            case AQUA -> 0x3DAFFF;
            case EARTH -> 0xC6AE6C;
            case END -> 0xC18AFF;
            case NETHER -> 0xFF6726;
            default -> 0xFFFFFF;
        };
    }

    private static void part(String name, BlockEntityBase tile, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay,
            double x, double y, double z, double dx, double dy, double dz, float yaw, float roll, float sx,
            float sy, float sz) {
        BakedModel model = models.get(name);
        if (model == null)
            return;
        pose.pushPose();
        pose.translate(x + dx, y + dy, z + dz);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (roll != 0)
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(sx, sy, sz);
        pose.translate(-x, -y, -z);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType
                .cutout()), tile.getBlockState(), model, 1, 1, 1, light, overlay);
        pose.popPose();
    }

    private static void effects(EnumTypeCollector type, VertexConsumer out, PoseStack pose, double t, double p,
            boolean near) {
        int c = color(type);
        float alpha = (float)(.32 + .35 * p);
        switch (type) {
            case AER -> {
                for (int j = 0; j < (near ? 3 : 2); j++) {
                    double a = t * .10 + j * 2 * Math.PI / 3;
                    Vec3 prev = null;
                    for (int i = 0; i <= (near ? 18 : 9); i++) {
                        double u = i / (near ? 18.0 : 9.0);
                        Vec3 pt = ElementalGeometry.polar(.45 - .25 * u, .22 + .55 * u, a + u * 4.3);
                        if (prev != null)
                            ElementalGeometry.tube(out, pose, prev, pt, .009, c, alpha, 4);
                        prev = pt;
                    }
                }
            }
            case AQUA -> {
                for (int j = 0; j < 3; j++) {
                    double wave = (t * .025 + j / 3.0) % 1;
                    double y = .20 + .60 * wave;
                    ElementalGeometry.ring(out, pose, .37 + .055 * Math.sin(wave * Math.PI), y, t * .06, Math.PI * 1.55,
                            near ? 16 : 8, .013, c, alpha);
                    if (near)
                        ElementalGeometry.spark(out, pose, ElementalGeometry.polar(.36, y, t * .08 + j * 2.1),
                                .025, 0xC5F5FF, alpha);
                }
            }
            case EARTH -> {
                double press = .5 - .5 * Math.cos(t * .20);
                for (int j = 0; j < 4; j++) {
                    double a = j * Math.PI / 2;
                    Vec3 from = ElementalGeometry.polar(.30, .5, a),
                            to = ElementalGeometry.polar(.13, .5, a);
                    ElementalGeometry.tube(out, pose, from, to, .013, c,(float)(alpha * press), 4);
                    if (near)
                        ElementalGeometry.spark(out, pose, ElementalGeometry.polar(.16, .50 + .06 * Math.sin(t * .19
                                + j), a), .025, c,(float)(alpha * press));
                }
                ElementalGeometry.ring(out, pose, .14 + .17 * (1 - press), .48, 0, Math.PI * 2, near ? 16 : 8,
                        .012, c,(float)(alpha * press));
            }
            case END -> {
                for (int j = 0; j < (near ? 8 : 4); j++) {
                    double a = t * .07 + j * Math.PI / 4, u = (t * .035 + j * .19) % 1;
                    Vec3 from = ElementalGeometry.polar(.38, .83 + .16 * u, a),
                            to = ElementalGeometry.polar(.05 + .15 * (1 - u), 1.05, a + .6);
                    ElementalGeometry.tube(out, pose, from, to, .009, c, alpha, 4);
                }
                ElementalGeometry.ring(out, pose, .25, 1.04, -t * .08, Math.PI * 1.7, near ? 20 : 10, .013,
                        0xE7C9FF, alpha);
            }
            case NETHER -> {
                for (int j = 0; j < (near ? 8 : 4); j++) {
                    double u = (t * .035 + j * .143) % 1, a = t * .11 + j * 2.4;
                    Vec3 point = ElementalGeometry.polar(.29 + .06 * Math.sin(u * Math.PI), .24 + .57 * u,
                            a);
                    ElementalGeometry.tube(out, pose, point, point.add(.02 * Math.cos(a), .07, .02 * Math.sin(a)),
                            .014, u > .6 ? 0xFFC773 : c,(float)(alpha * (1 - u)), 4);
                }
                ElementalGeometry.ring(out, pose, .38, .31, t * .08, Math.PI * 1.8, near ? 16 : 8, .012, c,
                        alpha);
            }
            default -> {}
        }
    }
}
