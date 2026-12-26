package com.denfop.api.crop;

import com.denfop.IUCore;
import com.denfop.api.crop.genetics.GeneticTraits;
import com.denfop.api.crop.genetics.Genome;
import com.google.gson.*;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public final class CropRegistryData {
    private static volatile Map<Integer, JsonObject> active = Map.of();
    private static volatile Map<String, StageVisual> stageVisuals = Map.of();
    private static volatile long revision;
    private static long biomeRevision = -1;
    private static int biomeSignature;
    private static Map<Integer, ICrop> originalCrops;
    private static Map<Item, ICrop> originalPlanting;

    private CropRegistryData() {}

    public record StageVisual(int model, Identifier texture, Identifier topTexture) {}

    public static Map<String, StageVisual> stageVisuals() {
        return stageVisuals;
    }

    public static boolean isInstalled() {
        return !active.isEmpty();
    }

    public static synchronized void restoreDefaults() {
        if (originalCrops == null) {
            return;
        }
        CropNetwork.instance.cropMap = originalCrops;
        CropInit.bindBuiltins(originalCrops);
        IUCore.cropMap = originalPlanting;
        originalCrops = null;
        originalPlanting = null;
        active = Map.of();
        stageVisuals = Map.of();
        revision++;
        biomeRevision = -1;
        CropInit.resetSpeciesBiomes();
    }

    public static long revision() {
        return revision;
    }

    public static void validateDefinitions(Map<Integer, JsonObject> definitions) {
        Set<String> names = new HashSet<>();
        Set<Item> planting = new HashSet<>();
        for (JsonObject d : definitions.values()) {
            validate(d, definitions);
            if (!names.add(str(d, "name")))
                throw new IllegalArgumentException("Duplicate crop name " + str(d, "name"));
            for (JsonElement e : array(d, "planting_items"))
                if (!planting.add(item(e.getAsString())))
                    throw new IllegalArgumentException("Duplicate planting item " + e);
        }
    }

    private static int integer(JsonObject d, String key) {
        return d.get(key).getAsInt();
    }

    private static boolean bool(JsonObject d, String key) {
        return d.get(key).getAsBoolean();
    }

    private static String str(JsonObject d, String key) {
        return d.get(key).getAsString();
    }

    private static Identifier location(String id) {
        return Identifier.parse(id);
    }

    private static JsonArray array(JsonObject d, String key) {
        return d.getAsJsonArray(key);
    }

    private static int bounded(JsonObject d, String key, int min, int max) {
        int n = integer(d, key);
        if (n < min || n > max)
            throw new IllegalArgumentException("Invalid crop field " + key + " for " + d);
        return n;
    }

    private static Item item(String id) {
        Identifier key = location(id);
        if (!BuiltInRegistries.ITEM.containsKey(key))
            throw new IllegalArgumentException("Unknown crop item " + id);
        Item item = BuiltInRegistries.ITEM.getValue(key);
        if (item == net.minecraft.world.item.Items.AIR)
            throw new IllegalArgumentException("Air is not a crop item");
        return item;
    }

    private static void validate(JsonObject d, Map<Integer, JsonObject> all) {
        bounded(d, "id", 0, Short.MAX_VALUE);
        String name = str(d, "name");
        if (!name.matches("[a-z0-9_]+"))
            throw new IllegalArgumentException("Invalid crop name " + name);
        EnumSoil.valueOf(str(d, "soil").toUpperCase(Locale.ROOT));
        bounded(d, "stage_count", 1, 127);
        bounded(d, "growth_ticks", 1, Integer.MAX_VALUE);
        for (String k :
                List.of(
                        "yield",
                        "weather_resistance",
                        "water_requirement",
                        "pest_resistance",
                        "seed_count",
                        "chance",
                        "weed_chance",
                        "light")) bounded(d, k, 0, 127);
        bounded(d, "light", 0, 15);
        bounded(d, "render", 0, 3);
        double speed = d.get("growth_speed").getAsDouble();
        if (!Double.isFinite(speed) || speed <= 0)
            throw new IllegalArgumentException("Invalid crop growth speed");
        for (String key : List.of("combine", "bee_combine", "sun", "night", "ignore_soil"))
            bool(d, key);
        location(str(d, "texture_base"));
        JsonArray stages = array(d, "stages");
        if (stages.size() != integer(d, "stage_count"))
            throw new IllegalArgumentException("Wrong crop stage count: " + name);
        for (JsonElement entry : stages) {
            JsonObject stage = entry.getAsJsonObject();
            int model = bounded(stage, "model", 0, 2);
            location(str(stage, "texture"));
            if (model == 2) location(str(stage, "top_texture"));
        }
        for (String key : List.of("parents", "incompatible"))
            for (JsonElement e : array(d, key))
                if (!all.containsKey(e.getAsInt()))
                    throw new IllegalArgumentException("Unknown crop reference " + e);
        for (JsonElement e : array(d, "biome_groups")) {
            String group = e.getAsString();
            if (!List.of("biome", "biome_i", "biome_ii", "biome_iii", "biome_iv").contains(group))
                throw new IllegalArgumentException("Unknown crop biome group " + group);
        }
        if (d.has("biomes")) for (JsonElement e : array(d, "biomes")) location(e.getAsString());
        for (JsonElement e : array(d, "drops")) {
            JsonObject drop = e.getAsJsonObject();
            item(str(drop, "item"));
            bounded(drop, "count", 1, 64);
        }
        for (JsonElement e : array(d, "planting_items")) item(e.getAsString());
    }

    public static synchronized void install(Map<Integer, JsonObject> definitions) {
        if (active.equals(definitions)) return;
        validateDefinitions(definitions);
        Map<Integer, ICrop> built = new HashMap<>();
        Map<Integer, List<ICrop>> parents = new HashMap<>(), incompatible = new HashMap<>();
        Map<Item, ICrop> planting = new HashMap<>();
        CropNetwork network = CropNetwork.instance;
        if (originalCrops == null) {
            originalCrops = network.cropMap;
            originalPlanting = IUCore.cropMap;
        }
        network.definitionBuild.set(built);
        try {

            for (JsonObject d : definitions.values()) {
                int id = integer(d, "id");
                List<ICrop> p = new ArrayList<>(), i = new ArrayList<>();
                parents.put(id, p);
                incompatible.put(id, i);
                List<ItemStack> drops = new ArrayList<>();
                for (JsonElement e : array(d, "drops")) {
                    JsonObject drop = e.getAsJsonObject();
                    drops.add(new ItemStack(item(str(drop, "item")), integer(drop, "count")));
                }
                CropBase crop =
                        new CropBase(
                                str(d, "name"),
                                id,
                                EnumSoil.valueOf(str(d, "soil").toUpperCase(Locale.ROOT)),
                                integer(d, "yield"),
                                integer(d, "weather_resistance"),
                                integer(d, "water_requirement"),
                                d.get("growth_speed").getAsDouble(),
                                integer(d, "pest_resistance"),
                                integer(d, "stage_count"),
                                integer(d, "seed_count"),
                                location(str(d, "texture_base")),
                                bool(d, "combine") || array(d, "parents").size() > 0,
                                p,
                                integer(d, "chance"),
                                bool(d, "bee_combine"),
                                integer(d, "growth_ticks"),
                                integer(d, "weed_chance"),
                                bool(d, "sun"),
                                bool(d, "night"),
                                drops,
                                integer(d, "light"),
                                i,
                                integer(d, "render"));
                crop.setIgnoreSoil(bool(d, "ignore_soil"));
                for (JsonElement e : array(d, "planting_items"))
                    if (planting.put(item(e.getAsString()), crop) != null)
                        throw new IllegalArgumentException("Duplicate crop planting item " + e);
            }

            for (JsonObject d : definitions.values()) {
                int id = integer(d, "id");
                for (JsonElement e : array(d, "parents"))
                    parents.get(id).add(built.get(e.getAsInt()));
                for (JsonElement e : array(d, "incompatible"))
                    incompatible.get(id).add(built.get(e.getAsInt()));
            }
        } finally {
            network.definitionBuild.remove();
        }

        network.cropMap = built;
        CropInit.bindBuiltins(built);
        IUCore.cropMap = new HashMap<>(planting);
        active = Collections.unmodifiableMap(new TreeMap<>(definitions));
        Map<String, StageVisual> visuals = new HashMap<>();
        for (JsonObject definition : definitions.values()) {
            String name = str(definition, "name");
            JsonArray stages = array(definition, "stages");
            for (int index = 0; index < stages.size(); index++) {
                JsonObject stage = stages.get(index).getAsJsonObject();
                int model = integer(stage, "model");
                Identifier texture = location(str(stage, "texture"));
                visuals.put(
                        name + "_" + index,
                        new StageVisual(
                                model,
                                texture,
                                model == 2 ? location(str(stage, "top_texture")) : null));
            }
        }
        if (!stageVisuals.equals(visuals)) {
            stageVisuals = Map.copyOf(visuals);
        }
        revision++;
        applyBiomes();
    }

    public static synchronized void applyBiomes() {

        int sig = Genome.geneticBiomes.hashCode();
        if (biomeRevision == revision && biomeSignature == sig) return;
        biomeRevision = revision;
        biomeSignature = sig;
        for (JsonObject d : active.values()) {
            ICrop crop = CropNetwork.instance.getCrop(integer(d, "id"));
            if (crop == null) continue;
            crop.getBiomes().clear();
            if (d.has("biomes"))
                for (JsonElement e : array(d, "biomes"))
                    crop.addBiome(
                            net.minecraft.resources.ResourceKey.create(
                                    net.minecraft.core.registries.Registries.BIOME,
                                    location(e.getAsString())));
            for (JsonElement e : array(d, "biome_groups")) {
                GeneticTraits trait =
                        GeneticTraits.valueOf(e.getAsString().toUpperCase(Locale.ROOT));
                for (var biome : Genome.geneticBiomes.getOrDefault(trait, List.of()))
                    crop.addBiome(biome);
            }
        }
    }
}
