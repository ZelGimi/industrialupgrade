package com.denfop.datagen.loader;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.crop.*;
import com.denfop.api.bee.BeeRegistryData;
import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import com.denfop.network.packet.PacketUpdateSpeciesData;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

@EventBusSubscriber(modid = Constants.MOD_ID)
public final class SpeciesDataLoader extends SimplePreparableReloadListener<SpeciesDataLoader.Raw> {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<String> CROP_KEYS = List.of(
            "wheat",
            "reed",
            "rubber_reed",
            "weed_seed",
            "tulip_pink",
            "haustonia_gray",
            "poppy",
            "onion",
            "brown_mushroom",
            "tulip_orange",
            "chamomile",
            "tulip_white",
            "dandelion",
            "tulip_red",
            "red_mushroom",
            "blue_orchid",
            "corn",
            "beet",
            "carrot",
            "potato",
            "raspberry",
            "hops",
            "tomato",
            "melon",
            "pumpkin",
            "mikhailovskaya_lavra",
            "aluminum_plutonka",
            "vanadium_dawn",
            "tungsten_moon_flower",
            "invar_crystal",
            "karav_green",
            "cobalt_grapefruit",
            "magnesium_diamond",
            "nickel_firework",
            "platinum_turner",
            "titanium_fantasy",
            "chromium_gentleness",
            "spinel_zenith",
            "electrum_symphony",
            "silver_melody",
            "zinc_storm",
            "manganese_lotus",
            "iridium_snowflake",
            "germanite_wonders",
            "copper_heart",
            "gold_astral",
            "iron_crimson",
            "diamond_island",
            "emerald_heart",
            "quartz_storm",
            "uranium_fairy",
            "lead_stream",
            "tin_ghost",
            "arsenite_flower",
            "barium_star",
            "bismuth_garden",
            "gadolinium_lotus",
            "gallium_song",
            "hafnium_leaf",
            "ytterbium_bright",
            "molybdenum_whirlwind",
            "neodymium_glow",
            "niobium_obelisk",
            "palladium_gentleness",
            "polonium_crystal",
            "strontium_storm",
            "thallium_sunlight",
            "zirconium_dragon",
            "osmium_silk",
            "tantalum_moon",
            "cadmium_gentleness",
            "ender_lily",
            "blaze_storm",
            "red_fury",
            "silicon_avalanche",
            "ghast_dew",
            "bone_leaf",
            "curie_berry",
            "neptunium_wisdom",
            "americium_moss",
            "thorium_fist",
            "nether_wart",
            "terra_wart");
    private static final List<String> BEE_KEYS = List.of("winter", "forest", "tropical", "plains", "swamp");

    record Raw(Map<ResourceLocation, JsonObject> crops, Map<ResourceLocation, JsonObject> bees) {}

    private record Ids(Map<ResourceLocation, Integer> crops, Map<ResourceLocation, Integer> bees) {}

    private record Plan(Raw raw, Ids ids, Map<Integer, JsonObject> crops, Map<Integer, JsonObject> bees) {}

    private static final Map<ResourceManager, Raw> prepared = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Plan current;

    public SpeciesDataLoader() {}

    public static ResourceLocation cropKey(int id) {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, CROP_KEYS.get(id));
    }

    private static Map<ResourceLocation, Integer> legacyIds(List<String> names, int first) {
        Map<ResourceLocation, Integer> ids = new TreeMap<>();
        for (int i = 0; i < names.size(); i++)
            ids.put(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, names.get(i)), i + first);
        return ids;
    }

    private static Ids historicalIds() {
        return new Ids(legacyIds(CROP_KEYS, 0), legacyIds(BEE_KEYS, 1));
    }

    public static ResourceLocation cropKeyForId(int id) {
        Plan p = current;
        return p == null ? null : keyForId(p.ids.crops, id);
    }

    public static ResourceLocation beeKeyForId(int id) {
        Plan p = current;
        return p == null ? null : keyForId(p.ids.bees, id);
    }

    private static ResourceLocation keyForId(Map<ResourceLocation, Integer> ids, int id) {
        for (var e : ids.entrySet())
            if (e.getValue() == id)
                return e.getKey();
        return null;
    }

    public static Integer cropId(ResourceLocation key) {
        Plan p = current;
        return p == null ? null : p.ids.crops.get(key);
    }

    public static Integer beeId(ResourceLocation key) {
        Plan p = current;
        return p == null ? null : p.ids.bees.get(key);
    }

    @SubscribeEvent
    public static void addListener(AddReloadListenerEvent event) {
        event.addListener(new SpeciesDataLoader());
    }

    private static Map<ResourceLocation, JsonObject> read(ResourceManager manager, String folder) {
        Map<ResourceLocation, JsonObject> result = new TreeMap<>();
        DatapackJson.read(manager, folder).forEach((id, value) -> result.put(id, value.getAsJsonObject()));
        return Map.copyOf(result);
    }

    private static Raw readDefinitions(ResourceManager resources) {
        return new Raw(read(resources, "crop"), read(resources, "bee"));
    }

    @Override
    protected Raw prepare(ResourceManager resources, ProfilerFiller profiler) {
        return readDefinitions(resources);
    }

    @Override
    protected void apply(Raw raw, ResourceManager resources, ProfilerFiller profiler) {
        Plan active = current;
        plan(raw, CropRegistryData.hasServer() && active != null ? active.ids : historicalIds());
        prepared.put(resources, raw);
        IUCore.LOGGER.info("[IU/Species] Prepared {} crop and {} bee definitions", raw.crops.size(), raw.bees.size());
    }

    private static Raw definitionsFor(MinecraftServer server) {
        ResourceManager resources = server.getResourceManager();
        return prepared.computeIfAbsent(resources, SpeciesDataLoader::readDefinitions);
    }

    private static Map<ResourceLocation, Integer> assign(Map<ResourceLocation, JsonObject> raw, Map<ResourceLocation,
            Integer> prior, Map<ResourceLocation, Integer> historical, int first) {
        Map<ResourceLocation, Integer> ids = new TreeMap<>(prior);
        Set<Integer> used = new HashSet<>();
        for (var e : historical.entrySet())
            if (!Objects.equals(ids.get(e.getKey()), e.getValue()))
                throw new IllegalArgumentException("Changed legacy species ID: " + e.getKey());
        for (var e : ids.entrySet()) {
            if (e.getValue() < first || e.getValue() > Short.MAX_VALUE || !used.add(e.getValue()))
                throw new IllegalArgumentException("Invalid or duplicate species numeric ID: " + e);

            if (!raw.containsKey(e.getKey()))
                throw new IllegalArgumentException("Missing previously registered species: " + e.getKey());
        }
        int next = first;
        for (ResourceLocation key : new TreeSet<>(raw.keySet()))
            if (!ids.containsKey(key)) {
                while (used.contains(next))
                    next++;
                if (next > Short.MAX_VALUE)
                    throw new IllegalArgumentException("Species ID space exhausted");
                ids.put(key, next);
                used.add(next++);
            }
        return Map.copyOf(ids);
    }

    private static int ref(JsonElement e, Map<ResourceLocation, Integer> ids) {
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Species reference must be ResourceLocation: " + e);
        Integer id = ids.get(ResourceLocation.parse(e.getAsString()));
        if (id == null)
            throw new IllegalArgumentException("Unknown species reference " + e);
        return id;
    }

    private static void refs(JsonObject d, String field, Map<ResourceLocation, Integer> ids) {
        JsonArray out = new JsonArray();
        for (JsonElement e : d.getAsJsonArray(field))
            out.add(ref(e, ids));
        d.add(field, out);
    }

    private static Map<Integer, JsonObject> normalize(Map<ResourceLocation, JsonObject> raw, Map<ResourceLocation,
            Integer> ids, Map<ResourceLocation, Integer> cropIds, boolean crop) {
        Map<Integer, JsonObject> result = new TreeMap<>();
        for (var e : raw.entrySet()) {
            JsonObject d = e.getValue().deepCopy();
            int id = ids.get(e.getKey());
            d.addProperty("id", id);
            d.addProperty("key", e.getKey().toString());

            if ((crop ? CROP_KEYS : BEE_KEYS).contains(e.getKey().getPath()) && e.getKey().getNamespace().equals(Constants
                    .MOD_ID) && !e.getKey().getPath().equals(d.get("name").getAsString()))
                throw new IllegalArgumentException("Changed built-in species name " + e.getKey());
            refs(d, "incompatible", ids);
            if (crop)
                refs(d, "parents", ids);
            else
                d.addProperty("flower", ref(d.get("flower"), cropIds));
            result.put(id, d);
        }
        return result;
    }

    private static Plan plan(Raw raw, Ids prior) {
        Ids historical = historicalIds();
        Ids ids = new Ids(assign(raw.crops, prior.crops, historical.crops, 0), assign(raw.bees, prior.bees,
                historical.bees, 1));
        Map<Integer, JsonObject> crops = normalize(raw.crops, ids.crops, ids.crops, true),
                bees = normalize(raw.bees, ids.bees, ids.crops, false);
        CropRegistryData.validateDefinitions(crops);
        BeeRegistryData.validate(bees, crops);
        return new Plan(raw, ids, crops, bees);
    }

    private static Path idFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data/industrialupgrade_species_ids.json");
    }

    private static JsonObject encodeIds(Ids ids) {
        JsonObject root = new JsonObject();
        root.addProperty("format", 1);
        root.add("crop", encodeIdMap(ids.crops));
        root.add("bee", encodeIdMap(ids.bees));
        return root;
    }

    private static JsonObject encodeIdMap(Map<ResourceLocation, Integer> ids) {
        JsonObject o = new JsonObject();
        new TreeMap<>(ids).forEach((k, v) -> o.addProperty(k.toString(), v));
        return o;
    }

    private static Map<ResourceLocation, Integer> decodeIdMap(JsonObject o) {
        Map<ResourceLocation, Integer> m = new TreeMap<>();
        o.entrySet().forEach(e -> m.put(ResourceLocation.parse(e.getKey()), e.getValue().getAsInt()));
        return m;
    }

    private static Ids decodeIds(JsonObject o) {
        if (o.get("format").getAsInt() != 1)
            throw new IllegalArgumentException("Unknown species ID format");
        return new Ids(decodeIdMap(o.getAsJsonObject("crop")), decodeIdMap(o.getAsJsonObject("bee")));
    }

    private static Ids loadIds(MinecraftServer server) {
        Path file = idFile(server);
        if (!Files.exists(file))
            return historicalIds();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return decodeIds(JsonParser.parseReader(r).getAsJsonObject());
        }
        catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot read species IDs " + file, ex);
        }
    }

    private static void saveIds(MinecraftServer server, Ids ids) {
        Path file = idFile(server), tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(tmp, GSON.toJson(encodeIds(ids)), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot save species IDs " + file, ex);
        }
    }

    private static void publish(Plan p) {
        if (p.equals(current))
            return;
        CropRegistryData.install(p.crops);
        BeeRegistryData.install(p.bees);
        current = p;
        IUCore.LOGGER.info("[IU/Species] {} crops, {} bees", p.crops.size(), p.bees.size());
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        startServer(event.getServer());
        CropInit.refreshBiomes(event.getServer().registryAccess().registryOrThrow(Registries.BIOME));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            new PacketUpdateSpeciesData(event.getPlayer());
            return;
        }
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || !CropRegistryData.hasServer())
            throw new IllegalStateException("Species registry is not initialized");
        reloadServer(server);
        CropInit.refreshBiomes(server.registryAccess().registryOrThrow(Registries.BIOME));
        for (var player : event.getPlayerList().getPlayers())
            new PacketUpdateSpeciesData(player);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        stopServer();
    }

    private static synchronized void startServer(MinecraftServer server) {
        Plan p = plan(definitionsFor(server), loadIds(server));
        saveIds(server, p.ids);
        publish(p);
        CropRegistryData.setServerActive(true);
    }

    private static synchronized void reloadServer(MinecraftServer server) {
        if (current == null || !CropRegistryData.hasServer())
            throw new IllegalStateException("Species registry is not initialized");
        Plan p = plan(definitionsFor(server), current.ids);
        if (!p.ids.equals(current.ids))
            saveIds(server, p.ids);
        publish(p);
    }

    private static synchronized void stopServer() {
        current = null;
        CropRegistryData.stopServer();
    }

    public static synchronized void disconnectClient() {
        if (!CropRegistryData.hasServer()) {
            current = null;
            CropRegistryData.disconnectClient();
        }
    }

    private static JsonObject encodeRaw(Map<ResourceLocation, JsonObject> m) {
        JsonObject o = new JsonObject();
        m.forEach((k, v) -> o.add(k.toString(), v));
        return o;
    }

    private static Map<ResourceLocation, JsonObject> decodeRaw(JsonObject o) {
        Map<ResourceLocation, JsonObject> m = new TreeMap<>();
        o.entrySet().forEach(e -> m.put(ResourceLocation.parse(e.getKey()), e.getValue().getAsJsonObject()));
        return Map.copyOf(m);
    }

    public static synchronized String networkSnapshot() {
        if (current == null)
            throw new IllegalStateException("Species registry not ready");
        JsonObject o = encodeIds(current.ids);
        o.add("crop_definitions", encodeRaw(current.raw.crops));
        o.add("bee_definitions", encodeRaw(current.raw.bees));
        return o.toString();
    }

    public static synchronized void acceptNetworkSnapshot(String json) {
        if (CropRegistryData.hasServer())
            return;
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        Ids ids = decodeIds(o);
        Plan p = plan(new Raw(decodeRaw(o.getAsJsonObject("crop_definitions")), decodeRaw(o.getAsJsonObject("bee_definitions"))),
                ids);
        if (!p.ids.equals(ids))
            throw new IllegalArgumentException("Incomplete server species ID snapshot");
        publish(p);
    }
}
