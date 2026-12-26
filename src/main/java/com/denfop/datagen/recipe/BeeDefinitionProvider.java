package com.denfop.datagen.recipe;

import com.google.gson.*;
import net.minecraft.data.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public final class BeeDefinitionProvider implements DataProvider {
    private final PackOutput output;
    public BeeDefinitionProvider(PackOutput output) {
        this.output = output;
    }
    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        Map<String, JsonObject> definitions = dataGenDefinitions();
        List<CompletableFuture<?>> jobs = new ArrayList<>();
        var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "bee");
        definitions.forEach((name, json) -> jobs.add(DataProvider.saveStable(cache, json,
                paths.json(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.denfop.Constants.MOD_ID,
                name)))));
        return CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new));
    }
    @Override
    public String getName() {
        return "Industrial Upgrade bee definitions";
    }
    private static Map<String, JsonObject> dataGenDefinitions() {
        Map<String, JsonObject> map = new LinkedHashMap<>();
        map.put("winter", definition("winter", 100, 500,(int)(7500 * 1.25), 8, 3, 2, 5, false, true, "raspberry",
                2, 0.05, List.of("tropical", "swamp"), List.of("biome_iv")));
        map.put("forest", definition("forest", 120, 450,(int)(6875 * 1.25), 8, 4, 3, 10, true, false, "poppy",
                0, 0.03, List.of("plains", "swamp"), List.of("biome")));
        map.put("tropical", definition("tropical", 80, 290,(int)(6875 * 1.25), 7, 4, 2, 15, true, false, "reed",
                1, 0.01, List.of("winter", "plains"), List.of("biome_i")));
        map.put("plains", definition("plains", 100, 450,(int)(8750 * 1.25), 8, 3, 3, 20, true, false, "dandelion",
                0, 0.025, List.of("tropical", "forest"), List.of("biome", "biome_iii")));
        map.put("swamp", definition("swamp", 110, 395,(int)(6250 * 1.25), 7, 3, 2, 8, false, true, "brown_mushroom",
                1, 0.025, List.of("forest", "winter"), List.of("biome_i")));
        return map;
    }
    private static JsonObject definition(String name, int swarm, int birth, int life, int xz, int y, int offspring,
            int chance, boolean sun, boolean night, String flower, int weather, double mortality, List<String> incompatible,
            List<String> groups) {
        JsonObject d = new JsonObject();
        d.addProperty("name", name);
        d.addProperty("item_texture", "industrialupgrade:item/" + name + "_bee");
        d.addProperty("max_swarm", swarm);
        d.addProperty("birth_ticks", birth);
        d.addProperty("lifecycle_ticks", life);
        JsonArray bounds = new JsonArray();
        for (int n : new int[]{-xz, -y, -xz, xz, y, xz})
            bounds.add(n);
        d.add("territory", bounds);
        d.addProperty("offspring", offspring);
        d.addProperty("chance", chance);
        d.addProperty("sun", sun);
        d.addProperty("night", night);
        d.addProperty("flower", "industrialupgrade:" + flower);
        d.addProperty("weather_resistance", weather);
        d.addProperty("mortality_rate", mortality);
        JsonArray enemies = new JsonArray();
        incompatible.forEach(s -> enemies.add("industrialupgrade:" + s));
        d.add("incompatible", enemies);
        JsonArray biomes = new JsonArray();
        groups.forEach(biomes::add);
        d.add("biome_groups", biomes);
        d.add("biomes", new JsonArray());
        return d;
    }
}
