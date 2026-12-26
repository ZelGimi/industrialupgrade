package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.base.BlockEntitySunnariumMaker;
import com.denfop.blockentity.base.BlockEntityConverterSolidMatter;
import com.denfop.blocks.mechanism.BlockSunnariumPanelMakerEntity;
import com.denfop.blocks.mechanism.BlockConverterMatterEntity;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import java.util.Map;
import java.util.HashMap;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class EnergyMatterRenderer implements BlockEntityRenderer<BlockEntityBase> {
    private static final String SOLAR = "solar/core", MATTER = "matter/core";
    private static final Map<String, ModelResourceLocation> KEYS = Map.of(SOLAR, key(SOLAR), MATTER, key(MATTER));
    private static volatile Map<String, BakedModel> models = Map.of();

    private static final int[] COLORS = {0xE2DED4, 0xFFD064, 0x62C5F1, 0xF17B4E, 0x8178D7, 0x9DC477, 0xCA9EFF,
                0xB9E7E2};
    private final BlockEntityRendererProvider.Context context;

    public EnergyMatterRenderer(BlockEntityRendererProvider.Context context) {
        this.context = context;
    }

    private static ModelResourceLocation key(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("industrialupgrade",
                "block/animation/energy_matter/" + name));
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
        event.registerBlockEntityRenderer(BlockSunnariumPanelMakerEntity.gen_sunnarium.getBlockType(), EnergyMatterRenderer::new);
        event.registerBlockEntityRenderer(BlockConverterMatterEntity.converter_matter.getBlockType(), EnergyMatterRenderer::new);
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
    public void render(BlockEntityBase tile, float partial, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        if (tile.getLevel() == null || tile.getLevel() != Minecraft.getInstance().level)
            return;
        boolean solar = tile instanceof BlockEntitySunnariumMaker;
        EnergyMatterVisual visual = solar ? ((BlockEntitySunnariumMaker) tile).energyMatterVisual : ((BlockEntityConverterSolidMatter) tile)
                .energyMatterVisual;
        double time = tile.getLevel().getGameTime() + EnergyMatterTimeline.clamp(partial);
        EnergyMatterTimeline clock = visual.timeline;
        double distance = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(tile.getBlockPos()
                .getX() + .5, tile.getBlockPos().getY() + .5, tile.getBlockPos().getZ() + .5);
        boolean near = distance <= 24 * 24, medium = distance <= 48 * 48;
        double angle = clock.angle(time), intensity = clock.intensity(time),
                p = EnergyMatterTimeline.clamp(clock.progress(time));
        boolean flash = clock.flash(time);
        double glow = Math.max(intensity * (.35 + .65 * p), clock.flashStrength(time));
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
            switch (tile.getFacing()) {
                case UP -> pose.mulPose(Axis.XP.rotationDegrees(90));
                case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(-90));
                default -> {}
            }
            pose.translate(-.5, -.5, -.5);
            boolean reconstruct = !solar && (p > 0 || intensity > .01 || flash);
            int phase = EnergyMatterTimeline.phase(p, flash);
            double form = EnergyMatterTimeline.range(p, .40, .85);
            double itemMix = flash ? 1 : EnergyMatterTimeline.range(p, .85, 1);

            ItemStack result = flash ? visual.completedResult : visual.result;
            boolean showItem = medium && reconstruct && phase >= 4 && itemMix > .10 && !result.isEmpty();
            if (showItem) {
                pose.pushPose();
                pose.translate(.5, .53125, .5);
                pose.mulPose(Axis.YP.rotationDegrees((float)(angle * .7)));
                float scale = (float)(.20 + .25 * itemMix);
                pose.scale(scale, scale, scale);
                context.getItemRenderer().renderStatic(result, net.minecraft.world.item.ItemDisplayContext.FIXED,
                        glowLight(light, glow), overlay, pose, buffers, tile.getLevel(), 0);
                ;
                pose.popPose();
            } else {
                double scale = solar ? 1 + .045 * intensity * Math.sin(angle * Math.PI / 90) : reconstruct
                        ? .24 + .72 * form : 1;
                if (!medium) {
                    scale = 1;
                    angle = 0;
                }
                double cy = solar ? .5 : .53125;
                pose.pushPose();
                pose.translate(.5, cy, .5);
                pose.mulPose(Axis.YP.rotationDegrees((float) angle));
                pose.scale((float) scale,(float) scale,(float) scale);
                pose.translate(-.5, -cy, -.5);
                draw(solar ? SOLAR : MATTER, tile, pose, buffers, glowLight(light, medium ? glow : 0), overlay);
                pose.popPose();
            }
            if (!medium || glow < .015)
                return;
            VertexConsumer out = buffers.getBuffer(RenderType.lightning());
            double a = angle * Math.PI / 180;
            int detail = near ? 8 : 4;
            for (int i = 0; i < (near ? 3 : 1); i++) {
                double offset = i * Math.PI * 2 / 3;
                arc(out, pose, a + offset, false, .43, .55, detail, solar ? 0xFFD365 : 0xB0A0DE, glow);
                arc(out, pose, -a + offset, true, .43, .55, detail, solar ? 0xFFF0AD : 0xA9C5F4, glow);
            }
            if (!solar && phase >= 2) {
                double flow = glow * (phase == 4 ? .45 : 1);

                for (int i = 0; i < 8; i++)
                    if (((flash ? visual.completedMask : visual.mask) & (1 << i)) != 0) {
                        double u = (angle / 360 + i * .137) % 1;
                        stream(out, pose, i * Math.PI / 4, u, COLORS[i], flow, near ? 6 : 3);
                    }
            }
            if (flash && near)
                arc(out, pose, a, false, .12 + .25 * (1 - clock.flashStrength(time)), Math.PI * 2, 16, solar
                        ? 0xFFF4B6 : 0xE5D8FF, clock.flashStrength(time));
        } finally {
            pose.popPose();
        }
    }

    private static int glowLight(int light, double glow) {
        int block = Math.max((light >> 4) & 15,(int) Math.round(15 * EnergyMatterTimeline.clamp(glow)));
        return (light & ~0xF0) | (block << 4);
    }

    private static void draw(String k, BlockEntityBase tile, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        BakedModel model = models.get(k);
        if (model == null)
            return;
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType
                .cutout()), tile.getBlockState(), model, 1f, 1f, 1f, light, overlay);
    }

    private static void arc(VertexConsumer out, PoseStack pose, double angle, boolean vertical, double radius,
            double length, int steps, int color, double power) {
        for (int i = 0; i < steps; i++) {
            double a = angle + length * i / steps, b = angle + length * (i + 1) / steps;
            double alpha = power * Math.sin(Math.PI * (i + .5) / steps);
            float w = .015f;
            if (vertical)
                quad(out, pose, .5 + radius * Math.cos(a), .5 + radius * Math.sin(a), .5, .5 + radius * Math.cos(b),
                        .5 + radius * Math.sin(b), .5, w, 0, color, alpha);
            else
                quad(out, pose, .5 + radius * Math.cos(a), .5, .5 + radius * Math.sin(a), .5 + radius * Math.cos(b),
                        .5, .5 + radius * Math.sin(b), w, 1, color, alpha);
        }
    }

    private static void stream(VertexConsumer out, PoseStack pose, double a, double phase, int color, double power,
            int steps) {
        for (int i = 0; i < steps; i++) {
            double u = Math.min(1, phase + i * .20 / steps), v = Math.min(1, phase + (i + 1) * .20 / steps);
            if (v <= u)
                break;
            double r = .43 - .31 * u, s = .43 - .31 * v;
            quad(out, pose, .5 + r * Math.cos(a + u * .6), .53125 + .075 * Math.sin(u * Math.PI), .5 + r * Math.sin(a
                    + u * .6), .5 + s * Math.cos(a + v * .6), .53125 + .075 * Math.sin(v * Math.PI), .5 + s * Math.sin(a
                    + v * .6), .012f, 1, color, power * Math.sin(Math.PI * (i + .5) / steps));
        }
    }

    private static void quad(VertexConsumer out, PoseStack pose, double x, double y, double z, double X, double Y,
            double Z, float w, int plane, int color, double power) {
        double length = plane == 0 ? Math.hypot(X - x, Y - y) : Math.hypot(X - x, Z - z);
        double dx = plane == 0 ? -w * (Y - y) / (length + 1e-8) : w * (Z - z) / (length + 1e-8);
        double dy = plane == 0 ? w * (X - x) / (length + 1e-8) : 0;
        double dz = plane == 0 ? 0 : -w * (X - x) / (length + 1e-8);
        int a = (int)(210 * EnergyMatterTimeline.clamp(power));
        if (a < 2)
            return;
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

    private static void vertex(VertexConsumer out, PoseStack pose, double x, double y, double z, int c, int a) {
        out.addVertex(pose.last().pose(),(float) x,(float) y,(float) z).setColor((c >> 16) & 255,(c >> 8) & 255,
                c & 255, a);
    }
}
