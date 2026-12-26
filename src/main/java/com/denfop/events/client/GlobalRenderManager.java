package com.denfop.events.client;

import com.denfop.mixin.access.LevelRendererAccessor;
import com.denfop.render.rocketpad.RocketLaunchHigh;
import com.denfop.Constants;
import com.denfop.blockentity.mechanism.multiblocks.base.BlockEntityMultiBlockBase.PreviewItem;
import net.minecraft.client.renderer.texture.OverlayTexture;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import java.util.function.BiConsumer;
import com.denfop.screen.ScreenMain;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class GlobalRenderManager {

    private static final Map<
                    ResourceKey<Level>, Map<BlockPos, Function<RenderLevelStageEvent, Void>>>
            globalRenders = new ConcurrentHashMap<>();

    private static final Map<
                    ResourceKey<Level>, Map<BlockPos, BiConsumer<PoseStack, List<PreviewItem>>>>
            featureRenders = new ConcurrentHashMap<>();
    private static final ContextKey<List<PreviewItem>> FEATURE_STATE =
            new ContextKey<>(
                    Identifier.fromNamespaceAndPath(Constants.MOD_ID, "multiblock_preview_items"));

    public static void addFeatureRender(
            Level world, BlockPos pos, BiConsumer<PoseStack, List<PreviewItem>> render) {
        if (world != null && world.isClientSide() && pos != null && render != null) {
            featureRenders
                    .computeIfAbsent(world.dimension(), key -> new ConcurrentHashMap<>())
                    .putIfAbsent(pos.immutable(), render);
        }
    }

    @SubscribeEvent
    public void extractFeatures(ExtractLevelRenderStateEvent event) {
        RocketLaunchHigh.extract(event);
        var renders = featureRenders.get(event.getLevel().dimension());
        if (renders == null || renders.isEmpty()) {
            event.getRenderState().setRenderData(FEATURE_STATE, null);
            return;
        }
        List<PreviewItem> commands = new ArrayList<>();
        Vec3 camera = event.getRenderState().cameraRenderState.pos;
        for (var render : new ArrayList<>(renders.values())) {
            PoseStack pose = new PoseStack();
            pose.translate(-camera.x, -camera.y, -camera.z);
            render.accept(pose, commands);
        }
        event.getRenderState().setRenderData(FEATURE_STATE, commands);
    }

    @SubscribeEvent
    public void submitFeatures(SubmitCustomGeometryEvent event) {
        RocketLaunchHigh.submit(event);
        List<PreviewItem> commands = event.getLevelRenderState().getRenderData(FEATURE_STATE);
        if (commands == null) return;
        PoseStack pose = event.getPoseStack();
        for (PreviewItem item : commands) {
            pose.pushPose();
            try {
                pose.mulPose(item.transform());
                item.model()
                        .submit(
                                pose,
                                event.getSubmitNodeCollector(),
                                item.light(),
                                OverlayTexture.NO_OVERLAY,
                                0);
            } finally {
                pose.popPose();
            }
        }
    }

    public static long tick = 0;

    public GlobalRenderManager() {
        NeoForge.EVENT_BUS.register(this);
    }

    public static void addRender(
            Level world, BlockPos pos, Function<RenderLevelStageEvent, Void> globalRender) {
        if (world == null || pos == null || globalRender == null) {
            return;
        }

        if (!world.isClientSide()) {
            return;
        }

        globalRenders
                .computeIfAbsent(world.dimension(), key -> new ConcurrentHashMap<>())
                .putIfAbsent(pos.immutable(), globalRender);
    }

    public static void removeRender(Level world, BlockPos pos) {
        if (world == null || pos == null) {
            return;
        }

        ResourceKey<Level> dimension = world.dimension();

        featureRenders.computeIfPresent(
                dimension,
                (key, renders) -> {
                    renders.remove(pos);
                    return renders.isEmpty() ? null : renders;
                });
        globalRenders.computeIfPresent(
                dimension,
                (key, renders) -> {
                    renders.remove(pos);
                    return renders.isEmpty() ? null : renders;
                });
    }

    public static void clearAllRenders() {
        RocketLaunchHigh.clear();
        globalRenders.clear();
        featureRenders.clear();
        tick = 0;
    }

    public static void clearDimensionRenders(Level level) {
        RocketLaunchHigh.clear(level);
        if (level == null) {
            return;
        }

        globalRenders.remove(level.dimension());
        featureRenders.remove(level.dimension());

        if (globalRenders.isEmpty() && featureRenders.isEmpty()) {
            tick = 0;
        }
    }

    @SubscribeEvent
    public void onWorldUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof Level level)) {
            return;
        }

        if (!level.isClientSide()) {
            return;
        }

        clearDimensionRenders(level);
    }

    @SubscribeEvent
    public void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clearAllRenders();
    }

    @SubscribeEvent
    public void onClientLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        clearAllRenders();
    }

    @SubscribeEvent
    public void onWorldTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide()) {
            return;
        }

        long gameTime = event.getEntity().level().getGameTime();

        if (tick == gameTime) {
            return;
        }

        tick = gameTime;
        RocketLaunchHigh.tick(Minecraft.getInstance().level);

        Screen guiScreen = Minecraft.getInstance().screen;

        if (guiScreen instanceof ScreenMain<?> screenMain) {
            int ticks = 4;

            while (ticks > 0) {
                screenMain.updateTickInterface();
                ticks--;
            }

            screenMain.updateTick();
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;

        if (player == null || mc.level == null) {
            return;
        }

        Map<BlockPos, Function<RenderLevelStageEvent, Void>> renders =
                globalRenders.get(mc.level.dimension());

        if (renders == null || renders.isEmpty()) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;

        poseStack.pushPose();

        try {
            poseStack.translate(-camera.x, -camera.y, -camera.z);

            for (Function<RenderLevelStageEvent, Void> function :
                    new ArrayList<>(renders.values())) {
                if (function != null) {
                    function.apply(event);
                }
            }

            ((LevelRendererAccessor) event.getLevelRenderer())
                    .getRenderBuffers()
                    .bufferSource()
                    .endBatch();

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            poseStack.popPose();
        }
    }
}
