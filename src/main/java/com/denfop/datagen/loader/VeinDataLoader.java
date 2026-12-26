package com.denfop.datagen.loader;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.space.fakebody.EventHandlerPlanet;
import com.denfop.blocks.Mineral;
import com.denfop.events.WorldSavedDataIU;
import com.denfop.network.packet.PacketUpdateVeinData;
import com.denfop.world.WorldBaseGen;
import com.denfop.world.vein.*;
import com.google.gson.*;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraft.core.registries.BuiltInRegistries;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;

import static com.denfop.items.ItemVeinSensor.dataColors;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID)
public class VeinDataLoader extends net.minecraft.server.packs.resources.SimplePreparableReloadListener<Map<ResourceLocation,
        JsonElement>> {
    private static final Gson GSON = new Gson();
    public static final int FORMAT = 2;

    public static final List<String> LEGACY_KEYS = List.of("magnetite",
            "calaverite",
            "galena",
            "nickelite",
            "pyrite",
            "quartzite",
            "uranite",
            "azurite",
            "rhodonite",
            "alfildit",
            "euxenite",
            "smithsonite",
            "ilmenite",
            "todorokite",
            "ferroaugite",
            "sheelite",
            "iridium",
            "germanite",
            "vanadium",
            "iridosmine",
            "coltan",
            "theophrastite",
            "copper_ore",
            "tin",
            "arsenopyrite",
            "braggite",
            "wolframite",
            "xenotime",
            "tetrahedrite",
            "crocoite",
            "zircon",
            "celestine",
            "fergusonite",
            "fluorapatite",
            "crystal",
            "coal_ore");
    public static volatile Map<ResourceLocation, VeinType> VEIN_DATA = Map.of();
    private static final Map<ResourceManager, Map<ResourceLocation, JsonObject>> prepared = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile ServerLevel world;
    private static volatile CompoundTag metadata = new CompoundTag();
    private static volatile JsonObject wire = new JsonObject();
    private static volatile long registryRevision;

    public static long revision() {
        return registryRevision;
    }

    public VeinDataLoader() {
        super();
    }

    public static ResourceLocation key(String path) {
        return new ResourceLocation(Constants.MOD_ID, path);
    }

    @Override
    protected Map<ResourceLocation, JsonElement> prepare(ResourceManager resources, ProfilerFiller profiler) {
        return DatapackJson.read(resources, "vein");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new VeinDataLoader());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager resources, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonObject> next = normalizeDefinitions(map);
        prepare(next, world == null ? new CompoundTag() : metadata);
        prepared.put(resources, next);
        IUCore.LOGGER.info("[IU/Veins] Prepared {} definitions", next.size());
    }

    private static JsonObject adaptLegacyDefinition(ResourceLocation key, JsonObject source) {
        JsonObject json = source.deepCopy();
        if (!json.has("enabled"))
            json.addProperty("enabled", true);

        JsonElement deposit = json.get("deposit");
        if (deposit != null && deposit.isJsonArray()) {
            JsonArray deposits = deposit.getAsJsonArray();
            if (deposits.size() == 0)
                throw new IllegalArgumentException("deposit array must not be empty");

            for (JsonElement element : deposits)
                readState(element.getAsJsonObject());
            if (deposits.size() > 1) {
                IUCore.LOGGER.warn("[IU/Veins] {}: legacy deposit array has multiple blocks; using the first as before",
                        key);
            }
            json.add("deposit", deposits.get(0).deepCopy());
            deposit = json.get("deposit");
        }
        if (deposit != null && deposit.isJsonObject()) {
            if (!json.has("type"))
                json.addProperty("type", "small");
            if (!json.has("meta"))
                json.addProperty("meta", 0);
            if (!json.has("deposit_meta"))
                json.addProperty("deposit_meta", 0);
        }
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "inputs")) {
            JsonObject ore = element.getAsJsonObject();
            if (!ore.has("chance"))
                ore.addProperty("chance", 100);
            if (!ore.has("meta"))
                ore.addProperty("meta", 0);
        }

        for (JsonElement element : GsonHelper.getAsJsonArray(json, "colors")) {
            JsonObject color = element.getAsJsonObject();
            if (!color.has("color"))
                color.addProperty("color", 0xFAFFFFFF);
        }
        return json;
    }

    private static Map<ResourceLocation, JsonObject> normalizeDefinitions(Map<ResourceLocation, JsonElement> map) {
        Map<ResourceLocation, JsonObject> next = new TreeMap<>();
        for (var entry : map.entrySet()) {
            try {
                JsonObject json = adaptLegacyDefinition(entry.getKey(), entry.getValue().getAsJsonObject());
                if (entry.getKey().getNamespace().equals(Constants.MOD_ID) && entry.getKey().getPath().matches("builtin/\\d{2}_.*"))
                    throw new IllegalArgumentException("Obsolete numbered vein path; use vein/<name>.json: "
                            + entry.getKey());
                GsonHelper.getAsBoolean(json, "enabled");
                GsonHelper.getAsJsonArray(json, "colors");
                VeinType type = parse(entry.getKey(), -1, json);
                next.put(entry.getKey(), normalize(type, json));
            } catch (RuntimeException ex) {
                throw new IllegalArgumentException("Invalid vein definition " + entry.getKey(), ex);
            }
        }
        if (next.isEmpty())
            throw new IllegalStateException("Vein registry cannot be empty");
        return Collections.unmodifiableMap(next);
    }

    private static Map<ResourceLocation, JsonObject> definitionsFor(ServerLevel level) {
        ResourceManager resources = level.getServer().getResourceManager();
        return prepared.computeIfAbsent(resources, manager -> normalizeDefinitions(DatapackJson.read(manager,
                "vein")));
    }

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !Level.OVERWORLD.equals(level.dimension()))
            return;
        initializeWorld(level);
    }

    @SubscribeEvent
    public static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level && Level.OVERWORLD.equals(level.dimension()))
            initializeWorld(level);
    }

    private static void initializeWorld(ServerLevel level) {
        if (world == level)
            return;
        CompoundTag old = new CompoundTag();
        var path = level.getServer().getWorldPath(LevelResource.ROOT).resolve("data").resolve(Constants.MOD_ID
                + ".dat");
        if (Files.exists(path)) {
            try {
                old = level.getDataStorage().readTagFromDisk(Constants.MOD_ID, SharedConstants.getCurrentVersion().getDataVersion()
                        .getVersion()).getCompound("data");
            } catch (IOException ex) {
                throw new IllegalStateException("Cannot read existing vein registry from " + path, ex);
            }
        }
        CompoundTag saved = old.getCompound("vein_registry");
        Plan plan = prepare(definitionsFor(level), saved);
        AlgorithmVein.REGISTRY_LOCK.writeLock().lock();
        try {
            AlgorithmVein.resetForWorld();
            if (old.contains("shells"))
                WorldSavedDataIU.loadShellClusterChunks(old.getCompound("shells"));
            boolean legacy = !saved.contains("map_hash");
            boolean changed = !plan.hash.equals(saved.getString("map_hash")) || !AlgorithmVein.hasOnlyIds(plan.active.values()
                    .stream().map(VeinType::getId).collect(java.util.stream.Collectors.toSet()));
            if (changed)
                AlgorithmVein.rebuildVeinMap(level.getSeed(), plan.active.values());
            else
                AlgorithmVein.reindexShellMap();
            publish(plan);
            metadata = plan.metadata();
            world = level;
            IUCore.LOGGER.info("[IU/Veins] World registry: {} active, map {}", VEIN_DATA.size(), changed ? "rebuilt"
                    : "preserved");
            if (legacy && old.contains("shells"))
                IUCore.LOGGER.warn("[IU/Veins] Legacy map has no definition hash; rebuilt using the active datapack. Historical scanner IDs cannot be verified without saved block IDs.");
        } finally {
            AlgorithmVein.REGISTRY_LOCK.writeLock().unlock();
        }
    }

    public static boolean worldInitialized() {
        return world != null;
    }

    public static CompoundTag savedMetadata() {
        return metadata.copy();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (world == null)
            throw new IllegalStateException("Vein registry is not initialized");
        if (event.getPlayer() != null) {
            new PacketUpdateVeinData(event.getPlayer());
            return;
        }
        Plan plan = prepare(definitionsFor(world), metadata);
        boolean changed = !plan.hash.equals(metadata.getString("map_hash"));
        AlgorithmVein.REGISTRY_LOCK.writeLock().lock();
        try {
            if (changed)
                AlgorithmVein.rebuildVeinMap(world.getSeed(), plan.active.values());
            publish(plan);
            metadata = plan.metadata();
            if (EventHandlerPlanet.data != null)
                EventHandlerPlanet.data.setDirty();
        } finally {
            AlgorithmVein.REGISTRY_LOCK.writeLock().unlock();
        }
        IUCore.LOGGER.info("[IU/Veins] Reload: {} active definitions; map {}", VEIN_DATA.size(), changed ? "rebuilt"
                : "unchanged");
        for (var player : event.getPlayerList().getPlayers())
            new PacketUpdateVeinData(player);
    }

    public static long worldSeed() {
        ServerLevel level = world;
        if (level == null)
            throw new IllegalStateException("Vein registry is not initialized");
        return level.getSeed();
    }

    public static void forceRebuild() {
        if (world == null)
            throw new IllegalStateException("Vein world registry not initialized");
        AlgorithmVein.REGISTRY_LOCK.writeLock().lock();
        try {
            AlgorithmVein.rebuildVeinMap(world.getSeed());
            if (EventHandlerPlanet.data != null)
                EventHandlerPlanet.data.setDirty();
        } finally {
            AlgorithmVein.REGISTRY_LOCK.writeLock().unlock();
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        AlgorithmVein.REGISTRY_LOCK.writeLock().lock();
        try {
            world = null;
            metadata = new CompoundTag();
            AlgorithmVein.resetForWorld();
            clearRegistry();
        } finally {
            AlgorithmVein.REGISTRY_LOCK.writeLock().unlock();
        }
    }

    public static void disconnectClient() {
        AlgorithmVein.REGISTRY_LOCK.writeLock().lock();
        try {
            if (world == null) {
                metadata = new CompoundTag();
                AlgorithmVein.resetForWorld();
                clearRegistry();
            }
        } finally {
            AlgorithmVein.REGISTRY_LOCK.writeLock().unlock();
        }
    }

    private static void clearRegistry() {
        VEIN_DATA = Map.of();
        VeinType.veinTypeMap = Map.of();
        VeinType.maxId = 0;
        WorldBaseGen.veinTypes = new ArrayList<>();
        WorldBaseGen.veinTypes1 = new ArrayList<>();
        WorldBaseGen.blockStateMap = new HashMap<>();
        WorldBaseGen.idToblockStateMap = new HashMap<>();
        WorldBaseGen.id = 0;
        dataColors.clear();
        com.denfop.items.ItemVeinSensor.dataScreenColors.clear();
        wire = new JsonObject();
        registryRevision++;
    }

    private static Plan prepare(Map<ResourceLocation, JsonObject> definitions, CompoundTag previous) {
        if (previous.contains("registry_version") && previous.getInt("registry_version") != FORMAT)
            throw new IllegalStateException("Unsupported vein registry version");
        Map<String, Integer> ids = readIds(previous.getCompound("vein_ids"));
        Map<String, Integer> blockIds = readIds(previous.getCompound("block_ids"));
        for (int i = 0; i < LEGACY_KEYS.size(); i++) {
            String path = LEGACY_KEYS.get(i);
            String k = key(path).toString();
            String obsolete = key(String.format(Locale.ROOT, "builtin/%02d_%s", i, path)).toString();
            Integer old = ids.remove(obsolete);
            if (old != null && old != i)
                throw new IllegalStateException("Invalid historical vein ID for " + obsolete);
            Integer existing = ids.putIfAbsent(k, i);
            if (existing != null && existing != i)
                throw new IllegalStateException("Conflicting vein ID for " + k + "; manual migration required");
        }
        validateIds(ids);
        Map<ResourceLocation, VeinType> active = new LinkedHashMap<>();
        Map<Integer, VeinType> all = new TreeMap<>();
        Map<BlockState, Integer> colors = new HashMap<>();
        JsonObject networkDefs = new JsonObject();
        JsonObject hashDefs = new JsonObject();
        for (var entry : new TreeMap<>(definitions).entrySet()) {
            String k = entry.getKey().toString();
            int id = ids.computeIfAbsent(k, unused -> nextId(ids));
            VeinType type = parse(entry.getKey(), id, entry.getValue());
            all.put(id, type);
            if (GsonHelper.getAsBoolean(entry.getValue(), "enabled")) {
                active.put(entry.getKey(), type);
                JsonObject hash = entry.getValue().deepCopy();
                hash.remove("colors");
                hash.addProperty("int_id", id);
                hashDefs.add(k, hash);
            }
            for (JsonElement element : GsonHelper.getAsJsonArray(entry.getValue(), "colors")) {
                JsonObject c = element.getAsJsonObject();
                colors.put(readState(c), c.get("color").getAsInt());
            }
            JsonObject network = entry.getValue().deepCopy();
            network.addProperty("int_id", id);
            networkDefs.add(k, network);
        }

        for (VeinType type : all.values())
            registerScannerStates(type, blockIds);
        validateIds(blockIds);
        if (active.isEmpty())
            throw new IllegalArgumentException("At least one vein must be enabled");

        Map<Integer, BlockState> states = new TreeMap<>();
        for (var entry : blockIds.entrySet()) {
            try {
                states.put(entry.getValue(), readState(JsonParser.parseString(entry.getKey()).getAsJsonObject()));
            }
            catch (RuntimeException ex) {}
        }
        List<VeinType> list = active.values().stream().sorted(Comparator.comparingInt(VeinType::getId)).toList();
        String hash = digest(hashDefs);
        return new Plan(active, all, list, states, colors, ids, blockIds, hash, networkDefs);
    }

    private static void registerScannerStates(VeinType vein, Map<String, Integer> ids) {
        if (vein.getHeavyOre() != null)
            addScannerState(vein.getHeavyOre().getBlock().defaultBlockState(), ids);
        for (ChanceOre ore : vein.getOres())
            addScannerState(ore.getBlock(), ids);
    }

    private static void addScannerState(BlockState state, Map<String, Integer> ids) {
        JsonObject json = writeState(state);
        String k = GSON.toJson(json);
        ids.computeIfAbsent(k, unused -> nextId(ids));
    }

    private static int nextId(Map<String, Integer> ids) {
        int max = -1;
        for (int id : ids.values())
            max = Math.max(max, id);
        if (max == Integer.MAX_VALUE)
            throw new IllegalStateException("Vein ID space exhausted");
        return max + 1;
    }

    private static Map<String, Integer> readIds(CompoundTag tag) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String k : tag.getAllKeys())
            result.put(k, tag.getInt(k));
        validateIds(result);
        return result;
    }

    private static void validateIds(Map<String, Integer> ids) {
        Set<Integer> used = new HashSet<>();
        for (int value : ids.values())
            if (value < 0 || !used.add(value))
                throw new IllegalStateException("Corrupt vein ID registry");
    }

    private static CompoundTag writeIds(Map<String, Integer> ids) {
        CompoundTag tag = new CompoundTag();
        ids.forEach(tag::putInt);
        return tag;
    }

    private record Plan(Map<ResourceLocation, VeinType> active, Map<Integer, VeinType> all, List<VeinType> list,
            Map<Integer, BlockState> states, Map<BlockState, Integer> colors, Map<String, Integer> ids,
            Map<String, Integer> blockIds, String hash, JsonObject networkDefs) {
        CompoundTag metadata() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("registry_version", FORMAT);
            tag.putInt("count", active.size());
            tag.putInt("next_id", nextId(ids));
            tag.putString("registry_hash", digest(networkDefs));
            tag.putString("map_hash", hash);
            tag.put("vein_ids", writeIds(ids));
            tag.put("block_ids", writeIds(blockIds));
            return tag;
        }
    }

    private static void publish(Plan plan) {
        Map<Block, Integer> reverse = new HashMap<>();
        plan.states.forEach((id, state) -> reverse.putIfAbsent(state.getBlock(), id));
        WorldBaseGen.blockStateMap = new TreeMap<>(plan.states);
        WorldBaseGen.idToblockStateMap = reverse;
        WorldBaseGen.id = nextId(plan.blockIds);
        VeinType.veinTypeMap = Collections.unmodifiableMap(new HashMap<>(plan.all));
        VeinType.maxId = nextId(plan.ids);
        WorldBaseGen.veinTypes = new ArrayList<>(plan.list);
        WorldBaseGen.veinTypes1 = new ArrayList<>();
        dataColors.clear();
        dataColors.putAll(plan.colors);
        com.denfop.items.ItemVeinSensor.dataScreenColors.clear();
        VEIN_DATA = Collections.unmodifiableMap(new LinkedHashMap<>(plan.active));
        JsonObject snapshot = new JsonObject();
        snapshot.addProperty("version", FORMAT);
        snapshot.addProperty("hash", plan.hash);
        snapshot.add("definitions", plan.networkDefs);
        JsonObject ids = new JsonObject();
        plan.ids.forEach(ids::addProperty);
        snapshot.add("ids", ids);
        JsonObject blockIds = new JsonObject();
        plan.blockIds.forEach(blockIds::addProperty);
        snapshot.add("block_ids", blockIds);
        JsonArray colors = new JsonArray();
        plan.colors.forEach((state, color) -> {
            JsonObject c = writeState(state);
            c.addProperty("color", color);
            colors.add(c);
        });
        snapshot.add("colors", colors);
        wire = snapshot;
        registryRevision++;
    }

    public static String networkSnapshot() {
        if (world == null)
            throw new IllegalStateException("Vein registry is not initialized");
        return GSON.toJson(wire);
    }

    public static synchronized void acceptNetworkSnapshot(String payload) {
        if (world != null)
            return;
        JsonObject json = JsonParser.parseString(payload).getAsJsonObject();
        if (json.get("version").getAsInt() != FORMAT)
            throw new IllegalArgumentException("Incompatible vein registry protocol");
        Map<ResourceLocation, JsonObject> definitions = new TreeMap<>();
        json.getAsJsonObject("definitions").entrySet().forEach(e -> {
            JsonObject d = e.getValue().getAsJsonObject().deepCopy();
            d.remove("int_id");
            definitions.put(ResourceLocation.tryParse(e.getKey()), d);
        });
        CompoundTag tag = new CompoundTag();
        for (String section : List.of("ids", "block_ids")) {
            CompoundTag values = new CompoundTag();
            json.getAsJsonObject(section).entrySet().forEach(e -> values.putInt(e.getKey(), e.getValue().getAsInt()));
            tag.put(section.equals("ids") ? "vein_ids" : section, values);
        }
        Plan plan = prepare(definitions, tag);
        if (!plan.ids.equals(readIds(tag.getCompound("vein_ids"))) || !plan.blockIds.equals(readIds(tag.getCompound("block_ids"))))
            throw new IllegalStateException("Incomplete server vein ID snapshot");
        if (!plan.hash.equals(json.get("hash").getAsString()))
            throw new IllegalStateException("Vein registry hash mismatch");
        for (var e : json.getAsJsonObject("definitions").entrySet()) {
            int actual = plan.ids.get(e.getKey());
            if (actual != e.getValue().getAsJsonObject().get("int_id").getAsInt())
                throw new IllegalStateException("Vein ID mismatch: " + e.getKey());
        }
        Map<BlockState, Integer> colors = new HashMap<>();
        for (JsonElement element : json.getAsJsonArray("colors")) {
            JsonObject c = element.getAsJsonObject();
            colors.put(readState(c), c.get("color").getAsInt());
        }
        AlgorithmVein.REGISTRY_LOCK.writeLock().lock();
        try {
            publish(new Plan(plan.active, plan.all, plan.list, plan.states, colors, plan.ids, plan.blockIds,
                    plan.hash, plan.networkDefs));
        }
        finally {
            AlgorithmVein.REGISTRY_LOCK.writeLock().unlock();
        }
    }

    private static String digest(JsonObject json) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(GSON.toJson(json).getBytes(StandardCharsets
                    .UTF_8)));
        }
        catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static JsonObject writeState(BlockState state) {
        JsonObject json = new JsonObject();
        json.addProperty("id", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        JsonObject props = new JsonObject();
        state.getProperties().stream().sorted(Comparator.comparing(Property::getName)).forEach(p -> props.addProperty(p
                .getName(), valueName(state, p)));
        if (props.size() > 0)
            json.add("properties", props);
        return json;
    }

    private static<T extends Comparable<T>> String valueName(BlockState state, Property<T> p) {
        return p.getName(state.getValue(p));
    }

    private static<T extends Comparable<T>> BlockState setProperty(BlockState state, Property<T> p, String value) {
        return state.setValue(p, p.getValue(value).orElseThrow(() -> new IllegalArgumentException("Invalid property "
                + p.getName() + "=" + value)));
    }

    public static BlockState readState(JsonObject json) {
        String name = GsonHelper.getAsString(json, "id");
        ResourceLocation key = ResourceLocation.tryParse(name);
        if (key == null || !BuiltInRegistries.BLOCK.containsKey(key))
            throw new IllegalArgumentException("Unknown block " + name);
        BlockState state = BuiltInRegistries.BLOCK.get(key).defaultBlockState();
        if (json.has("properties"))
            for (var entry : json.getAsJsonObject("properties").entrySet()) {
                Property<?> prop = state.getBlock().getStateDefinition().getProperty(entry.getKey());
                if (prop == null)
                    throw new IllegalArgumentException("Unknown property " + entry.getKey() + " on " + name);
                state = setProperty(state, prop, entry.getValue().getAsString());
            }
        return state;
    }

    private static VeinType parse(ResourceLocation key, int id, JsonObject json) {
        TypeVein size = TypeVein.valueOf(GsonHelper.getAsString(json, "type").toUpperCase(Locale.ROOT));
        List<ChanceOre> ores = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "inputs")) {
            JsonObject e = element.getAsJsonObject();
            int chance = GsonHelper.getAsInt(e, "chance");
            if (chance < 0 || chance > 100)
                throw new IllegalArgumentException("Chance must be 0..100");
            ores.add(new ChanceOre(readState(e), chance, GsonHelper.getAsInt(e, "meta")));
        }
        if (ores.isEmpty())
            throw new IllegalArgumentException("No ores");
        Mineral heavy = null;
        int meta = GsonHelper.getAsInt(json, "meta");
        if (json.has("heavy_ore") && !json.get("heavy_ore").isJsonNull()) {
            JsonObject h = json.getAsJsonObject("heavy_ore");
            Block block = readState(h).getBlock();
            if (!(block instanceof Mineral mineral))
                throw new IllegalArgumentException("heavy_ore must implement the mod mineral API");
            heavy = mineral;
            meta = GsonHelper.getAsInt(h, "meta");
            if (!heavy.getStateMeta(meta).equals(readState(h)))
                throw new IllegalArgumentException("Heavy ore state does not match mineral metadata");
        }
        BlockState deposit = null;
        int depositMeta = GsonHelper.getAsInt(json, "deposit_meta");
        if (json.has("deposit") && !json.get("deposit").isJsonNull()) {
            JsonElement e = json.get("deposit");
            if (!e.isJsonObject())
                throw new IllegalArgumentException("deposit must be a single block state object");
            deposit = readState(e.getAsJsonObject());
        }

        boolean redstoneDeposit = key.equals(key("redstone_ore")) && depositMeta == 36;
        if (deposit == null && !redstoneDeposit) {
            if (!(key.getNamespace().equals(Constants.MOD_ID) && LEGACY_KEYS.contains(key.getPath())))
                throw new IllegalArgumentException("Custom vein requires a deposit block");
            if (depositMeta < 0 || depositMeta >= LEGACY_KEYS.size() || !key.equals(key(LEGACY_KEYS.get(depositMeta))))
                throw new IllegalArgumentException("Invalid legacy deposit meta");
        }
        return new VeinType(key, id, heavy, meta, depositMeta, deposit, size, ores);
    }

    public static JsonObject encodeForDataGen(VeinType vein) {
        if (!net.minecraftforge.data.loading.DatagenModLoader.isRunningDataGen())
            throw new IllegalStateException("Vein generation is DataGen only");
        JsonObject source = new JsonObject();
        source.addProperty("enabled", true);
        source.add("colors", new JsonArray());
        return normalize(vein, source);
    }

    private static JsonObject normalize(VeinType vein, JsonObject source) {
        JsonObject json = new JsonObject();
        json.addProperty("type", vein.getVein().name().toLowerCase(Locale.ROOT));
        json.addProperty("enabled", GsonHelper.getAsBoolean(source, "enabled"));
        json.addProperty("meta", vein.getMeta());
        json.addProperty("deposit_meta", vein.getDeposits_meta());
        if (vein.getHeavyOre() != null) {
            JsonObject heavy = writeState(vein.getHeavyOre().getBlock().defaultBlockState());
            heavy.addProperty("meta", vein.getMeta());
            json.add("heavy_ore", heavy);
        }
        if (vein.getDeposits() != null)
            json.add("deposit", writeState(vein.getDeposits()));
        JsonArray inputs = new JsonArray();
        for (ChanceOre ore : vein.getOres()) {
            JsonObject e = writeState(ore.getBlock());
            e.addProperty("chance", ore.getChance());
            e.addProperty("meta", ore.getMeta());
            inputs.add(e);
        }
        json.add("inputs", inputs);
        JsonArray colors = new JsonArray();
        for (JsonElement e : GsonHelper.getAsJsonArray(source, "colors")) {
            JsonObject c = e.getAsJsonObject();
            JsonObject out = writeState(readState(c));
            out.addProperty("color", GsonHelper.getAsInt(c, "color"));
            colors.add(out);
        }
        json.add("colors", colors);
        return json;
    }
}
