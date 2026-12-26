package com.denfop.client.vein;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
public final class VeinSurveyCompassClientEvents {
    private VeinSurveyCompassClientEvents() {
    }

    @SubscribeEvent
    public static void onGuiOverlay(RenderGuiEvent.Post event) {
        VeinSurveyCompassOverlayRenderer.render(event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        VeinSurveyClientCache.clear();
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        VeinSurveyCompassOverlayRenderer.renderWorld(event);
    }
}
