package com.denfop.api.veinsensor;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class OreSensorClientEvents {
    private OreSensorClientEvents() {
    }

    @SubscribeEvent
    public static void onGuiOverlay(RenderGuiEvent.Post event) {
        OreSensorOverlayRenderer.render(event.getPoseStack(), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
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
