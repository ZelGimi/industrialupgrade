package com.denfop.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.Util;

import java.util.List;
import java.util.stream.Stream;

public final class DatagenComponentBootstrap {

    private DatagenComponentBootstrap() {}

    public static void bindDefaults() {


        try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA,
                List.of(ServerPacksSource.createVanillaPackSource()))) {
            var layers = RegistryLayer.createRegistryAccess();
            var tags = TagLoader.loadTagsForExistingRegistries(resources, layers.getLayer(RegistryLayer.STATIC));
            var staticLookups = TagLoader.buildUpdatedLookups(layers.getAccessForLoading(RegistryLayer.WORLDGEN), tags);
            var vanilla = RegistryDataLoader.load(resources, staticLookups, RegistryDataLoader.WORLDGEN_REGISTRIES,
                    Util.backgroundExecutor()).join();
            var lookups = HolderLookup.Provider.create(Stream.concat(staticLookups.stream(), vanilla.listRegistries()));
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(lookups)
                    .forEach(DataComponentInitializers.PendingComponents::apply);
        }
    }
}
