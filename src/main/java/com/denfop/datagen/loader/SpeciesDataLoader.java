package com.denfop.datagen.loader;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.bee.BeeRegistryData;
import com.denfop.api.crop.*;
import com.denfop.network.packet.PacketUpdateSpeciesData;
import com.google.gson.*;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;





@EventBusSubscriber(modid = Constants.MOD_ID)
public final class SpeciesDataLoader extends SimplePreparableReloadListener<SpeciesDataLoader.Raw> {
    public static final int MAX_SNAPSHOT_SIZE = 262144;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    record Raw(Map<Identifier, JsonObject> crops, Map<Identifier, JsonObject> bees) {}

    private record Ids(Map<Identifier, Integer> crops, Map<Identifier, Integer> bees) {}

    private record Plan(
            Ids ids, Map<Integer, JsonObject> crops, Map<Integer, JsonObject> bees, String wire) {}



    private static final Map<ResourceManager, Raw> prepared =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Plan current;
    private static volatile boolean serverActive;

    private static Ids historicalIds() {
        Map<Identifier, Integer> crops = new TreeMap<>();
        Map<Identifier, Integer> bees = new TreeMap<>();
        for (int i = 0; i < LegacySpeciesIds.cropCount(); i++) {
            crops.put(LegacySpeciesIds.cropKey(i), i);
        }
        for (int i = 1; i <= LegacySpeciesIds.beeCount(); i++) {
            bees.put(LegacySpeciesIds.beeKey(i), i);
        }
        return new Ids(Map.copyOf(crops), Map.copyOf(bees));
    }

    public static boolean hasServer() {
        return serverActive;
    }

    @SubscribeEvent
    public static void addListener(AddServerReloadListenersEvent event) {
        event.addListener(
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "species"),
                new SpeciesDataLoader());
    }

    private static Map<Identifier, JsonObject> read(ResourceManager manager, String folder) {
        Map<Identifier, JsonObject> result = new TreeMap<>();
        DatapackJson.read(manager, folder)
                .forEach((id, value) -> result.put(id, value.getAsJsonObject()));
        return Map.copyOf(result);
    }

    private static boolean empty(Raw raw) {
        return raw.crops.isEmpty() && raw.bees.isEmpty();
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
        if (!empty(raw) || serverActive && active != null) {
            plan(raw, serverActive && active != null ? active.ids : historicalIds());
        }
        prepared.put(resources, raw);
        IUCore.LOGGER.info(
                "[IU/Species] Prepared {} crop and {} bee definitions",
                raw.crops.size(),
                raw.bees.size());
    }

    private static Raw definitionsFor(MinecraftServer server) {



        ResourceManager resources = server.getResourceManager();
        return prepared.computeIfAbsent(resources, SpeciesDataLoader::readDefinitions);
    }

    static Map<Identifier, Integer> assign(
            Map<Identifier, JsonObject> raw,
            Map<Identifier, Integer> prior,
            Map<Identifier, Integer> historical,
            int first) {
        Map<Identifier, Integer> ids = new TreeMap<>(prior);
        Set<Integer> used = new HashSet<>();
        for (var e : historical.entrySet())
            if (!Objects.equals(ids.get(e.getKey()), e.getValue()))
                throw new IllegalArgumentException("Changed legacy species ID: " + e.getKey());
        for (var e : ids.entrySet()) {
            if (e.getValue() < first || e.getValue() > Short.MAX_VALUE || !used.add(e.getValue()))
                throw new IllegalArgumentException("Invalid or duplicate species numeric ID: " + e);


            if (!raw.containsKey(e.getKey()))
                throw new IllegalArgumentException(
                        "Missing previously registered species: " + e.getKey());
        }
        int next = first;
        for (Identifier key : new TreeSet<>(raw.keySet()))
            if (!ids.containsKey(key)) {
                while (used.contains(next)) next++;
                if (next > Short.MAX_VALUE)
                    throw new IllegalArgumentException("Species ID space exhausted");
                ids.put(key, next);
                used.add(next++);
            }
        return Map.copyOf(ids);
    }

    private static int ref(JsonElement e, Map<Identifier, Integer> ids) {
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Species reference must be Identifier: " + e);
        Integer id = ids.get(Identifier.parse(e.getAsString()));
        if (id == null) throw new IllegalArgumentException("Unknown species reference " + e);
        return id;
    }

    private static void refs(JsonObject d, String field, Map<Identifier, Integer> ids) {
        JsonArray out = new JsonArray();
        for (JsonElement e : d.getAsJsonArray(field)) out.add(ref(e, ids));
        d.add(field, out);
    }

    private static Map<Integer, JsonObject> normalize(
            Map<Identifier, JsonObject> raw,
            Map<Identifier, Integer> ids,
            Map<Identifier, Integer> cropIds,
            boolean crop) {
        var historical = historicalIds();
        var historicalIdsForType = crop ? historical.crops : historical.bees;
        Map<Integer, JsonObject> result = new TreeMap<>();
        for (var e : raw.entrySet()) {
            JsonObject d = e.getValue().deepCopy();
            int id = ids.get(e.getKey());
            d.addProperty("id", id);
            d.addProperty("key", e.getKey().toString());

            if (historicalIdsForType.containsKey(e.getKey())
                    && !e.getKey().getPath().equals(d.get("name").getAsString())) {
                throw new IllegalArgumentException("Changed built-in species name " + e.getKey());
            }
            refs(d, "incompatible", ids);
            if (crop) refs(d, "parents", ids);
            else d.addProperty("flower", ref(d.get("flower"), cropIds));
            result.put(id, d);
        }
        return result;
    }

    private static Plan plan(Raw raw, Ids prior) {
        Ids historical = historicalIds();
        Ids ids =
                new Ids(
                        assign(raw.crops, prior.crops, historical.crops, 0),
                        assign(raw.bees, prior.bees, historical.bees, 1));
        Map<Integer, JsonObject> crops = normalize(raw.crops, ids.crops, ids.crops, true),
                bees = normalize(raw.bees, ids.bees, ids.crops, false);
        CropRegistryData.validateDefinitions(crops);
        BeeRegistryData.validate(bees, crops);
        JsonObject snapshot = encodeIds(ids);
        snapshot.add("crop_definitions", encodeRaw(raw.crops));
        snapshot.add("bee_definitions", encodeRaw(raw.bees));
        String wire = snapshot.toString();
        if (wire.getBytes(StandardCharsets.UTF_8).length > MAX_SNAPSHOT_SIZE) {
            throw new IllegalArgumentException(
                    "Species definitions exceed the network snapshot size");
        }
        return new Plan(ids, crops, bees, wire);
    }

    private static Path idFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT)
                .resolve("data/industrialupgrade_species_ids.json");
    }

    private static JsonObject encodeIds(Ids ids) {
        JsonObject root = new JsonObject();
        root.addProperty("format", 1);
        root.add("crop", encodeIdMap(ids.crops));
        root.add("bee", encodeIdMap(ids.bees));
        return root;
    }

    private static JsonObject encodeIdMap(Map<Identifier, Integer> ids) {
        JsonObject o = new JsonObject();
        new TreeMap<>(ids).forEach((k, v) -> o.addProperty(k.toString(), v));
        return o;
    }

    private static Map<Identifier, Integer> decodeIdMap(JsonObject o) {
        Map<Identifier, Integer> m = new TreeMap<>();
        o.entrySet()
                .forEach(
                        e ->
                                m.put(
                                        Identifier.parse(e.getKey()),
                                        e.getValue().getAsBigDecimal().intValueExact()));
        return m;
    }

    private static Ids decodeIds(JsonObject o) {
        if (o.get("format").getAsInt() != 1)
            throw new IllegalArgumentException("Unknown species ID format");
        return new Ids(
                decodeIdMap(o.getAsJsonObject("crop")), decodeIdMap(o.getAsJsonObject("bee")));
    }

    private static Ids loadIds(MinecraftServer server) {
        Path file = idFile(server);
        if (!Files.exists(file)) return historicalIds();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return decodeIds(JsonParser.parseReader(r).getAsJsonObject());
        } catch (IOException | RuntimeException ex) {
            throw new IllegalStateException("Cannot read species IDs " + file, ex);
        }
    }

    private static void saveIds(MinecraftServer server, Ids ids) {
        Path file = idFile(server), tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(tmp, GSON.toJson(encodeIds(ids)), StandardCharsets.UTF_8);
            try {
                Files.move(
                        tmp,
                        file,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot save species IDs " + file, ex);
        }
    }

    private static void publish(Plan p) {
        if (Objects.equals(p, current)) return;
        if (p == null) {
            BeeRegistryData.restoreDefaults();
            CropRegistryData.restoreDefaults();
            current = null;
            return;
        }
        CropRegistryData.install(p.crops);
        BeeRegistryData.install(p.bees);
        current = p;
        IUCore.LOGGER.info("[IU/Species] {} crops, {} bees", p.crops.size(), p.bees.size());
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        startServer(event.getServer());
        CropInit.initBiomes(event.getServer().registryAccess().lookupOrThrow(Registries.BIOME));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            new PacketUpdateSpeciesData(event.getPlayer());
            return;
        }
        MinecraftServer server = event.getPlayerList().getServer();
        if (server == null || !serverActive)
            throw new IllegalStateException("Species registry is not initialized");
        reloadServer(server);
        CropInit.initBiomes(server.registryAccess().lookupOrThrow(Registries.BIOME));
        for (var player : event.getPlayerList().getPlayers()) new PacketUpdateSpeciesData(player);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        stopServer();
    }

    private static synchronized void startServer(MinecraftServer server) {
        Raw raw = definitionsFor(server);
        if (empty(raw) && !Files.exists(idFile(server))) {
            publish(null);
        } else {
            Plan plan = plan(raw, loadIds(server));
            saveIds(server, plan.ids);
            publish(plan);
        }
        serverActive = true;
    }

    private static synchronized void reloadServer(MinecraftServer server) {
        Raw raw = definitionsFor(server);
        if (empty(raw) && current == null) {
            return;
        }
        Plan plan = plan(raw, current == null ? historicalIds() : current.ids);
        if (current == null || !plan.ids.equals(current.ids)) {
            saveIds(server, plan.ids);
        }
        publish(plan);
    }

    private static synchronized void stopServer() {
        publish(null);
        serverActive = false;
    }

    public static synchronized void disconnectClient() {
        if (!serverActive) {
            publish(null);
        }
    }

    private static JsonObject encodeRaw(Map<Identifier, JsonObject> m) {
        JsonObject o = new JsonObject();
        new TreeMap<>(m).forEach((k, v) -> o.add(k.toString(), v));
        return o;
    }

    private static Map<Identifier, JsonObject> decodeRaw(JsonObject o) {
        Map<Identifier, JsonObject> m = new TreeMap<>();
        o.entrySet()
                .forEach(e -> m.put(Identifier.parse(e.getKey()), e.getValue().getAsJsonObject()));
        return Map.copyOf(m);
    }

    public static synchronized String networkSnapshot() {
        return current == null ? "{}" : current.wire;
    }

    public static synchronized void acceptNetworkSnapshot(String json) {
        if (serverActive) return;
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        if (o.isEmpty()) {
            publish(null);
            return;
        }
        Ids ids = decodeIds(o);
        Plan p =
                plan(
                        new Raw(
                                decodeRaw(o.getAsJsonObject("crop_definitions")),
                                decodeRaw(o.getAsJsonObject("bee_definitions"))),
                        ids);
        if (!p.ids.equals(ids))
            throw new IllegalArgumentException("Incomplete server species ID snapshot");
        publish(p);
    }
}
