package com.denfop.api.space.dimension.worldgen.feature.asteroid;

import com.denfop.IUCore;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import java.util.Map;

@EventBusSubscriber(modid = IUCore.MODID)
public final class AsteroidOreReloadListener {

    private static final Codec<JsonElement> JSON = Codec.PASSTHROUGH.xmap(
            value -> value.convert(JsonOps.INSTANCE).getValue(),
            value -> new Dynamic<>(JsonOps.INSTANCE, value)
    );

    private AsteroidOreReloadListener() {
    }

    @SubscribeEvent
    public static void onReloadListener(final AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(IUCore.MODID, "asteroid_ores"), new Loader());
    }

    private static final class Loader extends SimpleJsonResourceReloadListener<JsonElement> {

        private Loader() {
            super(JSON, FileToIdConverter.json("iu_space/asteroid_ores"));
        }

        @Override
        protected void apply(final Map<Identifier, JsonElement> jsonMap, final ResourceManager manager, final ProfilerFiller profiler) {
            AsteroidOreRegistry.applyReload(jsonMap);
        }
    }
}
