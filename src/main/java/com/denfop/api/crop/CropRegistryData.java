package com.denfop.api.crop;

import com.denfop.IUCore;
import com.denfop.api.crop.genetics.GeneticTraits;
import com.denfop.api.crop.genetics.Genome;
import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.io.*;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.data.loading.DatagenModLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class CropRegistryData {
    private static Map<Integer, JsonObject> dataGenCache;
    private static volatile Map<Integer, JsonObject> active = Map.of();
    private static volatile Map<String, Visual> visuals = Map.of();
    private static volatile long revision;
    private static long biomeRevision = -1;
    private static int biomeSignature;
    private static volatile boolean serverActive;

    public static boolean hasServer() {
        return serverActive;
    }

    private CropRegistryData() {}

    private static InputStream openBundled(String path) throws IOException {
        if (!DatagenModLoader.isRunningDataGen())
            throw new IllegalStateException("Crop model asset lookup is DataGen only");
        String relative = path.startsWith("/") ? path.substring(1) : path;
        var modFile = ModList.get().getModFileById("industrialupgrade");
        if (modFile != null) {
            Path resource = modFile.getFile().findResource(relative);
            if (Files.isRegularFile(resource)) {
                return Files.newInputStream(resource);
            }
        }
        return CropRegistryData.class.getResourceAsStream("/" + relative);
    }

    public static String[] legacyStates() {
        return LegacyCropStates.names();
    }

    private static Map<Integer, JsonObject> dataGenSource() {
        if (!DatagenModLoader.isRunningDataGen())
            throw new IllegalStateException("Crop definitions are DataGen only");
        if (dataGenCache == null)
            dataGenCache = Collections.unmodifiableMap(new TreeMap<>(generateDataGenDefinitions()));
        return dataGenCache;
    }

    public static synchronized void setServerActive(boolean active) {
        serverActive = active;
    }

    public static synchronized void stopServer() {
        serverActive = false;
        clear();
    }

    public static synchronized void disconnectClient() {
        if (!serverActive)
            clear();
    }

    private static void clear() {
        if (CropNetwork.instance != null) {
            CropNetwork.instance.mapWorldCrop.clear();
            CropNetwork.instance.cropMap = new HashMap<>();
        }
        CropInit.bindBuiltins(Map.of());
        IUCore.cropMap = new HashMap<>();
        active = Map.of();
        visuals = Map.of();
        dataGenCache = null;
        revision++;
        biomeRevision = -1;
        CropInit.resetBiomes();
        com.denfop.api.bee.BeeInit.clear();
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

    private static ResourceLocation location(String id) {
        return new ResourceLocation(id);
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
        ResourceLocation key = location(id);
        if (!BuiltInRegistries.ITEM.containsKey(key))
            throw new IllegalArgumentException("Unknown crop item " + id);
        Item item = BuiltInRegistries.ITEM.get(key);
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
        for (String k : List.of("yield", "weather_resistance", "water_requirement", "pest_resistance", "seed_count",
                "chance", "weed_chance", "light"))
            bounded(d, k, 0, 127);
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
            if (model == 2)
                location(str(stage, "top_texture"));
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
        if (d.has("biomes"))
            for (JsonElement e : array(d, "biomes"))
                location(e.getAsString());
        for (JsonElement e : array(d, "drops")) {
            JsonObject drop = e.getAsJsonObject();
            item(str(drop, "item"));
            bounded(drop, "count", 1, 64);
        }
        for (JsonElement e : array(d, "planting_items"))
            item(e.getAsString());
    }

    public static synchronized void install(Map<Integer, JsonObject> definitions) {
        if (active.equals(definitions))
            return;
        validateDefinitions(definitions);
        CropInit.initGenetics();
        Map<Integer, Crop> built = new HashMap<>();
        Map<Integer, List<Crop>> parents = new HashMap<>(), incompatible = new HashMap<>();
        Map<Item, Crop> planting = new HashMap<>();
        CropNetwork network = CropNetwork.instance;
        network.definitionBuild.set(built);
        try {
            for (JsonObject d : definitions.values()) {
                int id = integer(d, "id");
                List<Crop> p = new ArrayList<>(), i = new ArrayList<>();
                parents.put(id, p);
                incompatible.put(id, i);
                List<ItemStack> drops = new ArrayList<>();
                for (JsonElement e : array(d, "drops")) {
                    JsonObject drop = e.getAsJsonObject();
                    drops.add(new ItemStack(item(str(drop, "item")), integer(drop, "count")));
                }
                CropBase crop = new CropBase(str(d, "name"), id, EnumSoil.valueOf(str(d, "soil").toUpperCase(Locale.ROOT)),
                        integer(d, "yield"), integer(d, "weather_resistance"), integer(d, "water_requirement"),
                        d.get("growth_speed").getAsDouble(), integer(d, "pest_resistance"),
                        integer(d, "stage_count"), integer(d, "seed_count"), location(str(d, "texture_base")),
                        bool(d, "combine") || array(d, "parents").size() > 0, p,
                        integer(d, "chance"), bool(d, "bee_combine"), integer(d, "growth_ticks"), integer(d,
                        "weed_chance"), bool(d, "sun"), bool(d, "night"), drops, integer(d, "light"), i, integer(d,
                        "render"));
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
        Map<String, Visual> stageVisuals = new HashMap<>();
        for (JsonObject d : definitions.values()) {
            int i = 0;
            for (JsonElement element : array(d, "stages")) {
                JsonObject stage = element.getAsJsonObject();
                stageVisuals.put(str(d, "name") + "_" + i++, new Visual(integer(stage, "model"), location(str(stage,
                        "texture")), stage.has("top_texture") ? location(str(stage, "top_texture")) : null));
            }
        }
        visuals = Map.copyOf(stageVisuals);
        revision++;
        applyBiomes();
    }

    public static synchronized void applyBiomes() {
        int sig = Genome.geneticBiomes.hashCode();
        if (biomeRevision == revision && biomeSignature == sig)
            return;
        biomeRevision = revision;
        biomeSignature = sig;
        for (JsonObject d : active.values()) {
            Crop crop = CropNetwork.instance.getCrop(integer(d, "id"));
            if (crop == null)
                continue;
            crop.getBiomes().clear();
            if (d.has("biomes"))
                for (JsonElement e : array(d, "biomes"))
                    crop.addBiome(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME,
                            location(e.getAsString())));
            for (JsonElement e : array(d, "biome_groups")) {
                GeneticTraits trait = GeneticTraits.valueOf(e.getAsString().toUpperCase(Locale.ROOT));
                for (var biome : Genome.geneticBiomes.getOrDefault(trait, List.of()))
                    crop.addBiome(biome);
            }
        }
    }

    public record Visual(int model, ResourceLocation texture, ResourceLocation topTexture) {}

    public static Map<String, Visual> visualSnapshot() {
        return visuals;
    }

    public static Visual visual(String activeState) {
        return activeState == null ? null : visuals.get(activeState);
    }

    public static void addMetadata(JsonObject definition, String[] groups, String[] items) {
        JsonArray biomes = new JsonArray(), planting = new JsonArray();
        for (String g : groups)
            biomes.add(g);
        for (String i : items)
            planting.add(i);
        definition.add("biome_groups", biomes);
        definition.add("planting_items", planting);
    }

    public static synchronized Map<Integer, JsonObject> dataGenDefinitions() {
        if (!DatagenModLoader.isRunningDataGen()) {
            throw new IllegalStateException("Crop data generation requested outside runData");
        }
        Map<Integer, JsonObject> result = new TreeMap<>();
        dataGenSource().forEach((id, definition) -> result.put(id, definition.deepCopy()));
        return result;
    }

    public static synchronized Map<Integer, JsonObject> generateDataGenDefinitions() {
        if (!DatagenModLoader.isRunningDataGen())
            throw new IllegalStateException("Crop generation is only allowed during runData");
        CropNetwork.init();
        CropNetwork network = CropNetwork.instance;
        Map<Integer, Crop> previous = network.cropMap;
        Map<Integer, JsonObject> result = new TreeMap<>();
        try {
            CropInit.registerDefaultsForDataGen();
            for (Crop crop : network.cropMap.values())
                result.put(crop.getId(), encode((CropBase) crop));
            for (JsonObject d : result.values())
                addMetadata(d, new String[0], new String[0]);
            CropInit.writeDefaultMetadata(result);
            for (JsonObject d : result.values())
                validate(d, result);
            return result;
        } finally {
            network.cropMap = previous;
            CropInit.bindBuiltins(previous);
        }
    }

    private static JsonArray ids(List<Crop> crops) {
        JsonArray a = new JsonArray();
        for (Crop c : crops)
            a.add(c.getId());
        return a;
    }

    private static JsonObject encode(CropBase c) {
        JsonObject d = new JsonObject();
        d.addProperty("id", c.getId());
        d.addProperty("name", c.getName());
        d.addProperty("soil", c.getSoil().name().toLowerCase(Locale.ROOT));
        d.addProperty("yield", c.getYield());
        d.addProperty("weather_resistance", c.getDefaultWeatherResistance());
        d.addProperty("water_requirement", c.getDefaultWaterRequirement());
        d.addProperty("growth_speed", c.getGrowthSpeed());
        d.addProperty("pest_resistance", c.getDefaultPestResistance());
        d.addProperty("stage_count", c.getMaxStage() + 1);
        d.addProperty("seed_count", c.getSizeSeed());
        d.addProperty("texture_base", c.getTexture().toString());
        d.addProperty("combine", c.isCombine());
        d.add("parents", ids(c.getCropCombine()));
        d.addProperty("chance", c.getChance());
        d.addProperty("bee_combine", c.isBeeCombine());
        d.addProperty("growth_ticks", c.getMaxTick());
        d.addProperty("weed_chance", c.getChanceWeed());
        d.addProperty("sun", c.isSun());
        d.addProperty("night", c.isNight());
        d.addProperty("light", c.getDefaultLightLevel());
        d.add("incompatible", ids(c.getIncompatibleCrops()));
        d.addProperty("render", c.getRender());
        d.addProperty("ignore_soil", c.isIgnoreSoil());
        JsonArray drops = new JsonArray();
        for (ItemStack stack : c.getDrops()) {
            JsonObject drop = new JsonObject();
            drop.addProperty("item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            drop.addProperty("count", stack.getCount());
            drops.add(drop);
        }
        d.add("drops", drops);
        JsonArray stages = new JsonArray();
        for (int i = 0; i <= c.getMaxStage(); i++) {
            JsonObject stage = new JsonObject();
            String path = "/assets/industrialupgrade/models/block/crops/" + c.getName() + "_" + i + ".json";
            try (InputStream stream = openBundled(path)) {
                if (stream != null) {
                    JsonObject model = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                    String parent = str(model, "parent");
                    stage.addProperty("model", Integer.parseInt(parent.substring(parent.lastIndexOf('_') + 1)));
                    JsonObject textures = model.getAsJsonObject("textures");
                    stage.addProperty("texture", str(textures, "texture"));
                    if (textures.has("texture1"))
                        stage.addProperty("top_texture", str(textures, "texture1"));
                } else {
                    int model = c.getRender() == 0 ? 0 : (c.getRender() >= 3 && i == c.getMaxStage() ? 2 : 1);
                    stage.addProperty("model", model);
                    stage.addProperty("texture", c.getTexture(i).toString());
                    if (model == 2)
                        stage.addProperty("top_texture", c.getTextureTop(i).toString());
                }
            } catch (IOException e) {
                throw new IllegalStateException(path, e);
            }
            stages.add(stage);
        }
        d.add("stages", stages);
        return d;
    }
}
