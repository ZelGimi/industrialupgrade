package com.denfop.render.gascombiner;

import com.denfop.blockentity.mechanism.BlockEntityGasCombiner;
import com.denfop.blockentity.mechanism.GasCombinerVisualState;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class GasCombinerRenderer implements BlockEntityRenderer<BlockEntityGasCombiner> {
    private static final Map<String, ModelResourceLocation> KEYS = new HashMap<>();
    private static Map<String, BakedModel> models = Map.of();
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("industrialupgrade",
            "textures/models/gas_combiner_tint.png");

    private static final float[][] PIVOTS = {{6.853F, 12.063F, 3.763F},
                {4.465F, 15.5F, 12.736F}, {8.013F, 15.483F, 13.884F}, {7.455F, 15.474F, 11.383F}};
    private static final String[] GAUGES = {"needle4", "needle1", "needle2", "needle3"};
    static {
        for (String key : GAUGES)
            KEYS.put(key, ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("industrialupgrade",
                    "block/animation/gas_combiner/" + key)));
    }
    private final Map<Integer, Integer> colors = new HashMap<>();
    private final ModelPart glass = part(CubeListBuilder.create().texOffs(0, 0).addBox(-.39F, -.39F, -.5F,
            .78F, .78F, 1F));
    private final ModelPart core = part(CubeListBuilder.create().texOffs(0, 0).addBox(-.23F, -.23F, -.5F, .46F,
            .46F, 1F));
    private final ModelPart handwheel = part(CubeListBuilder.create().texOffs(0, 0)
            .addBox(-.23F, -.15F, -.23F, .46F, .3F, .46F)
            .addBox(-.92F, -.10F, -.14F, 1.84F, .20F, .28F)
            .addBox(-.14F, -.10F, -.92F, .28F, .20F, 1.84F)
            .addBox(-.92F, -.10F, -.92F, 1.84F, .20F, .20F)
            .addBox(-.92F, -.10F, .72F, 1.84F, .20F, .20F)
            .addBox(-.92F, -.10F, -.72F, .20F, .20F, 1.44F)
            .addBox(.72F, -.10F, -.72F, .20F, .20F, 1.44F));

    public GasCombinerRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelPart part(CubeListBuilder cubes) {
        return new MeshDefinition().getRoot().addOrReplaceChild("part", cubes, PartPose.ZERO).bake(16, 16);
    }

    @SubscribeEvent
    public static void additional(ModelEvent.RegisterAdditional e) {
        for (var id : KEYS.values())
            e.register(id);
    }

    @SubscribeEvent
    public static void baked(ModelEvent.BakingCompleted e) {
        Map<String, BakedModel> next = new HashMap<>();
        for (var entry : KEYS.entrySet()) {
            BakedModel m = e.getModels().get(entry.getValue());
            if (m != null && m != e.getModelManager().getMissingModel())
                next.put(entry.getKey(), m);
        }
        models = Map.copyOf(next);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer((net.minecraft.world.level.block.entity.BlockEntityType<? extends BlockEntityGasCombiner>) BlockBaseMachine3Entity
                .gas_combiner.getBlockType(), GasCombinerRenderer::new);
    }

    @Override
    public void render(BlockEntityGasCombiner tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (tile.getLevel() == null)
            return;
        GasCombinerVisualState state = tile.gasVisual;
        float yaw = switch (tile.getFacing()) {
            case EAST -> -90F;
            case SOUTH -> 180F;
            case WEST -> 90F;
            default -> 0F;
        };
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-.5, 0, -.5);
        for (int i = 0; i < 4; i++) {
            BakedModel model = models.get(GAUGES[i]);
            if (model == null)
                continue;
            float[] p = PIVOTS[i];
            pose.pushPose();
            pose.translate(p[0] / 16F, p[1] / 16F, p[2] / 16F);
            pose.mulPose(Axis.YP.rotationDegrees(-110F + 220F * state.gauge(i, partial)));
            pose.translate(-p[0] / 16F, -p[1] / 16F, -p[2] / 16F);
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType
                    .cutout()),
                    tile.getBlockState(), model, 1F, 1F, 1F, light, overlay);
            pose.popPose();
        }
        float inlet = state.inlet(partial), outlet = state.outlet(partial),
                clock = state.motion(partial);
        wheel(pose, buffers, light, overlay, 9.15F, 13.3F, 6F, inlet);
        wheel(pose, buffers, light, overlay, 11.5F, 16.7F, 12.5F, outlet);
        int a = color(state.inputA()), b = color(state.inputB()),
                out = color(state.product());
        int mixed = blend(a, b, .5F);
        float mix = state.mix();

        sight(pose, buffers, light, overlay, 9.07738F, 12.81515F, 6.6271F, 7.7771F, inlet, clock, a, b, mix);
        sight(pose, buffers, light, overlay, 11.5F, 16.1F, 10.3F, 11.7F, outlet, clock + .35F, blend(mixed,
                out, mix), out, 1F);
        pose.popPose();
    }

    private int color(int id) {
        if (id <= 0)
            return 0xB5C0C6;
        return colors.computeIfAbsent(id, k -> {
            Fluid fluid = BuiltInRegistries.FLUID.byId(k - 1);
            if (fluid == null)
                return 0xB5C0C6;
            return IClientFluidTypeExtensions.of(fluid).getTintColor(new FluidStack(fluid, 1000)) & 0xFFFFFF;
        });
    }

    private static int blend(int a, int b, float t) {
        return (Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t) << 16)
        | (Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t) << 8)
        | Math.round((a & 255) * (1 - t) + (b & 255) * t);
    }

    private void wheel(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float x, float y,
            float z, float open) {
        pose.pushPose();
        pose.translate(x / 16F, y / 16F, z / 16F);
        pose.mulPose(Axis.YP.rotationDegrees(160F * open));
        tint(handwheel, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), light, overlay, 0x6B7379,
                1F);
        pose.popPose();
    }

    private void sight(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float x, float y,
            float start, float end, float open, float clock, int a, int b, float mix) {
        VertexConsumer vertex = buffers.getBuffer(RenderType.entityTranslucent(WHITE));
        float length = end - start;
        if (open > .015F) {
            for (int i = 0; i < 4; i++) {
                float u = clock + i * .25F;
                u -= (float) Math.floor(u);
                float fade = Math.min(1F, Math.min(u, 1F - u) * 8F);
                float half = Math.min(.13F, Math.min(u, 1F - u));
                if (half < .005F)
                    continue;
                int tint = blend((i & 1) == 0 ? a : b, blend(a, b, .5F), mix * .85F);
                pose.pushPose();
                pose.translate(x / 16F, y / 16F,(start + u * length) / 16F);
                pose.scale(1F, 1F, 2F * half * length);
                tint(core, pose, vertex, light, overlay, tint, .85F * open * fade);
                pose.popPose();
            }
        }
        pose.pushPose();
        pose.translate(x / 16F, y / 16F,(start + end) / 32F);
        pose.scale(1F, 1F, length);
        tint(glass, pose, vertex, light, overlay, 0xB9D9E3, .21F);
        pose.popPose();
    }

    private static void tint(ModelPart part, PoseStack pose, VertexConsumer vertex, int light, int overlay,
            int color, float alpha) {
        part.render(pose, vertex, light, overlay,(Math.round(alpha * 255F) << 24) | (color & 0xFFFFFF));
    }
}
