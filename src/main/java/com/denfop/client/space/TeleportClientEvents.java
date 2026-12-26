package com.denfop.client.space;

import com.denfop.Constants;
import com.denfop.items.space.teleport.SpaceTeleportFxType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TeleportClientEvents {
    private record Observer(SpaceTeleportFxType type, long start, long end, boolean reverse) {}
    private static final Map<UUID, Observer> observers = new HashMap<>();
    private static SpaceTeleportFxType previous = SpaceTeleportFxType.NONE;
    private static SimpleSoundInstance playing;
    private static boolean resourcesActive;

    private TeleportClientEvents() {}

    public static void observer(SpaceTeleportFxType type, String id, int ticks, boolean reverse) {
        try {
            UUID uuid = UUID.fromString(id);
            long now = TeleportAnimationTimeline.now();
            if (type == SpaceTeleportFxType.OBSERVER_CANCEL) {
                observers.remove(uuid);
                return;
            }
            observers.put(uuid, new Observer(type, now, now + Math.max(1, Math.min(100, ticks)) * 50L, reverse));
        } catch (IllegalArgumentException ignored) {}
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        Minecraft mc = Minecraft.getInstance();
        SpaceTeleportClientState state = SpaceTeleportClientState.INSTANCE;
        long now = TeleportAnimationTimeline.now();
        observers.values().removeIf(fx -> now >= fx.end);
        if (mc.player != null && mc.player.getHealth() <= 0)
            state.timeline().clear();
        boolean active = state.hasFx();
        if (active) {
            TeleportRenderSettings.load();
            resourcesActive = true;
            SpaceTeleportFxType next = state.getFxType();
            if (previous != next) {
                play(next, state.timeline().emergency());
                previous = next;
            }
        } else if (resourcesActive || previous != SpaceTeleportFxType.NONE)
            release();
    }

    private static void play(SpaceTeleportFxType type, boolean emergency) {
        stopSound();
        if (!TeleportRenderSettings.sound)
            return;
        String path = TeleportAnimationTimeline.charge(type) ? (emergency ? "emergency" : "charge") : TeleportAnimationTimeline
                .tunnel(type) ? "transit" : "arrival";
        ResourceLocation id = new ResourceLocation(Constants.MOD_ID, "teleport." + path);
        playing = new SimpleSoundInstance(id, net.minecraft.sounds.SoundSource.MASTER, .65f, 1f,
                net.minecraft.util.RandomSource.create(), TeleportAnimationTimeline.tunnel(type), 0,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        Minecraft.getInstance().getSoundManager().play(playing);
    }

    private static void stopSound() {
        if (playing != null) {
            Minecraft.getInstance().getSoundManager().stop(playing);
            playing = null;
        }
    }

    static void markRendering() {
        resourcesActive = true;
    }

    private static void release() {
        stopSound();
        releaseGraphics();
        previous = SpaceTeleportFxType.NONE;
        resourcesActive = false;
    }

    static void releaseGraphics() {
        if (com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
            TeleportCinematicRenderer.close();
            TeleportPostProcessor.close();
        } else
            com.mojang.blaze3d.systems.RenderSystem.recordRenderCall(() -> {
                TeleportCinematicRenderer.close();
                TeleportPostProcessor.close();
            });
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        SpaceTeleportClientState.INSTANCE.reset();
        observers.clear();
        release();
    }

    @SubscribeEvent
    public static void rendered(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && mc.level != null && mc.player != null
                && !(mc.screen instanceof ReceivingLevelScreen)) {
            SpaceTeleportClientState.INSTANCE.timeline().renderedWorld();
        }
    }

    @SubscribeEvent
    public static void renderObservers(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES)
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null)
            return;
        SpaceTeleportClientState state = SpaceTeleportClientState.INSTANCE;
        if (observers.isEmpty() && !state.hasFx())
            return;
        long now = TeleportAnimationTimeline.now();
        java.util.List<TeleportWorldRenderer.Effect> effects = new java.util.ArrayList<>();
        for (net.minecraft.world.entity.player.Player p : mc.level.players()) {
            if (effects.size() >= 16)
                break;
            if (p.distanceToSqr(mc.player) > 4096D)
                continue;
            if (p == mc.player) {
                if (state.hasFx() && !TeleportAnimationTimeline.tunnel(state.getFxType()))
                    effects.add(new TeleportWorldRenderer.Effect(p, TeleportAnimationTimeline.arrival(state.getFxType()),
                            state.isFxReverse(), state.getFxProgress(), state.timeline().seconds(now)));
            } else {
                Observer fx = observers.get(p.getUUID());
                if (fx == null || now >= fx.end)
                    continue;
                effects.add(new TeleportWorldRenderer.Effect(p, fx.type == SpaceTeleportFxType.OBSERVER_ARRIVAL,
                        fx.reverse,(now - fx.start) / (float)(fx.end - fx.start),(now - fx.start) / 1000f));
            }
        }
        TeleportWorldRenderer.render(event.getPoseStack(), event.getCamera().getPosition(), effects, event.getPartialTick());
    }

    @SubscribeEvent
    public static void screen(ScreenEvent.Render.Post event) {
        SpaceTeleportClientState state = SpaceTeleportClientState.INSTANCE;
        if (state.hasFx())
            SpaceTeleportClientOverlays.renderScreen(event.getGuiGraphics(), event.getScreen().width, event.getScreen()
                    .height, state);
    }

    @SubscribeEvent
    public static void player(RenderPlayerEvent.Pre event) {
        TeleportRenderSettings.load();
        if (!TeleportRenderSettings.modelEffects)
            return;
        Minecraft mc = Minecraft.getInstance();
        long now = TeleportAnimationTimeline.now();
        if (mc.player != null && event.getEntity().getUUID().equals(mc.player.getUUID())) {
            SpaceTeleportClientState s = SpaceTeleportClientState.INSTANCE;
            if (s.hasFx() && ((TeleportAnimationTimeline.charge(s.getFxType()) && s.getFxProgress() > .88f)
                    || TeleportAnimationTimeline.tunnel(s.getFxType()) || (TeleportAnimationTimeline.arrival(s.getFxType())
                    && s.getFxProgress() < .15f)))
                event.setCanceled(true);
            return;
        }
        Observer fx = observers.get(event.getEntity().getUUID());
        if (fx == null || now >= fx.end)
            return;
        float p = (now - fx.start) / (float)(fx.end - fx.start);
        if ((fx.type == SpaceTeleportFxType.OBSERVER_CHARGE && p > .88f) || (fx.type == SpaceTeleportFxType.OBSERVER_ARRIVAL
                && p < .15f))
            event.setCanceled(true);
    }
}
