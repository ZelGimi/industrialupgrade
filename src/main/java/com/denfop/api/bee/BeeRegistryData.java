package com.denfop.api.bee;

import com.denfop.api.crop.*;
import com.denfop.api.crop.genetics.GeneticTraits;
import com.denfop.api.crop.genetics.Genome;
import com.google.gson.*;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.AABB;

import java.util.*;

public final class BeeRegistryData {
    private BeeRegistryData() {}

    private static Map<Integer, JsonObject> active = Map.of();
    private static volatile Map<Integer, Identifier> itemTextures = Map.of();
    private static volatile long revision;
    private static long biomeRevision = -1;
    private static int biomeSignature;

    public static long revision() {
        return revision;
    }

    private static Map<Integer, Bee> originalBees;

    public static Map<Integer, Identifier> itemTextures() {
        return itemTextures;
    }

    public static void restoreDefaults() {
        if (originalBees == null) {
            return;
        }
        BeeNetwork.instance.beeMap = originalBees;
        BeeInit.bindBuiltins(originalBees);
        originalBees = null;
        active = Map.of();
        itemTextures = Map.of();
        revision++;
        biomeRevision = -1;
    }

    private static Identifier itemTexture(JsonObject definition) {
        JsonElement texture = definition.get("item_texture");
        if (texture == null) {
            Identifier key = Identifier.parse(definition.get("key").getAsString());
            return Identifier.fromNamespaceAndPath(
                    key.getNamespace(), "item/" + definition.get("name").getAsString() + "_bee");
        }
        if (!texture.isJsonPrimitive() || !texture.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Invalid bee item_texture: " + definition);
        }
        return Identifier.parse(texture.getAsString());
    }

    private static int integer(JsonObject d, String key, int min, int max) {
        int n = d.get(key).getAsInt();
        if (n < min || n > max)
            throw new IllegalArgumentException("Invalid bee field " + key + ": " + d);
        return n;
    }

    private static AABB territory(JsonObject d) {
        JsonArray a = d.getAsJsonArray("territory");
        if (a.size() != 6) throw new IllegalArgumentException("Bee territory requires six bounds");
        double[] p = new double[6];
        for (int i = 0; i < 6; i++) {
            p[i] = a.get(i).getAsDouble();
            if (!Double.isFinite(p[i]) || Math.abs(p[i]) > 128)
                throw new IllegalArgumentException("Invalid bee territory");
        }
        if (p[0] >= p[3] || p[1] >= p[4] || p[2] >= p[5])
            throw new IllegalArgumentException("Invalid bee territory bounds");
        return new AABB(p[0], p[1], p[2], p[3], p[4], p[5]);
    }

    public static void validate(Map<Integer, JsonObject> bees, Map<Integer, JsonObject> crops) {
        Set<String> names = new HashSet<>();
        for (var entry : bees.entrySet()) {
            JsonObject d = entry.getValue();
            String name = d.get("name").getAsString();
            if (!name.matches("[a-z0-9_]+") || !names.add(name))
                throw new IllegalArgumentException("Invalid or duplicate bee name " + name);
            itemTexture(d);
            integer(d, "max_swarm", 1, 100000);
            int lifecycle = integer(d, "lifecycle_ticks", 2, Integer.MAX_VALUE);
            integer(d, "birth_ticks", 1, lifecycle - 1);
            integer(d, "offspring", 1, 127);
            integer(d, "chance", 0, 100);
            integer(d, "weather_resistance", 0, 127);
            d.get("sun").getAsBoolean();
            d.get("night").getAsBoolean();
            territory(d);
            double mortality = d.get("mortality_rate").getAsDouble();
            if (!Double.isFinite(mortality) || mortality < 0 || mortality > 1)
                throw new IllegalArgumentException("Invalid bee mortality");
            if (!crops.containsKey(d.get("flower").getAsInt()))
                throw new IllegalArgumentException("Unknown bee flower: " + name);
            for (JsonElement ref : d.getAsJsonArray("incompatible"))
                if (!bees.containsKey(ref.getAsInt()))
                    throw new IllegalArgumentException("Unknown bee reference " + ref);
            for (JsonElement g : d.getAsJsonArray("biome_groups")) {
                if (!List.of("biome", "biome_i", "biome_ii", "biome_iii", "biome_iv")
                        .contains(g.getAsString()))
                    throw new IllegalArgumentException("Unknown bee biome group " + g);
            }
            if (d.has("biomes"))
                for (JsonElement b : d.getAsJsonArray("biomes")) Identifier.parse(b.getAsString());
        }
    }

    public static void install(Map<Integer, JsonObject> definitions) {
        BeeNetwork.init();
        BeeNetwork network = BeeNetwork.instance;
        if (originalBees == null) {
            originalBees = network.beeMap;
        }
        Map<Integer, Bee> built = new HashMap<>();
        network.definitionBuild.set(built);
        try {
            for (var entry : definitions.entrySet()) {
                JsonObject d = entry.getValue();
                new BeeBase(
                        d.get("name").getAsString(),
                        entry.getKey(),
                        d.get("max_swarm").getAsInt(),
                        d.get("birth_ticks").getAsInt(),
                        d.get("lifecycle_ticks").getAsInt(),
                        territory(d),
                        d.get("offspring").getAsInt(),
                        d.get("chance").getAsInt(),
                        d.get("sun").getAsBoolean(),
                        d.get("night").getAsBoolean(),
                        Objects.requireNonNull(
                                CropNetwork.instance.getCrop(d.get("flower").getAsInt())),
                        new ArrayList<>(),
                        d.get("weather_resistance").getAsInt(),
                        d.get("mortality_rate").getAsDouble());
            }
            for (var entry : definitions.entrySet()) {
                List<Bee> enemies = new ArrayList<>();
                for (JsonElement ref : entry.getValue().getAsJsonArray("incompatible"))
                    enemies.add(built.get(ref.getAsInt()));
                built.get(entry.getKey()).setUnCompatibleBees(enemies);
            }
        } finally {
            network.definitionBuild.remove();
        }
        network.beeMap = built;
        BeeInit.bindBuiltins(built);
        active = Map.copyOf(definitions);
        Map<Integer, Identifier> textures = new HashMap<>();
        definitions.forEach((id, definition) -> textures.put(id, itemTexture(definition)));
        itemTextures = Map.copyOf(textures);
        revision++;
        applyBiomes();
    }

    public static void applyBiomes() {
        int sig = Genome.geneticBiomes.hashCode();
        if (biomeRevision == revision && biomeSignature == sig) return;
        biomeRevision = revision;
        biomeSignature = sig;
        for (var entry : active.entrySet()) {
            Bee bee = BeeNetwork.instance.getBee(entry.getKey());
            if (bee == null) continue;
            bee.getBiomes().clear();
            JsonObject d = entry.getValue();
            if (d.has("biomes"))
                for (JsonElement b : d.getAsJsonArray("biomes"))
                    bee.addBiome(
                            ResourceKey.create(
                                    Registries.BIOME, Identifier.parse(b.getAsString())));
            for (JsonElement g : d.getAsJsonArray("biome_groups"))
                for (var b :
                        Genome.geneticBiomes.getOrDefault(
                                GeneticTraits.valueOf(g.getAsString().toUpperCase(Locale.ROOT)),
                                List.of())) if (!bee.getBiomes().contains(b)) bee.addBiome(b);
        }
    }
}
