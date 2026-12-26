package com.denfop.datagen.recipe;

import com.denfop.api.crop.CropInit;
import com.denfop.api.crop.CropRegistryData;
import com.denfop.datagen.loader.SpeciesDataLoader;
import net.minecraft.data.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import com.google.gson.*;

public final class CropDefinitionProvider implements DataProvider {
    private final PackOutput output;
    public CropDefinitionProvider(PackOutput output) {
        this.output = output;
        CropInit.registerDefaultsForDataGen();
    }
    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> jobs = new ArrayList<>();
        var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "crop");
        for (JsonObject definition : CropRegistryData.dataGenDefinitions().values()) {
            String name = definition.get("name").getAsString();
            for (String field : List.of("parents", "incompatible")) {
                JsonArray refs = new JsonArray();
                for (JsonElement ref : definition.getAsJsonArray(field))
                    refs.add(SpeciesDataLoader.cropKey(ref.getAsInt()).toString());
                definition.add(field, refs);
            }
            definition.remove("id");
            jobs.add(DataProvider.saveStable(cache, definition, paths.json(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com
                    .denfop.Constants.MOD_ID, name))));
        }
        return CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new));
    }
    @Override
    public String getName() {
        return "Industrial Upgrade crop definitions";
    }
}
