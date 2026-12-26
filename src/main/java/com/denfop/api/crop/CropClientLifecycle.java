package com.denfop.api.crop;

import com.denfop.Constants;
import com.denfop.render.crop.CropModelCache;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
public final class CropClientLifecycle {
    private CropClientLifecycle() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        CropModelCache.clientTick();
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        var level = Minecraft.getInstance().level;
        if (level != null && !CropRegistryData.hasServer())
            CropInit.refreshBiomes(level.registryAccess().registryOrThrow(Registries.BIOME));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        com.denfop.datagen.loader.SpeciesDataLoader.disconnectClient();
    }
}
