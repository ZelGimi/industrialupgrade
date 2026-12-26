package com.denfop.render.oilquarry;

import com.denfop.IUItem;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.base.BlockEntityQuarryVein;
import com.denfop.blockentity.mechanism.BlockEntityOilPump;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import java.util.*;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class MachineryRenderer implements BlockEntityRenderer<BlockEntityBase> {
    private static final String[] DRILL_PARTS = {"drive", "spindle", "middle", "tip", "rest"};
    private static final String[] PUMP_PARTS = {"beam", "rods", "crank", "cables", "polished", "fan", "rest"};
    private static final Map<String, ModelResourceLocation> KEYS = new LinkedHashMap<>();
    private static volatile Map<String, BakedModel> models = Map.of();
    private static final Map<BlockEntityBase, Entry> STATES = new WeakHashMap<>();
    private static final MechanicalAnimationState.Quality QUALITY = readQuality();
    private static long ticks;
    private static Frustum frameFrustum;

    private static final class Entry {
        final MechanicalAnimationState motion;
        long seen;

        Entry(BlockEntityBase tile) {
            motion = new MechanicalAnimationState(tile.getBlockPos().asLong());
        }
    }
    static {
        for (int tier = 1; tier <= 4; tier++)
            for (String part : DRILL_PARTS)
                add("drill_" + tier + "/" + part);
        for (String part : PUMP_PARTS)
            add("pump/" + part);
    }

    private static void add(String path) {
        KEYS.put(path, ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("industrialupgrade",
                "block/animation/machinery/" + path)));
    }

    public MachineryRenderer(BlockEntityRendererProvider.Context context) {}

    private static MechanicalAnimationState.Quality readQuality() {
        try {
            return MechanicalAnimationState.Quality.valueOf(System.getProperty("industrialupgrade.mechanicalAnimation",
                    "HIGH").toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException ex) {
            return MechanicalAnimationState.Quality.HIGH;
        }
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
        event.registerBlockEntityRenderer(com.denfop.blocks.mechanism.BlockPetrolQuarryEntity.petrol_quarry.getBlockType(),
                MachineryRenderer::new);
    }

    @EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
    public static final class Ticks {
        @SubscribeEvent
        public static void onRenderStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS)
                frameFrustum = event.getFrustum();
            else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL)
                frameFrustum = null;
        }

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                STATES.clear();
                frameFrustum = null;
                return;
            }
            if (mc.isPaused())
                return;
            ticks++;
            Iterator<Map.Entry<BlockEntityBase, Entry>> it = STATES.entrySet().iterator();
            while (it.hasNext()) {
                var item = it.next();
                BlockEntityBase tile = item.getKey();
                Entry entry = item.getValue();
                if (tile == null || tile.isRemoved() || tile.getLevel() != mc.level || ticks - entry.seen > 200) {
                    it.remove();
                    continue;
                }
                advance(tile, entry.motion);
                if (ticks - entry.seen < 5 && tile.getFacing().getAxis().isHorizontal() && tile instanceof BlockEntityQuarryVein drill
                        && drill.isSurveyWorking()
                        && entry.motion.extension(1) > .5 && mc.player != null
                        && QUALITY.ordinal() >= MechanicalAnimationState.Quality.HIGH.ordinal()
                        && ticks % (QUALITY == MechanicalAnimationState.Quality.ULTRA ? 2 : 4) == 0
                        && mc.player.distanceToSqr(tile.getBlockPos().getX() + .5, tile.getBlockPos().getY()
                        + .5, tile.getBlockPos().getZ() + .5) < 256) {
                    BlockPos p = tile.getBlockPos();
                    BlockState ground = mc.level.getBlockState(p.below());
                    if (!ground.isAir()) {
                        double a = (ticks * 2.399963 + p.asLong() % 19);
                        mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), p.getX()
                                + .5 + Math.cos(a) * .07, p.getY() + .07, p.getZ() + .5 + Math.sin(a) * .07,
                                Math.cos(a) * .08, .08, Math.sin(a) * .08);
                    }
                }
            }
        }
    }

    private static void advance(BlockEntityBase tile, MechanicalAnimationState state) {
        if (tile instanceof BlockEntityQuarryVein drill)
            state.tick(drill.isSurveyWorking(), drill.isAreaScanCompleted() || drill.progress >= 1200, true,
                    drill.levelMech, drill.progress / 1200.0);
        else if (tile instanceof BlockEntityOilPump pump)
            state.tick(pump.getActive(), false, false, pump.levelMech, 0);
    }

    private static Entry state(BlockEntityBase tile) {
        Entry e = STATES.get(tile);
        if (e == null) {
            e = new Entry(tile);
            advance(tile, e.motion);
            STATES.put(tile, e);
        }
        e.seen = ticks;
        return e;
    }

    public static double distanceSquared(BlockEntityBase tile) {
        Vec3 pos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        BlockPos p = tile.getBlockPos();
        return pos.distanceToSqr(p.getX() + .5, p.getY() + .5, p.getZ() + .5);
    }

    public static int viewDistance() {
        int chunks = Minecraft.getInstance().options.renderDistance().get();
        return Math.max(128,(int) Math.ceil((chunks + 2) * 16 * Math.sqrt(2)) + 64);
    }

    public static boolean visible(BlockEntityBase tile) {
        return frameFrustum == null || frameFrustum.isVisible(bounds(tile));
    }

    @Override
    public boolean shouldRenderOffScreen(BlockEntityBase tile) {
        return true;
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
    public void render(BlockEntityBase tile, float partial, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        renderMachine(tile, partial, pose, buffers, light, overlay);
    }

    public static void renderMachine(BlockEntityBase tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (tile.getLevel() == null || tile.getLevel() != Minecraft.getInstance().level || !visible(tile))
            return;
        Entry e = state(tile);
        double distance = distanceSquared(tile);
        int animatedDistance = switch (QUALITY) {
            case LOW -> 24;
            case MEDIUM -> 40;
            case HIGH -> 64;
            case ULTRA -> 96;
        };
        pose.pushPose();
        try {
            float yaw = switch (tile.getFacing()) {
                case EAST -> -90;
                case SOUTH -> 180;
                case WEST -> 90;
                default -> 0;
            };
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            if (tile.getFacing() == Direction.UP)
                pose.mulPose(Axis.XP.rotationDegrees(90));
            else if (tile.getFacing() == Direction.DOWN)
                pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.translate(-.5, -.5, -.5);
            if (tile instanceof BlockEntityQuarryVein drill) {
                String key = "drill_" + Math.max(1, Math.min(4, drill.levelMech)) + "/";
                if (distance > animatedDistance * animatedDistance)
                    draw(key + "rest", tile, pose, buffers, light, overlay);
                else {
                    drill(tile, key, e.motion, partial, pose, buffers, light, overlay, distance);
                }
            } else if (tile instanceof BlockEntityOilPump) {
                if (distance > animatedDistance * animatedDistance)
                    draw("pump/rest", tile, pose, buffers, light, overlay);
                else {
                    pump(tile, e.motion, partial, pose, buffers, light, overlay, distance);
                }
            }
        } finally {
            pose.popPose();
        }
    }

    private static void drill(BlockEntityBase tile, String key, MechanicalAnimationState s, float partial,
            PoseStack pose, MultiBufferSource buffers, int light, int overlay, double dist) {
        double angle = s.angle(partial), ext = s.extension(partial),
                lift = 1 - ext;
        boolean detail = QUALITY.ordinal() >= 2 && dist < 256;
        pose.pushPose();
        if (detail && s.velocity() > 0)
            pose.translate(Math.sin(Math.toRadians(angle * 3)) * .002, 0, Math.cos(Math.toRadians(angle * 3)) * .002);
        draw(key + "drive", tile, pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pivot(pose, 8, 0, 8, 0, angle, 0);
        draw(key + "spindle", tile, pose, buffers, light, overlay);
        pose.pushPose();
        pose.translate(0, lift * .75 / 16, 0);
        draw(key + "middle", tile, pose, buffers, light, overlay);
        pose.popPose();
        pose.translate(0, lift * 1.5 / 16, 0);
        draw(key + "tip", tile, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void pump(BlockEntityBase tile, MechanicalAnimationState state, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay, double dist) {
        double angle = state.angle(partial);
        var p = MechanicalAnimationState.PumpJackKinematics.solve(angle);
        pose.pushPose();
        pivot(pose, 8, 26, 8, p.beamAngle(), 0, 0);
        draw("pump/beam", tile, pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pose.translate(0, p.crankY() / 16, p.crankZ() / 16);
        pose.mulPose(Axis.XP.rotationDegrees((float) p.rodAngle()));
        pose.translate(0, -10.5 / 16, -19.025 / 16);
        draw("pump/rods", tile, pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pivot(pose, 8, 10.5, 19.025, angle, 0, 0);
        draw("pump/crank", tile, pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pose.translate(0, 3.5 / 16, 0);
        pose.scale(1,(float) Math.max(.05,(p.cableTopY() - 3.5) / 16), 1);
        pose.translate(0, -3.5 / 16, 0);
        draw("pump/cables", tile, pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pose.scale(1,(float) Math.max(.2,(5 + p.cableTopY() - 19.5) / 5), 1);
        draw("pump/polished", tile, pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pivot(pose, 8, 8, 21.3, 0, 0, QUALITY == MechanicalAnimationState.Quality.LOW || dist > 1024 ? 0 : angle * 8);
        draw("pump/fan", tile, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void pivot(PoseStack pose, double x, double y, double z, double rx, double ry, double rz) {
        pose.translate(x / 16, y / 16, z / 16);
        if (rx != 0)
            pose.mulPose(Axis.XP.rotationDegrees((float) rx));
        if (ry != 0)
            pose.mulPose(Axis.YP.rotationDegrees((float) ry));
        if (rz != 0)
            pose.mulPose(Axis.ZP.rotationDegrees((float) rz));
        pose.translate(-x / 16, -y / 16, -z / 16);
    }

    private static void draw(String key, BlockEntityBase tile, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        BakedModel model = models.get(key);
        if (model == null)
            return;
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType
                .cutout()), tile.getBlockState(), model, 1f, 1f, 1f, light, overlay);
    }

    public static AABB bounds(BlockEntityBase tile) {
        BlockPos p = tile.getBlockPos();
        return new AABB(p.getX() - 2, p.getY() - 2, p.getZ() - 2, p.getX() + 3, p.getY() + 3, p.getZ() + 3);
    }
}
