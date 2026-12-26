package com.denfop.datagen.recipe;

import com.denfop.datagen.loader.VeinDataLoader;
import com.denfop.world.WorldBaseGen;
import net.minecraft.data.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class VeinDataProvider implements DataProvider {
    private final PackOutput output;
    public VeinDataProvider(PackOutput output) {
        this.output = output;
    }
    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        var definitions = WorldBaseGen.createVeinsForDataGen();
        List<CompletableFuture<?>> futures = new ArrayList<>();
        var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "vein");
        for (var entry : definitions.entrySet()) {
            var path = paths.json(entry.getKey());
            futures.add(DataProvider.saveStable(cache, VeinDataLoader.encodeForDataGen(entry.getValue()), path));
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }
    @Override
    public String getName() {
        return "Industrial Upgrade vein definitions";
    }
}
