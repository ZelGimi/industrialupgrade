package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import java.util.*;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PrimalMachineAnimation implements BlockEntityRenderer<BlockEntityBase> {
    private static final Map<String, ModelResourceLocation> KEYS = new LinkedHashMap<>();
    private static volatile Map<String, BakedModel> models = Map.of();
    private static final Map<BlockEntityBase, Motion> STATES = new WeakHashMap<>();
    private static final String[] METALS = {"copper", "gold", "iron", "tin"};

    private static final class Motion {
        final SmoothMechanicalValue movement = new SmoothMechanicalValue();
        final SmoothMechanicalValue coating = new SmoothMechanicalValue();
        final SmoothMechanicalValue feed = new SmoothMechanicalValue();
        String metal = "";
        long lastTick = Long.MIN_VALUE;
        int sequence = -1;
    }
    static {
        for (String k : new String[]{"compressor/piston", "macerator/piston", "squeezer/handle", "rolling/left",
                    "rolling/right", "rolling/left_rod", "rolling/right_rod"})
            add(k);
        for (String metal : METALS) {
            add("wire/" + metal);
            add("wire/" + metal + "_coat");
        }
    }

    private static void add(String name) {
        KEYS.put(name, ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("industrialupgrade",
                "block/animation/primal/" + name)));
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
        STATES.clear();
    }

    @SubscribeEvent
    public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(com.denfop.blocks.mechanism.BlockPrimalWireInsulatorEntity.primal_wire_insulator
                .getBlockType(), PrimalMachineAnimation::new);
    }

    public PrimalMachineAnimation(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(BlockEntityBase tile, float partial, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        renderParts(tile, partial, pose, buffers, light, overlay);
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntityBase tile) {
        return new AABB(tile.getBlockPos()).inflate(1.0, 2.0, 1.0);
    }

    private static double time(BlockEntityBase tile, float partial) {
        return tile.getLevel().getGameTime() + Math.max(0, Math.min(1, partial));
    }

    private static String metal(BlockEntityBase tile) {
        for (String metal : METALS)
            if (tile.active.equals(metal) || tile.active.equals(metal + "_final"))
                return metal;
        return "";
    }

    private static Motion motion(BlockEntityBase tile) {
        long tick = tile.getLevel().getGameTime();
        Motion m = STATES.get(tile);
        if (m == null || tick < m.lastTick) {
            m = new Motion();
            m.movement.reset(0, tick);
            m.coating.reset(0, tick);
            m.feed.reset(1, tick);
            if (tile instanceof BlockEntityPrimalWireInsulator)
                m.metal = metal(tile);
            STATES.put(tile, m);
        }
        if (m.lastTick == tick && m.sequence == tile.primalVisualSequence)
            return m;
        m.lastTick = tick;
        double fraction = tile.primalVisualProgress / 1000.0;
        if (tile instanceof BlockEntityMacerator) {
            boolean hit = tile.primalVisualSequence != 0 && tick - tile.primalVisualTick < 4;
            m.movement.aim(hit ? 1 : 0, tick, hit ? 2 : 4);
        } else if (tile instanceof BlockEntityPrimalWireInsulator wire) {
            String metal = metal(tile);
            if (!metal.equals(m.metal)) {
                m.feed.reset(metal.isEmpty() ? 0 : 0.05, tick);
                m.feed.aim(metal.isEmpty() ? 0 : 1, tick, 5);
                m.coating.reset(0, tick);
                m.metal = metal;
            }
            boolean finished = !wire.outputSlot.isEmpty();
            boolean hasCoating = tile.active.endsWith("_final");
            double p = finished ? 1 : hasCoating && fraction < 1 ? fraction : 0;
            if (!finished && !hasCoating)
                p = 0;
            m.coating.aim(p, tick, 5);
        }
        m.sequence = tile.primalVisualSequence;
        return m;
    }

    private static ManualWorkCycle.Frame<ItemStack> manualFrame(BlockEntityBase tile, float partial) {
        return tile.getLevel() == null || tile.primalManualCycle == null ? null : tile.primalManualCycle.sample(time(tile,
                partial));
    }

    public static ItemStack manualItem(BlockEntityBase tile, float partial, ItemStack fallback) {
        ManualWorkCycle.Frame<ItemStack> frame = manualFrame(tile, partial);
        return frame == null ? fallback : frame.item();
    }

    public static float manualPressure(BlockEntityBase tile, float partial) {
        ManualWorkCycle.Frame<ItemStack> frame = manualFrame(tile, partial);
        return frame == null ? 0 : (float) ManualWorkCycle.pressure(frame.phase());
    }

    public static float rolling(BlockEntityRollingMachine tile, float partial) {
        return manualPressure(tile, partial);
    }

    private static float manualAngle(BlockEntityBase tile, float partial) {
        ManualWorkCycle.Frame<ItemStack> frame = manualFrame(tile, partial);
        return frame == null ? 0 : (float) ManualWorkCycle.degrees(frame.phase());
    }

    public static void renderParts(BlockEntityBase tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (tile.getLevel() == null || tile.getLevel() != Minecraft.getInstance().level)
            return;
        Motion m = motion(tile);
        double now = time(tile, partial);
        double p = tile instanceof BlockEntityCompressor || tile instanceof BlockEntityRollingMachine
                ? manualPressure(tile, partial) : m.movement.sample(now);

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
            pose.translate(-.5, -.5, -.5);
            if (tile instanceof BlockEntityCompressor) {
                translate("compressor/piston", tile, pose, buffers, light, overlay, 0, -2.1 * p / 16, 0);
            } else if (tile instanceof BlockEntityMacerator) {
                translate("macerator/piston", tile, pose, buffers, light, overlay, 0, -2 * p / 16, 0);
            } else if (tile instanceof BlockEntitySqueezer) {
                pose.pushPose();
                pose.translate(16.25 / 16, 8.0 / 16, -1.0 / 16);
                pose.mulPose(Axis.ZP.rotationDegrees(-manualAngle(tile, partial)));
                pose.translate(-16.25 / 16, -8.0 / 16, 1.0 / 16);
                draw("squeezer/handle", tile, pose, buffers, light, overlay);
                pose.popPose();
            } else if (tile instanceof BlockEntityRollingMachine) {
                translate("rolling/left", tile, pose, buffers, light, overlay, p / 16, 0, 0);
                translate("rolling/right", tile, pose, buffers, light, overlay, -p / 16, 0, 0);

                pose.pushPose();
                pose.translate(-5.8 / 16, 0, 0);
                pose.scale((float)(1 + p / 9.9), 1, 1);
                pose.translate(5.8 / 16, 0, 0);
                draw("rolling/left_rod", tile, pose, buffers, light, overlay);
                pose.popPose();
                pose.pushPose();
                pose.translate(21.8 / 16, 0, 0);
                pose.scale((float)(1 + p / 9.9), 1, 1);
                pose.translate(-21.8 / 16, 0, 0);
                draw("rolling/right_rod", tile, pose, buffers, light, overlay);
                pose.popPose();
            } else if (tile instanceof BlockEntityPrimalWireInsulator) {
                for (String metal : METALS)
                    if (tile.active.equals(metal) || tile.active.equals(metal + "_final")) {
                        double feed = m.feed.sample(now);
                        if (feed > 0.001) {
                            pose.pushPose();
                            pose.translate(0, 0, 4.0 / 16);
                            pose.scale(1, 1,(float) feed);
                            pose.translate(0, 0, -4.0 / 16);
                            draw("wire/" + metal, tile, pose, buffers, light, overlay);
                            pose.popPose();
                        }
                        double coat = Math.min(Math.max(0,(8 * feed - 1) / 6), m.coating.sample(now));
                        if (coat > 0.001 && tile.active.endsWith("_final")) {
                            pose.pushPose();
                            pose.translate(0, 0, 5.0 / 16);
                            pose.scale(1, 1,(float) coat);
                            pose.translate(0, 0, -5.0 / 16);
                            draw("wire/" + metal + "_coat", tile, pose, buffers, light, overlay);
                            pose.popPose();
                        }
                        break;
                    }
            }
        } finally {
            pose.popPose();
        }
    }

    private static void translate(String k, BlockEntityBase tile, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay, double x, double y, double z) {
        pose.pushPose();
        pose.translate(x, y, z);
        draw(k, tile, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void draw(String k, BlockEntityBase tile, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        BakedModel model = models.get(k);
        if (model == null)
            return;
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType
                .cutout()), tile.getBlockState(), model, 1f, 1f, 1f, light, overlay);
    }
}
