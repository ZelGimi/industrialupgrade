package com.denfop.datagen.recipe;

import com.denfop.world.WorldBaseGen;
import com.denfop.world.vein.VeinDefinition;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;

public final class VeinDataProvider implements DataProvider {

    private final PackOutput output;

    public VeinDataProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "vein");
        var writes = WorldBaseGen.builtinVeins().entrySet().stream()
                .map(entry -> DataProvider.saveStable(cache, VeinDefinition.encode(entry.getValue()), paths.json(entry.getKey())))
                .toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(writes);
    }

    @Override
    public String getName() {
        return "Industrial Upgrade vein definitions";
    }
}
