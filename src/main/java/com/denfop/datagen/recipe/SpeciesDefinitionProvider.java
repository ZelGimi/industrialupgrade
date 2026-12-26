package com.denfop.datagen.recipe;

import com.denfop.Constants;
import com.denfop.api.bee.Bee;
import com.denfop.api.bee.BeeNetwork;
import com.denfop.api.crop.CropBase;
import com.denfop.api.crop.CropInit;
import com.denfop.api.crop.CropNetwork;
import com.denfop.api.crop.ICrop;
import com.denfop.api.crop.LegacySpeciesIds;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class SpeciesDefinitionProvider implements DataProvider {

    private final PackOutput output;

    public SpeciesDefinitionProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        var cropPaths = output.createPathProvider(PackOutput.Target.DATA_PACK, "crop");
        var beePaths = output.createPathProvider(PackOutput.Target.DATA_PACK, "bee");
        var crops = CropNetwork.instance.getCropMap();
        var bees = BeeNetwork.instance.getBeeMap();
        var jobs = new ArrayList<CompletableFuture<?>>();

        for (int id = 0; id < LegacySpeciesIds.cropCount(); id++) {
            Identifier key = LegacySpeciesIds.cropKey(id);
            if (!(crops.get(id) instanceof CropBase crop) || !key.getPath().equals(crop.getName())) {
                throw new IllegalStateException("Expected crop " + key + " at legacy ID " + id);
            }
            jobs.add(DataProvider.saveStable(cache, cropDefinition(crop), cropPaths.json(key)));
        }
        for (int id = 1; id <= LegacySpeciesIds.beeCount(); id++) {
            Identifier key = LegacySpeciesIds.beeKey(id);
            Bee bee = bees.get(id);
            if (bee == null || !key.getPath().equals(bee.getName())) {
                throw new IllegalStateException("Expected bee " + key + " at legacy ID " + id);
            }
            jobs.add(DataProvider.saveStable(cache, beeDefinition(bee), beePaths.json(key)));
        }
        return CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new));
    }

    private static JsonObject cropDefinition(CropBase crop) {
        var definition = new JsonObject();
        definition.addProperty("name", crop.getName());
        definition.addProperty("soil", crop.getSoil().name().toLowerCase(Locale.ROOT));
        definition.addProperty("yield", crop.getYield());
        definition.addProperty("weather_resistance", crop.getDefaultWeatherResistance());
        definition.addProperty("water_requirement", crop.getDefaultWaterRequirement());
        definition.addProperty("growth_speed", crop.getGrowthSpeed());
        definition.addProperty("pest_resistance", crop.getDefaultPestResistance());
        definition.addProperty("stage_count", crop.getMaxStage() + 1);
        definition.addProperty("seed_count", crop.getSizeSeed());
        definition.addProperty("texture_base", crop.getTexture().toString());
        definition.addProperty("combine", crop.isCombine());
        definition.add("parents", cropReferences(crop.getCropCombine()));
        definition.addProperty("chance", crop.getChance());
        definition.addProperty("bee_combine", crop.isBeeCombine());
        definition.addProperty("growth_ticks", crop.getMaxTick());
        definition.addProperty("weed_chance", crop.getChanceWeed());
        definition.addProperty("sun", crop.isSun());
        definition.addProperty("night", crop.isNight());
        definition.addProperty("light", crop.getDefaultLightLevel());
        definition.add("incompatible", cropReferences(crop.getIncompatibleCrops()));
        definition.addProperty("render", crop.getRender());
        definition.addProperty("ignore_soil", crop.isIgnoreSoil());
        var drops = new JsonArray();
        for (ItemStack stack : crop.getDrops()) {
            var drop = new JsonObject();
            drop.addProperty("item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            drop.addProperty("count", stack.getCount());
            drops.add(drop);
        }
        definition.add("drops", drops);

        var stages = new JsonArray();
        for (int i = 0; i <= crop.getMaxStage(); i++) {
            stages.add(cropStage(crop, i));
        }
        definition.add("stages", stages);

        definition.add("biome_groups", switch (crop.getName()) {
            case "weed_seed" -> strings("biome", "biome_i", "biome_ii", "biome_iii", "biome_iv");
            case "hops" -> strings("biome", "biome_i", "biome_iii");
            case "nether_wart", "terra_wart" -> strings("biome", "biome_i", "biome_ii");
            default -> strings("biome");
        });
        var plantingItems = new JsonArray();
        CropInit.defaultPlantingItems().entrySet().stream()
                .filter(entry -> entry.getValue().getId() == crop.getId())
                .map(entry -> BuiltInRegistries.ITEM.getKey(entry.getKey()).toString())
                .sorted()
                .forEach(plantingItems::add);
        definition.add("planting_items", plantingItems);
        return definition;
    }

    private static JsonObject cropStage(CropBase crop, int index) {
        var stage = new JsonObject();
        String path = "/assets/" + Constants.MOD_ID + "/models/block/crops/" + crop.getName() + "_" + index + ".json";
        try (var stream = SpeciesDefinitionProvider.class.getResourceAsStream(path)) {
            if (stream != null) {
                var model = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                String parent = model.get("parent").getAsString();
                stage.addProperty("model", Integer.parseInt(parent.substring(parent.lastIndexOf('_') + 1)));
                var textures = model.getAsJsonObject("textures");
                stage.addProperty("texture", textures.get("texture").getAsString());
                if (textures.has("texture1")) {
                    stage.addProperty("top_texture", textures.get("texture1").getAsString());
                }
                return stage;
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read crop model " + path, e);
        }
        int model = crop.getRender() == 0 ? 0 : (crop.getRender() >= 3 && index == crop.getMaxStage() ? 2 : 1);
        stage.addProperty("model", model);
        stage.addProperty("texture", crop.getTexture(index).toString());
        if (model == 2) {
            stage.addProperty("top_texture", crop.getTextureTop(index).toString());
        }
        return stage;
    }

    private static JsonObject beeDefinition(Bee bee) {
        var definition = new JsonObject();
        String name = bee.getName();
        definition.addProperty("name", name);
        definition.addProperty("item_texture", Constants.MOD_ID + ":item/" + name + "_bee");
        definition.addProperty("max_swarm", bee.getMaxSwarm());
        definition.addProperty("birth_ticks", bee.getTickBirthRate());
        definition.addProperty("lifecycle_ticks", bee.getTickLifecycles());
        var territory = bee.getSizeTerritory();
        var bounds = new JsonArray();
        for (double bound : new double[]{territory.minX, territory.minY, territory.minZ, territory.maxX, territory.maxY, territory.maxZ}) {
            bounds.add(bound);
        }
        definition.add("territory", bounds);
        definition.addProperty("offspring", bee.getOffspring());
        definition.addProperty("chance", bee.getChance());
        definition.addProperty("sun", bee.isSun());
        definition.addProperty("night", bee.isNight());
        definition.addProperty("flower", LegacySpeciesIds.cropKey(bee.getCropFlower().getId()).toString());
        definition.addProperty("weather_resistance", bee.getWeatherResistance());
        definition.addProperty("mortality_rate", bee.getMaxMortalityRate());
        var enemies = new JsonArray();
        bee.getUnCompatibleBees().forEach(other -> enemies.add(LegacySpeciesIds.beeKey(other.getId()).toString()));
        definition.add("incompatible", enemies);
        definition.add("biome_groups", switch (name) {
            case "winter" -> strings("biome_iv");
            case "forest" -> strings("biome");
            case "plains" -> strings("biome", "biome_iii");
            case "tropical", "swamp" -> strings("biome_i");
            default -> throw new IllegalArgumentException("Unknown built-in bee " + name);
        });
        definition.add("biomes", new JsonArray());
        return definition;
    }

    private static JsonArray cropReferences(List<ICrop> crops) {
        var refs = new JsonArray();
        crops.forEach(crop -> refs.add(LegacySpeciesIds.cropKey(crop.getId()).toString()));
        return refs;
    }

    private static JsonArray strings(String... entries) {
        var array = new JsonArray();
        for (String entry : entries) {
            array.add(entry);
        }
        return array;
    }

    @Override
    public String getName() {
        return "Industrial Upgrade crop and bee definitions";
    }
}
