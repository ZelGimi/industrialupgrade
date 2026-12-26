package com.denfop.api.veinsensor;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
public final class OreSensorClientEvents {
    private OreSensorClientEvents() {
    }

    @SubscribeEvent
    public static void onGuiOverlay(RenderGuiEvent.Post event) {
        OreSensorOverlayRenderer.render(event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        OreSensorOverlayRenderer.clear();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        OreSensorOverlayRenderer.renderWorld(event);
    }
}
