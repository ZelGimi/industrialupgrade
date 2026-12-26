package com.denfop.client;

import com.denfop.Constants;
import com.denfop.datagen.loader.SpeciesDataLoader;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class SpeciesClientLifecycle {

    private SpeciesClientLifecycle() {}

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        SpeciesDataLoader.disconnectClient();
    }
}
