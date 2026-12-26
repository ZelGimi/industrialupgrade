package com.denfop.datagen.loader;

import com.denfop.Constants;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class OreConfigLoader extends SimpleJsonResourceReloadListener<CustomOreConfig> {
    public static final Map<Identifier, CustomOreConfig> ORES = new HashMap<>();
    public static Logger LOGGER = LogUtils.getLogger();

    public OreConfigLoader() {
        super(CustomOreConfig.CODEC, FileToIdConverter.json("orespawn"));
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "orespawn"), new OreConfigLoader());
    }

    @Override
    protected void apply(Map<Identifier, CustomOreConfig> configs, ResourceManager resources, ProfilerFiller profiler) {
        ORES.clear();
        ORES.putAll(configs);
        LOGGER.info("Loaded {} Industrial Upgrade ore configs", ORES.size());
    }
}
