package com.denfop.datagen.recipe;

import com.denfop.api.crop.CropRegistryData;
import com.denfop.datagen.loader.SpeciesDataLoader;
import net.minecraft.data.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import com.google.gson.*;

public final class CropDefinitionProvider implements DataProvider {
    private final DataGenerator output;
    public CropDefinitionProvider(DataGenerator output) {
        this.output = output;
    }
    @Override
    public void run(CachedOutput cache) throws java.io.IOException {
        for (JsonObject definition : CropRegistryData.dataGenDefinitions().values()) {
            String name = definition.get("name").getAsString();
            for (String field : List.of("parents", "incompatible")) {
                JsonArray refs = new JsonArray();
                for (JsonElement ref : definition.getAsJsonArray(field))
                    refs.add(SpeciesDataLoader.cropKey(ref.getAsInt()).toString());
                definition.add(field, refs);
            }
            definition.remove("id");
            DataProvider.saveStable(cache, definition, output.getOutputFolder().resolve("data/industrialupgrade/crop/"
                    + name + ".json"));
        }
    }
    @Override
    public String getName() {
        return "Industrial Upgrade crop definitions";
    }
}
