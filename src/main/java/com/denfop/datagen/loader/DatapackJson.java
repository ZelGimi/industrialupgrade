package com.denfop.datagen.loader;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.Reader;
import java.util.Map;
import java.util.TreeMap;

final class DatapackJson {
    private DatapackJson() {}

    static Map<ResourceLocation, JsonElement> read(ResourceManager manager, String directory) {
        FileToIdConverter converter = FileToIdConverter.json(directory);
        Map<ResourceLocation, JsonElement> result = new TreeMap<>();
        for (var entry : converter.listMatchingResources(manager).entrySet()) {
            ResourceLocation id = converter.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement value = JsonParser.parseReader(reader);
                if (!value.isJsonObject())
                    throw new IllegalArgumentException("Expected JSON object");
                if (result.putIfAbsent(id, value) != null)
                    throw new IllegalArgumentException("Duplicate ID " + id);
            } catch (IOException | RuntimeException ex) {
                throw new IllegalArgumentException("Invalid datapack definition " + entry.getKey(), ex);
            }
        }
        if (result.isEmpty()) {
            throw new IllegalStateException("[IU/Datapack] No JSON definitions in data/<namespace>/"
                    + directory + "/; active packs: "
                    + manager.listPacks().map(pack -> pack.packId()).toList()
                    + ". Check the generated resources and the enabled datapacks.");
        }
        return result;
    }
}
