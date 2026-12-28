package com.denfop.client.space;

import com.denfop.Constants;
import com.denfop.items.space.teleport.SpaceTeleportFxType;
import com.denfop.render.base.WorldOverlayRenderTypes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class TeleportClientEvents {
    private static final ContextKey<List<TeleportWorldRenderer.Effect>> WORLD_EFFECTS =
            new ContextKey<>(
                    Identifier.fromNamespaceAndPath(Constants.MOD_ID, "teleport_world_effects"));
    private static final Map<UUID, Observer> observers = new HashMap<>();
    private static SpaceTeleportFxType previous = SpaceTeleportFxType.NONE;
    private static SimpleSoundInstance playing;

    private TeleportClientEvents() {}

    private record Observer(SpaceTeleportFxType type, long start, long end, boolean reverse) {
        float progress(long now) {
            return (now - start) / (float) (end - start);
        }
    }

    static void observer(SpaceTeleportFxType type, String id, int ticks, boolean reverse) {
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException invalidId) {
            return;
        }
        if (type == SpaceTeleportFxType.OBSERVER_CANCEL) {
            observers.remove(uuid);
        } else {
            long now = TeleportAnimationTimeline.now();
            observers.put(
                    uuid, new Observer(type, now, now + Math.clamp(ticks, 1, 100) * 50L, reverse));
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var player = Minecraft.getInstance().player;
        var state = SpaceTeleportClientState.INSTANCE;
        long now = TeleportAnimationTimeline.now();
        observers.values().removeIf(fx -> now >= fx.end());
        if (player != null && !player.isAlive()) {
            state.timeline().clear();
        }

        state.hasFx();
        SpaceTeleportFxType next = state.getFxType();
        if (previous != next) {
            stopSound();
            if (next != SpaceTeleportFxType.NONE) {
                play(next, state.timeline().emergency());
            }
            previous = next;
        }
    }

    private static void play(SpaceTeleportFxType type, boolean emergency) {
        TeleportRenderSettings.load();
        if (!TeleportRenderSettings.sound) {
            return;
        }
        boolean tunnel = TeleportAnimationTimeline.tunnel(type);
        String path =
                TeleportAnimationTimeline.charge(type)
                        ? (emergency ? "emergency" : "charge")
                        : tunnel ? "transit" : "arrival";
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "teleport." + path);
        playing =
                new SimpleSoundInstance(
                        id,
                        SoundSource.MASTER,
                        .65f,
                        1f,
                        RandomSource.create(),
                        tunnel,
                        0,
                        SoundInstance.Attenuation.NONE,
                        0,
                        0,
                        0,
                        true);
        Minecraft.getInstance().getSoundManager().play(playing);
    }

    private static void stopSound() {
        if (playing != null) {
            Minecraft.getInstance().getSoundManager().stop(playing);
            playing = null;
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        SpaceTeleportClientState.INSTANCE.reset();
        observers.clear();
        stopSound();
        previous = SpaceTeleportFxType.NONE;
    }

    @SubscribeEvent
    public static void rendered(RenderLevelStageEvent.AfterLevel event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && !(mc.screen instanceof LevelLoadingScreen)) {
            SpaceTeleportClientState.INSTANCE.timeline().renderedWorld();
        }
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        var state = SpaceTeleportClientState.INSTANCE;
        boolean localFx = state.hasFx() && !TeleportAnimationTimeline.tunnel(state.getFxType());
        if (mc.player == null || (!localFx && observers.isEmpty())) {
            event.getRenderState().setRenderData(WORLD_EFFECTS, null);
            return;
        }

        TeleportRenderSettings.load();
        long now = TeleportAnimationTimeline.now();
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getRenderState().cameraRenderState.pos;
        List<TeleportWorldRenderer.Effect> effects = new ArrayList<>();
        for (Player player : event.getLevel().players()) {
            if (effects.size() >= 16) {
                break;
            }
            if (player.distanceToSqr(mc.player) > 4096D) {
                continue;
            }
            Vec3 offset = player.getPosition(partial).subtract(camera);
            if (player == mc.player) {
                if (localFx) {
                    effects.add(
                            new TeleportWorldRenderer.Effect(
                                    offset,
                                    TeleportAnimationTimeline.arrival(state.getFxType()),
                                    state.isFxReverse(),
                                    state.getFxProgress(),
                                    state.timeline().seconds(now),
                                    !mc.options.getCameraType().isFirstPerson()));
                }
            } else {
                Observer fx = observers.get(player.getUUID());
                if (fx != null && now < fx.end()) {
                    effects.add(
                            new TeleportWorldRenderer.Effect(
                                    offset,
                                    fx.type() == SpaceTeleportFxType.OBSERVER_ARRIVAL,
                                    fx.reverse(),
                                    fx.progress(now),
                                    (now - fx.start()) / 1000f,
                                    true));
                }
            }
        }
        event.getRenderState().setRenderData(WORLD_EFFECTS, effects);
    }

    @SubscribeEvent
    public static void submit(SubmitCustomGeometryEvent event) {
        var effects = event.getLevelRenderState().getRenderData(WORLD_EFFECTS);
        if (effects == null) {
            return;
        }
        var pose = event.getPoseStack();
        for (var effect : effects) {
            pose.pushPose();
            try {
                Vec3 offset = effect.offset();
                pose.translate(offset.x(), offset.y(), offset.z());
                event.getSubmitNodeCollector()
                        .submitCustomGeometry(
                                pose,
                                WorldOverlayRenderTypes.TRANSLUCENT_DEPTH_TRIANGLES,
                                (placement, vertices) ->
                                        TeleportWorldRenderer.render(
                                                placement.pose(), vertices, effect));
            } finally {
                pose.popPose();
            }
        }
    }

    @SubscribeEvent
    public static void screen(ScreenEvent.Render.Post event) {
        SpaceTeleportClientState state = SpaceTeleportClientState.INSTANCE;
        if (state.hasFx()) {
            SpaceTeleportClientOverlays.renderScreen(
                    event.getGuiGraphics(),
                    event.getScreen().width,
                    event.getScreen().height,
                    state);
        }
    }

    @SubscribeEvent
    public static void player(RenderPlayerEvent.Pre<?> event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !TeleportRenderSettings.modelEffects) {
            return;
        }
        if (mc.level.getEntity(event.getRenderState().id) instanceof Player player) {
            if (player == mc.player) {
                var state = SpaceTeleportClientState.INSTANCE;
                if (state.hasFx() && hideAvatar(state.getFxType(), state.getFxProgress())) {
                    event.setCanceled(true);
                }
            } else {
                long now = TeleportAnimationTimeline.now();
                Observer fx = observers.get(player.getUUID());
                if (fx != null && now < fx.end() && hideAvatar(fx.type(), fx.progress(now))) {
                    event.setCanceled(true);
                }
            }
        }
    }

    private static boolean hideAvatar(SpaceTeleportFxType type, float progress) {
        return TeleportAnimationTimeline.tunnel(type)
                || ((TeleportAnimationTimeline.charge(type)
                                || type == SpaceTeleportFxType.OBSERVER_CHARGE)
                        && progress > .88f)
                || ((TeleportAnimationTimeline.arrival(type)
                                || type == SpaceTeleportFxType.OBSERVER_ARRIVAL)
                        && progress < .15f);
    }
}
