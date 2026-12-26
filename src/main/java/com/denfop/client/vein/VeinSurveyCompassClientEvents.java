package com.denfop.client.vein;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.FORGE)
public final class VeinSurveyCompassClientEvents {
    private VeinSurveyCompassClientEvents() {
    }

    @SubscribeEvent
    public static void onGuiOverlay(RenderGuiEvent.Post event) {
        VeinSurveyCompassOverlayRenderer.render(new VeinGuiGraphics(event.getPoseStack()));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        VeinSurveyClientCache.clear();
        VeinSurveyClientCache.clear();
    }

    @SubscribeEvent
    public static void renderWorld(RenderLevelStageEvent event) {
        VeinSurveyCompassOverlayRenderer.renderWorld(event);
    }
}
