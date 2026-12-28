package com.denfop.client.space;

import com.denfop.Constants;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class SpaceTeleportClientCameraEffects {

    private SpaceTeleportClientCameraEffects() {}

    @SubscribeEvent
    public static void onComputeFov(final ViewportEvent.ComputeFov event) {
        SpaceTeleportClientState s = SpaceTeleportClientState.INSTANCE;
        if (!s.hasFx()) return;
        TeleportRenderSettings.load();
        if (!TeleportRenderSettings.motion) return;
        float p = TeleportAnimationTimeline.smooth(s.getFxProgress());
        float boost =
                TeleportAnimationTimeline.charge(s.getFxType())
                        ? 10 * p
                        : TeleportAnimationTimeline.tunnel(s.getFxType())
                                ? 10 + 16 * p
                                : 26 * (1 - p);
        event.setFOV(event.getFOV() + boost);
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(final ViewportEvent.ComputeCameraAngles event) {
        SpaceTeleportClientState s = SpaceTeleportClientState.INSTANCE;
        if (!s.hasFx() || !TeleportRenderSettings.motion) return;
        float t = s.timeline().seconds(TeleportAnimationTimeline.now());
        float a =
                s.timeline().intensity(TeleportAnimationTimeline.now())
                        * (s.timeline().emergency() ? 1.25f : .75f);
        event.setYaw(event.getYaw() + (float) Math.sin(t * 5.1) * a * .25f);
        event.setPitch(event.getPitch() + (float) Math.sin(t * 6.7) * a * .2f);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 2.8) * a * (s.isFxReverse() ? -1 : 1));
    }
}
