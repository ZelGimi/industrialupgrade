package com.denfop.events;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.pollution.PollutionManager;
import com.denfop.api.pollution.radiation.Radiation;
import com.denfop.api.pollution.radiation.RadiationSystem;
import com.denfop.api.primitive.EnumPrimitive;
import com.denfop.api.primitive.PrimitiveHandler;
import com.denfop.api.space.IBody;
import com.denfop.api.space.SpaceNet;
import com.denfop.api.space.fakebody.*;
import com.denfop.api.vein.common.VeinBase;
import com.denfop.api.vein.common.VeinSurveyEntry;
import com.denfop.api.vein.common.VeinSystem;
import com.denfop.api.vein.gas.GasVeinBase;
import com.denfop.api.vein.gas.GasVeinSystem;
import com.denfop.blockentity.quarry_earth.BlockEntityEarthQuarryController;
import com.denfop.items.relocator.Point;
import com.denfop.items.relocator.RelocatorNetwork;
import com.denfop.render.streak.PlayerStreakInfo;
import com.denfop.world.GenData;
import com.denfop.world.WorldGenGas;
import com.denfop.world.vein.noise.ShellCluster;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Tuple;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.function.Supplier;

import java.awt.*;
import java.util.List;
import java.util.*;

import static com.denfop.api.guidebook.GuideBookCore.uuidGuideMap;
import static com.denfop.world.vein.AlgorithmVein.shellClusterChuncks;
import static com.denfop.world.vein.AlgorithmVein.volcano;

public class WorldSavedDataIU extends SavedData {

    private static final SavedDataType<WorldSavedDataIU> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "world"),
            level -> create(),
            level -> {
                HolderLookup.Provider registries = Objects.requireNonNull(level, "Saved data requires a server level").registryAccess();
                return CompoundTag.CODEC.xmap(tag -> load(tag, registries), data -> data.save(registries));
            });

    private static final String SHELLS_COMPACT = "shellClusterChunksCompact";
    private static final int SHELLS_COMPACT_STRIDE = 4;
    private static final long SLOW_SAVE_WARN_NS = 1_000_000_000L;
    private static final String VEIN_SURVEY_JOURNAL = "vein_survey_journal";
    private static volatile WorldSavedDataIU activeInstance;
    private final Map<UUID, Map<String, VeinSurveyEntry>> veinSurveyJournal = new HashMap<>();

    public int col;
    Level world;
    private CompoundTag tagCompound = new CompoundTag();

    public WorldSavedDataIU() {
        super();

    }



    public static WorldSavedDataIU open(ServerLevel overworld) {
        Path dataDirectory = overworld.getServer().getWorldPath(LevelResource.DATA);
        try {
            return LegacySavedData.open(overworld.getDataStorage(), dataDirectory, TYPE, Constants.MOD_ID + ".dat",
                    tag -> load(tag, overworld.registryAccess()));
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not open Industrial Upgrade world data", exception);
        }
    }

    public static WorldSavedDataIU create() {
        WorldSavedDataIU data = new WorldSavedDataIU();
        activeInstance = data;
        data.bindVeinPersistence();
        return data;
    }


    public static WorldSavedDataIU getActive() {
        return activeInstance;
    }

    private void bindVeinPersistence() {
        if (VeinSystem.system != null) {
            VeinSystem.system.setChangeListener(this::setDirty);
        }
    }

    public static WorldSavedDataIU load(CompoundTag compound, HolderLookup.Provider lookupProvider) {
        WorldSavedDataIU dataIU = new WorldSavedDataIU();
        dataIU.readNBT(compound, lookupProvider);
        return dataIU;
    }

    public static void loadShellClusterChunks(CompoundTag tag) {
        Map<Integer, Map<Integer, Tuple<Color, Integer>>> result = new HashMap<>();

        if (tag.contains("volcano")) {
            ShellCluster cluster = new ShellCluster();
            CompoundTag volcanoTag = tag.getCompoundOrEmpty("volcano");
            cluster.point = new com.denfop.world.vein.noise.Point(volcanoTag.getIntOr("x", 0), volcanoTag.getIntOr("z", 0));
            volcano = cluster;
        } else {
            volcano = null;
        }

        Optional<int[]> compact = tag.getIntArray(SHELLS_COMPACT);
        if (compact.isPresent()) {
            int[] data = compact.get();
            int limit = data.length - (data.length % SHELLS_COMPACT_STRIDE);

            for (int i = 0; i < limit; i += SHELLS_COMPACT_STRIDE) {
                int outerKey = data[i];
                int innerKey = data[i + 1];
                Color color = new Color(data[i + 2], true);
                int value = data[i + 3];

                result.computeIfAbsent(outerKey, key -> new HashMap<>())
                        .put(innerKey, new Tuple<>(color, value));
            }
        } else {
            ListTag outerList = tag.getListOrEmpty("shellClusterChunks");

            for (Tag outerTagEntry : outerList) {
                if (!(outerTagEntry instanceof CompoundTag outerTag)) {
                    continue;
                }
                int outerKey = outerTag.getIntOr("outer", 0);

                Map<Integer, Tuple<Color, Integer>> innerMap = new HashMap<>();
                ListTag innerList = outerTag.getListOrEmpty("innerList");

                for (Tag innerTagEntry : innerList) {
                    if (!(innerTagEntry instanceof CompoundTag innerTag)) {
                        continue;
                    }
                    int innerKey = innerTag.getIntOr("inner", 0);

                    int r = innerTag.getIntOr("r", 0);
                    int g = innerTag.getIntOr("g", 0);
                    int b = innerTag.getIntOr("b", 0);
                    int a = innerTag.getIntOr("a", 0);
                    int value = innerTag.getIntOr("value", 0);

                    Color color = new Color(r, g, b, a);
                    innerMap.put(innerKey, new Tuple<>(color, value));
                }

                result.put(outerKey, innerMap);
            }
        }

        if (!result.isEmpty()) {
            shellClusterChuncks = Collections.unmodifiableMap(result);
        } else {
            shellClusterChuncks = new HashMap<>();
        }
    }

    public static CompoundTag saveShellClusterChunks() {
        CompoundTag tag = new CompoundTag();

        if (volcano != null && volcano.point != null) {
            CompoundTag volcanoTag = new CompoundTag();
            volcanoTag.putInt("x", volcano.point.x);
            volcanoTag.putInt("z", volcano.point.y);
            tag.put("volcano", volcanoTag);
        }

        Map<Integer, Map<Integer, Tuple<Color, Integer>>> shells = shellClusterChuncks == null
                ? Collections.emptyMap()
                : new HashMap<>(shellClusterChuncks);

        int entries = 0;
        for (Map<Integer, Tuple<Color, Integer>> innerMap : shells.values()) {
            if (innerMap != null) {
                entries += innerMap.size();
            }
        }

        int[] compact = new int[entries * SHELLS_COMPACT_STRIDE];
        int index = 0;

        for (Map.Entry<Integer, Map<Integer, Tuple<Color, Integer>>> outer : shells.entrySet()) {
            Map<Integer, Tuple<Color, Integer>> innerMap = outer.getValue();
            if (innerMap == null || innerMap.isEmpty()) {
                continue;
            }

            for (Map.Entry<Integer, Tuple<Color, Integer>> inner : new HashMap<>(innerMap).entrySet()) {
                Tuple<Color, Integer> tuple = inner.getValue();
                if (tuple == null || tuple.getA() == null || tuple.getB() == null) {
                    continue;
                }

                if (index + SHELLS_COMPACT_STRIDE > compact.length) {
                    compact = Arrays.copyOf(compact, compact.length + SHELLS_COMPACT_STRIDE * 1024);
                }

                compact[index++] = outer.getKey();
                compact[index++] = inner.getKey();
                compact[index++] = tuple.getA().getRGB();
                compact[index++] = tuple.getB();
            }
        }

        if (index != compact.length) {
            compact = Arrays.copyOf(compact, index);
        }

        tag.putIntArray(SHELLS_COMPACT, compact);
        return tag;
    }

    private static <T> T timedSection(String name, Supplier<T> supplier) {
        long start = System.nanoTime();
        T result = supplier.get();
        long elapsed = System.nanoTime() - start;
        if (elapsed > SLOW_SAVE_WARN_NS) {
            IUCore.LOGGER.warn("[IU saved-data] Saving section '{}' took {} ms.", name, elapsed / 1_000_000L);
        }
        return result;
    }

    private static void warnSlowSave(long start, CompoundTag compound) {
        long elapsed = System.nanoTime() - start;
        if (elapsed > SLOW_SAVE_WARN_NS) {
            IUCore.LOGGER.warn("[IU saved-data] WorldSavedDataIU.save took {} ms. Keys: {}", elapsed / 1_000_000L, compound.keySet());
        }
    }

    public void readNBT(CompoundTag compound, HolderLookup.Provider lookupProvider) {
        if (VeinSystem.system != null) {
            VeinSystem.system.setChangeListener(null);
        }
        loadVeinSurveyJournal(compound.getCompoundOrEmpty(VEIN_SURVEY_JOURNAL));
        SpaceNet.instance.getFakeSpaceSystem().unload();
        shellClusterChuncks = new HashMap<>();
        if (compound.contains("shells")) {

            loadShellClusterChunks(compound.getCompoundOrEmpty("shells"));
        }
        if (compound.contains("fakePlayers")) {
            ListTag fakePlayersList = compound.getListOrEmpty("fakePlayers");
            for (Tag nbtEntry : fakePlayersList) {
                if (!(nbtEntry instanceof CompoundTag nbt)) {
                    continue;
                }
                UUID name = requiredUuid(nbt, "name");
                ListTag fakesBody = nbt.getListOrEmpty("fakesBody");
                ListTag dataBody = nbt.getListOrEmpty("dataBody");
                final Map<String, Double> map = new HashMap<>();
                for (Tag nbt1Entry : dataBody) {
                    if (!(nbt1Entry instanceof CompoundTag nbt1)) {
                        continue;
                    }
                    CompoundTag nbt2 = nbt1.getCompoundOrEmpty("data");
                    map.put(nbt2.getStringOr("nameBody", ""), nbt2.getDoubleOr("percent", 0.0));
                }
                SpaceNet.instance.getFakeSpaceSystem().addDataBody(name, map);
                List<IFakeBody> fakeBodies = new LinkedList<>();
                for (Tag nbt1Entry : fakesBody) {
                    if (!(nbt1Entry instanceof CompoundTag nbt1)) {
                        continue;
                    }
                    byte id = nbt1.getByteOr("id", (byte) 0);
                    if (id == 0) {
                        FakePlanet fakePlanet = new FakePlanet(nbt1, lookupProvider);
                        fakeBodies.add(fakePlanet);
                        SpaceNet.instance.getFakeSpaceSystem().addFakePlanet(fakePlanet);
                        SpaceNet.instance.getFakeSpaceSystem().getSpaceTable(fakePlanet.getPlayer()).put(fakePlanet.getPlanet(),
                                fakePlanet.getSpaceOperation());
                    }
                    if (id == 1) {
                        FakeSatellite fakePlanet = new FakeSatellite(nbt1, lookupProvider);
                        fakeBodies.add(fakePlanet);
                        SpaceNet.instance.getFakeSpaceSystem().addFakeSatellite(fakePlanet);
                        SpaceNet.instance.getFakeSpaceSystem().getSpaceTable(fakePlanet.getPlayer()).put(fakePlanet.getSatellite(),
                                fakePlanet.getSpaceOperation());
                    }
                    if (id == 2) {
                        FakeAsteroid fakePlanet = new FakeAsteroid(nbt1, lookupProvider);
                        fakeBodies.add(fakePlanet);
                        SpaceNet.instance.getFakeSpaceSystem().addFakeAsteroid(fakePlanet);
                        SpaceNet.instance.getFakeSpaceSystem().getSpaceTable(fakePlanet.getPlayer()).put(fakePlanet.getAsteroid(),
                                fakePlanet.getSpaceOperation());
                    }

                }
                SpaceNet.instance.getFakeSpaceSystem().getBodyMap().put(name, new ArrayList<>(fakeBodies));
            }
        }

        VeinSystem.system.unload();
        if (compound.contains("veins")) {
            ListTag veinsList = compound.getListOrEmpty("veins");
            for (Tag veinTagEntry : veinsList) {
                if (!(veinTagEntry instanceof CompoundTag veinTag)) {
                    continue;
                }
                VeinSystem.system.addVein(veinTag);
            }
        }

        SpaceNet.instance.getColonieNet().unload();
        if (compound.contains("colonies")) {
            ListTag coloniesList = compound.getListOrEmpty("colonies");
            for (Tag colonyTagEntry : coloniesList) {
                if (!(colonyTagEntry instanceof CompoundTag colonyTag)) {
                    continue;
                }
                SpaceNet.instance.getColonieNet().addColony(colonyTag, lookupProvider);
            }
        }

        RadiationSystem.rad_system.clear();
        if (compound.contains("radiations")) {
            ListTag radiationsList = compound.getListOrEmpty("radiations");
            for (Tag radiationTagEntry : radiationsList) {
                if (!(radiationTagEntry instanceof CompoundTag radiationTag)) {
                    continue;
                }
                RadiationSystem.rad_system.addRadiation(radiationTag);
            }
        }
        IUCore.mapStreakInfo.clear();
        if (compound.contains("streaks")) {
            ListTag streaksList = compound.getListOrEmpty("streaks");
            for (Tag streakTagEntry : streaksList) {
                if (!(streakTagEntry instanceof CompoundTag streakTag)) {
                    continue;
                }
                String nick = streakTag.getStringOr("nick", "");
                PlayerStreakInfo streakInfo = new PlayerStreakInfo(streakTag.getCompoundOrEmpty("streak"));
                IUCore.mapStreakInfo.putIfAbsent(nick, streakInfo);
            }
        }
        if (compound.contains("pollution")) {
            CompoundTag pollutionTag = compound.getCompoundOrEmpty("pollution");
            PollutionManager.pollutionManager.loadData(pollutionTag);
        }

        BlockEntityEarthQuarryController.chunkPos.clear();
        if (compound.contains("earth_quarry")) {
            ListTag earthQuarryList = compound.getListOrEmpty("earth_quarry");
            for (Tag chunkTagEntry : earthQuarryList) {
                if (!(chunkTagEntry instanceof CompoundTag chunkTag)) {
                    continue;
                }
                int x = chunkTag.getIntOr("x", 0);
                int z = chunkTag.getIntOr("z", 0);
                BlockEntityEarthQuarryController.chunkPos.add(new ChunkPos(x, z));
            }
        }

        WorldGenGas.gasMap.clear();
        if (compound.contains("gen_gas")) {
            ListTag gasMapList = compound.getListOrEmpty("gen_gas");
            for (Tag gasTagEntry : gasMapList) {
                if (!(gasTagEntry instanceof CompoundTag gasTag)) {
                    continue;
                }
                int x = gasTag.getIntOr("x", 0);
                int z = gasTag.getIntOr("z", 0);
                CompoundTag dataTag = gasTag.getCompoundOrEmpty("data");
                ChunkPos chunk = new ChunkPos(x, z);
                WorldGenGas.gasMap.put(chunk, new GenData(dataTag, chunk));
            }
        }
        PrimitiveHandler.getMapPrimitives().clear();
        if (compound.contains("primitive")) {
            ListTag primitiveList = compound.getListOrEmpty("primitive");

            for (Tag primitiveCompoundEntry : primitiveList) {
                if (!(primitiveCompoundEntry instanceof CompoundTag primitiveCompound)) {
                    continue;
                }
                ListTag playersList = primitiveCompound.getListOrEmpty("listPlayers");
                Map<UUID, Double> playerMap = new HashMap<>();

                for (Tag playerCompoundEntry : playersList) {
                    if (!(playerCompoundEntry instanceof CompoundTag playerCompound)) {
                        continue;
                    }
                    UUID playerUUID = requiredUuid(playerCompound, "uuid");
                    double value = playerCompound.getDoubleOr("value", 0.0);

                    playerMap.put(playerUUID, value);
                }


                EnumPrimitive primitiveType = EnumPrimitive.values()[primitiveCompound.getIntOr("id", 0)];
                PrimitiveHandler.getMapPrimitives().put(primitiveType, playerMap);
            }
        }
        GasVeinSystem.system.unload();
        if (compound.contains("gasvein")) {
            ListTag gasVeinsList = compound.getListOrEmpty("gasvein");
            for (Tag gasVeinTagEntry : gasVeinsList) {
                if (!(gasVeinTagEntry instanceof CompoundTag gasVeinTag)) {
                    continue;
                }
                GasVeinSystem.system.addVein(gasVeinTag);
            }
        }
        RelocatorNetwork.instance.onUnload();
        if (compound.contains("relocator")) {

            CompoundTag tag8 = compound.getCompoundOrEmpty("relocator");


            ListTag nbtTagList = tag8.getListOrEmpty("worldUUID");

            for (Tag tag9Entry : nbtTagList) {
                if (!(tag9Entry instanceof CompoundTag tag9)) {
                    continue;
                }
                ResourceKey<Level> resourceKey = ResourceKey.create(Registries.DIMENSION, Identifier.parse(tag9.getStringOr("id", "")));
                ListTag nbtTagList1 = tag9.getListOrEmpty("listUUID");
                Map<UUID, List<Point>> uuidMap = new HashMap<>();
                for (Tag tag10Entry : nbtTagList1) {
                    if (!(tag10Entry instanceof CompoundTag tag10)) {
                        continue;
                    }
                    if (tag10.contains("listPoint")) {
                        UUID uuid = requiredUuid(tag10, "uuid");
                        ListTag nbtTagList2 = tag10.getListOrEmpty("listPoint");
                        List<Point> points = new LinkedList<>();
                        for (Tag pointTagEntry : nbtTagList2) {
                            if (!(pointTagEntry instanceof CompoundTag pointTag)) {
                                continue;
                            }
                            Point point = new Point(pointTag);
                            points.add(point);
                        }
                        uuidMap.put(uuid, points);
                    }


                    RelocatorNetwork.instance.getWorldDataPoints().put(resourceKey, uuidMap);
                }

            }
        } else {
            compound.put("relocator", new CompoundTag());
        }
        Map<UUID, Map<String, List<String>>> mapData = new HashMap<>();
        uuidGuideMap.clear();
        if (compound.contains("guide_book")) {
            CompoundTag data = compound.getCompoundOrEmpty("guide_book");
            ListTag list = data.getListOrEmpty("list");

            for (Tag data1Entry : list) {
                if (!(data1Entry instanceof CompoundTag data1)) {
                    continue;
                }
                UUID uuid = requiredUuid(data1, "uuid");

                Map<String, List<String>> mapQuest = new HashMap<>();
                ListTag list1 = data1.getListOrEmpty("list");

                for (Tag data2Entry : list1) {
                    if (!(data2Entry instanceof CompoundTag data2)) {
                        continue;
                    }
                    String tab = data2.getStringOr("tab", "");

                    ListTag list2 = data2.getListOrEmpty("list");
                    List<String> names = new ArrayList<>();

                    for (int k = 0; k < list2.size(); k++) {
                        names.add(list2.getStringOr(k, ""));
                    }

                    mapQuest.put(tab, names);
                }

                mapData.put(uuid, mapQuest);
            }
        }
        uuidGuideMap = mapData;
        bindVeinPersistence();
        activeInstance = this;
    }

    private void loadVeinSurveyJournal(CompoundTag journalTag) {
        veinSurveyJournal.clear();
        if (!journalTag.contains("players")) {
            return;
        }
        ListTag players = journalTag.getListOrEmpty("players");
        for (Tag playerTagEntry : players) {
            if (!(playerTagEntry instanceof CompoundTag playerTag)) {
                continue;
            }
            Optional<UUID> playerId = playerTag.read("player", UUIDUtil.CODEC);
            if (playerId.isEmpty()) {
                continue;
            }
            Map<String, VeinSurveyEntry> entries = veinSurveyJournal.computeIfAbsent(playerId.get(), id -> new HashMap<>());
            ListTag entryList = playerTag.getListOrEmpty("entries");
            for (Tag entryTag : entryList) {
                if (!(entryTag instanceof CompoundTag entryCompound)) {
                    continue;
                }
                VeinSurveyEntry entry = VeinSurveyEntry.load(entryCompound);
                VeinSurveyEntry duplicate = entries.putIfAbsent(entry.getId(), entry);
                if (duplicate != null) {
                    duplicate.mergeDiscovery(entry);
                }
            }
        }
    }

    private static UUID requiredUuid(CompoundTag tag, String key) {
        return tag.read(key, UUIDUtil.CODEC)
                .orElseThrow(() -> new IllegalArgumentException("Missing or invalid UUID for " + key));
    }

    private CompoundTag saveVeinSurveyJournal() {
        CompoundTag journal = new CompoundTag();
        ListTag players = new ListTag();
        for (Map.Entry<UUID, Map<String, VeinSurveyEntry>> playerEntry : veinSurveyJournal.entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.store("player", UUIDUtil.CODEC, playerEntry.getKey());
            ListTag entries = new ListTag();
            for (VeinSurveyEntry entry : playerEntry.getValue().values()) {
                entries.add(entry.save());
            }
            playerTag.put("entries", entries);
            players.add(playerTag);
        }
        journal.put("players", players);
        return journal;
    }

    public synchronized void recordSurveyField(UUID playerId, Level level, VeinBase root) {
        recordSurveyField(playerId, level, root, null);
    }


    public synchronized boolean recordSurveyField(UUID playerId, Level level, VeinBase root, String expectedFieldId) {
        if (playerId == null || root == null) return false;
        Map<ChunkPos, VeinSurveyEntry> snapshots = new LinkedHashMap<>();
        VeinSurveyEntry.snapshotField(level, root, snapshots);
        VeinSurveyEntry selected = snapshots.get(root.getChunk());
        if (selected == null || (expectedFieldId != null && !expectedFieldId.equals(selected.getId()))) return false;
        recordSurveySnapshots(playerId, snapshots);
        return true;
    }

    private void recordSurveySnapshots(UUID playerId, Map<ChunkPos, VeinSurveyEntry> snapshots) {
        if (snapshots.isEmpty()) return;
        Map<String, VeinSurveyEntry> entries = veinSurveyJournal.computeIfAbsent(playerId, id -> new HashMap<>());
        Map<String, VeinSurveyEntry> updates = new LinkedHashMap<>();
        for (VeinSurveyEntry snapshot : snapshots.values()) updates.putIfAbsent(snapshot.getId(), snapshot);
        boolean changed = false;
        List<VeinSurveyEntry> oldEntries = new ArrayList<>(entries.values());
        oldEntries.sort(Comparator.comparingLong(VeinSurveyEntry::getDiscoveredAt)
                .thenComparing(VeinSurveyEntry::getId));
        for (VeinSurveyEntry old : oldEntries) {
            VeinSurveyEntry updated = snapshots.get(new ChunkPos(old.getAnchorChunkX(), old.getAnchorChunkZ()));


            if (updated == null || !updated.matchesResource(old)) continue;
            updated.mergeDiscovery(old);
            if (!updated.getId().equals(old.getId())) {
                entries.remove(old.getId());
                changed = true;
            }
        }
        for (VeinSurveyEntry updated : updates.values()) {
            VeinSurveyEntry previous = entries.get(updated.getId());
            if (previous != null) updated.mergeDiscovery(previous);
            if (previous == null || !previous.hasSameStats(updated)
                    || previous.isPinned() != updated.isPinned()
                    || !previous.getLabel().equals(updated.getLabel())
                    || previous.getDiscoveredAt() != updated.getDiscoveredAt()) {
                entries.put(updated.getId(), updated);
                changed = true;
            }
        }
        if (changed) setDirty();
    }

    public synchronized List<VeinSurveyEntry> getSurveyEntries(UUID playerId, Level level) {
        Map<String, VeinSurveyEntry> stored = veinSurveyJournal.get(playerId);
        if (stored == null || stored.isEmpty()) return List.of();
        boolean changed = false;


        List<VeinSurveyEntry> result = new ArrayList<>(stored.size());
        for (Map.Entry<String, VeinSurveyEntry> row : stored.entrySet()) {
            VeinSurveyEntry previous = row.getValue();
            VeinSurveyEntry current = previous;
            if (level != null && Level.OVERWORLD.equals(level.dimension()) && VeinSystem.system != null) {
                VeinBase root = VeinSystem.system.getVein(new ChunkPos(previous.getAnchorChunkX(), previous.getAnchorChunkZ()));
                if (root != VeinSystem.system.getEMPTY() && root.getMaxCol() > 0 && previous.matchesResource(root)) {
                    List<VeinBase> members = VeinSystem.system.getSurveyMembers(level, root.getChunk());
                    VeinSurveyEntry refreshed = VeinSurveyEntry.fromField(root, members, previous, previous.getDiscoveredAt());
                    if (refreshed != null) current = refreshed.withSavedAnchor(previous);
                }
            }
            if (!previous.hasSameStats(current)) {
                row.setValue(current);
                changed = true;
            }
            result.add(current);
        }
        if (changed) setDirty();
        result.sort(Comparator.comparing(VeinSurveyEntry::isPinned).reversed()
                .thenComparing(VeinSurveyEntry::getDiscoveredAt, Comparator.reverseOrder())
                .thenComparingInt(VeinSurveyEntry::getAnchorChunkX)
                .thenComparingInt(VeinSurveyEntry::getAnchorChunkZ)
                .thenComparing(VeinSurveyEntry::getId));
        return List.copyOf(result);
    }

    public synchronized boolean toggleSurveyPin(UUID playerId, String entryId) {
        Map<String, VeinSurveyEntry> entries = veinSurveyJournal.get(playerId);
        if (entries == null) {
            return false;
        }
        VeinSurveyEntry entry = entries.get(entryId);
        if (entry == null) {
            return false;
        }
        entry.setPinned(!entry.isPinned());
        setDirty();
        return true;
    }

    public synchronized boolean setSurveyLabel(UUID playerId, String entryId, String label) {
        Map<String, VeinSurveyEntry> entries = veinSurveyJournal.get(playerId);
        if (entries == null || !entries.containsKey(entryId)) {
            return false;
        }
        entries.get(entryId).setLabel(label);
        setDirty();
        return true;
    }

    public Level getWorld() {
        return world;
    }

    public void setWorld(final Level world) {
        this.world = world;
    }

    public CompoundTag getTagCompound() {

        return this.tagCompound;
    }

    private CompoundTag save(HolderLookup.Provider registries) {
        long saveStart = System.nanoTime();
        CompoundTag compound = new CompoundTag();

        ListTag fakePlayersList = new ListTag();
        for (UUID player : new ArrayList<>(SpaceNet.instance.getFakeSpaceSystem().getBodyMap().keySet())) {
            CompoundTag nbt = new CompoundTag();
            nbt.store("name", UUIDUtil.CODEC, player);
            final List<IFakeBody> list = SpaceNet.instance.getFakeSpaceSystem().getBodyMap().get(
                    player);
            final Map<String, Double> map = SpaceNet.instance.getFakeSpaceSystem().getDataFromUUID(
                    player);
            ListTag fakesBody = new ListTag();
            for (IFakeBody fakeBody : new ArrayList<>(list)) {
                CompoundTag nbt1 = new CompoundTag();
                if (fakeBody instanceof IFakePlanet) {
                    nbt1.putByte("id", (byte) 0);
                }
                if (fakeBody instanceof IFakeSatellite) {
                    nbt1.putByte("id", (byte) 1);
                }
                if (fakeBody instanceof IFakeAsteroid) {
                    nbt1.putByte("id", (byte) 2);
                }
                fakeBody.writeNBTTagCompound(nbt1, registries);
                fakesBody.add(nbt1);
            }
            nbt.put("fakesBody", fakesBody);
            ListTag dataBody = new ListTag();
            for (Map.Entry<String, Double> dataEntry : map.entrySet()) {
                CompoundTag nbt1 = new CompoundTag();
                CompoundTag nbt2 = new CompoundTag();
                nbt2.putString("nameBody",dataEntry.getKey());
                nbt2.putDouble("percent",dataEntry.getValue());
                nbt1.put("data", nbt2);
                dataBody.add(nbt1);
            }
            nbt.put("dataBody", dataBody);
            fakePlayersList.add(nbt);
        }
        compound.put("fakePlayers", fakePlayersList);

        ListTag veinsList = new ListTag();
        for (VeinBase vein : new ArrayList<>(VeinSystem.system.getVeinsList())) {
            veinsList.add(vein.writeTag());
        }
        compound.put("veins", veinsList);
        compound.put(VEIN_SURVEY_JOURNAL, saveVeinSurveyJournal());

        ListTag coloniesList = new ListTag();
        for (UUID player : new ArrayList<>(SpaceNet.instance.getColonieNet().getList())) {
            coloniesList.add(SpaceNet.instance.getColonieNet().writeNBT(new CompoundTag(), player, registries));
        }
        compound.put("colonies", coloniesList);

        ListTag radiationsList = new ListTag();
        for (Radiation radiation : new ArrayList<>(RadiationSystem.rad_system.radiationList)) {
            radiationsList.add(radiation.writeCompound());
        }
        compound.put("radiations", radiationsList);
        ListTag primitive = new ListTag();
        for (Map.Entry<EnumPrimitive, Map<UUID, Double>> entry : new HashMap<>(PrimitiveHandler.getMapPrimitives()).entrySet()) {
            CompoundTag primitives = new CompoundTag();
            ListTag players = new ListTag();
            for (Map.Entry<UUID, Double> entry1 : new HashMap<>(entry.getValue()).entrySet()) {
                CompoundTag player = new CompoundTag();
                player.store("uuid", UUIDUtil.CODEC, entry1.getKey());
                player.putDouble("value", entry1.getValue());
                players.add(player);
            }
            primitives.put("listPlayers", players);
            primitives.putInt("id", entry.getKey().ordinal());
            primitive.add(primitives);
        }
        compound.put("primitive", primitive);

        ListTag streaksList = new ListTag();
        for (Map.Entry<String, PlayerStreakInfo> entry : new HashMap<>(IUCore.mapStreakInfo).entrySet()) {
            CompoundTag streakTag = new CompoundTag();
            streakTag.putString("nick", entry.getKey());
            streakTag.put("streak", entry.getValue().writeNBT());
            streaksList.add(streakTag);
        }
        compound.put("streaks", streaksList);

        compound.put("pollution", timedSection("pollution", () -> PollutionManager.pollutionManager.writeCompound()));

        ListTag earthQuarryList = new ListTag();
        for (ChunkPos chunkPos : new ArrayList<>(BlockEntityEarthQuarryController.chunkPos)) {
            CompoundTag chunkTag = new CompoundTag();
            chunkTag.putInt("x", chunkPos.x());
            chunkTag.putInt("z", chunkPos.z());
            earthQuarryList.add(chunkTag);
        }
        compound.put("earth_quarry", earthQuarryList);

        ListTag gasMapList = new ListTag();
        for (Map.Entry<ChunkPos, GenData> entry : new HashMap<>(WorldGenGas.gasMap).entrySet()) {
            CompoundTag gasTag = new CompoundTag();
            gasTag.putInt("x", entry.getKey().x());
            gasTag.putInt("z", entry.getKey().z());
            gasTag.put("data", entry.getValue().writeNBT());
            gasMapList.add(gasTag);
        }
        compound.put("gen_gas", gasMapList);

        ListTag gasVeinsList = new ListTag();
        for (GasVeinBase gasVein : new ArrayList<>(GasVeinSystem.system.getVeinsList())) {
            gasVeinsList.add(gasVein.writeTag());
        }
        compound.put("gasvein", gasVeinsList);

        final Map<ResourceKey<Level>, Map<UUID, List<Point>>> map = new HashMap<>(RelocatorNetwork.instance.getWorldDataPoints());
        CompoundTag relocatorTag = new CompoundTag();
        ListTag worldListTag = new ListTag();

        for (Map.Entry<ResourceKey<Level>, Map<UUID, List<Point>>> worldEntry : map.entrySet()) {
            CompoundTag worldTag = new CompoundTag();
            worldTag.putString("id", worldEntry.getKey().identifier().toString());
            ListTag uuidListTag = new ListTag();

            for (Map.Entry<UUID, List<Point>> uuidEntry : new HashMap<>(worldEntry.getValue()).entrySet()) {
                CompoundTag uuidTag = new CompoundTag();
                uuidTag.store("uuid", UUIDUtil.CODEC, uuidEntry.getKey());

                ListTag pointsListTag = new ListTag();
                for (Point point : new ArrayList<>(uuidEntry.getValue())) {
                    pointsListTag.add(point.writeToNBT(new CompoundTag()));
                }

                uuidTag.put("listPoint", pointsListTag);
                uuidListTag.add(uuidTag);
            }

            worldTag.put("listUUID", uuidListTag);
            worldListTag.add(worldTag);
        }

        relocatorTag.put("worldUUID", worldListTag);
        compound.put("relocator", relocatorTag);
        final Map<UUID, Map<String, List<String>>> mapData = new HashMap<>(uuidGuideMap);
        if (!mapData.isEmpty()) {
            CompoundTag data = new CompoundTag();
            ListTag list = new ListTag();
            for (Map.Entry<UUID, Map<String, List<String>>> entry : mapData.entrySet()) {
                CompoundTag data1 = new CompoundTag();
                data1.store("uuid", UUIDUtil.CODEC, entry.getKey());
                ListTag list1 = new ListTag();
                Map<String, List<String>> mapQuest = entry.getValue();
                for (Map.Entry<String, List<String>> quest : new HashMap<>(mapQuest).entrySet()) {
                    CompoundTag data2 = new CompoundTag();
                    data2.putString("tab", quest.getKey());
                    ListTag list2 = new ListTag();
                    new ArrayList<>(quest.getValue()).forEach(name -> list2.add(StringTag.valueOf(name)));
                    data2.put("list", list2);
                    list1.add(data2);
                }
                data1.put("list", list1);
                list.add(data1);
            }
            data.put("list", list);
            compound.put("guide_book", data);
        }
        compound.put("shells", timedSection("shells", WorldSavedDataIU::saveShellClusterChunks));
        this.tagCompound = compound;
        warnSlowSave(saveStart, compound);
        IUCore.LOGGER.warn("[IU saved-data] Saving section successes.");
        return compound;
    }

}
