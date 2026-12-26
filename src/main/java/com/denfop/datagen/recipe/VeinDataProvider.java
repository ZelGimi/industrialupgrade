package com.denfop.datagen.recipe;

import com.denfop.datagen.loader.VeinDataLoader;
import com.denfop.world.WorldBaseGen;
import net.minecraft.data.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class VeinDataProvider implements DataProvider {
    private final DataGenerator output;
    public VeinDataProvider(DataGenerator output) {
        this.output = output;
    }
    @Override
    public void run(CachedOutput cache) throws java.io.IOException {
        var definitions = WorldBaseGen.createVeinsForDataGen();

        for (var entry : definitions.entrySet()) {
            var path = output.getOutputFolder().resolve("data/" + entry.getKey().getNamespace() + "/vein/"
                    + entry.getKey().getPath() + ".json");
            DataProvider.saveStable(cache, VeinDataLoader.encodeForDataGen(entry.getValue()), path);
        }
    }
    @Override
    public String getName() {
        return "Industrial Upgrade vein definitions";
    }
}
