package com.denfop.events;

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
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.function.Supplier;

import javax.annotation.Nonnull;
import java.awt.*;
import java.util.List;
import java.util.*;

import static com.denfop.api.guidebook.GuideBookCore.uuidGuideMap;
import static com.denfop.world.vein.AlgorithmVein.shellClusterChuncks;
import static com.denfop.world.vein.AlgorithmVein.volcano;

public class WorldSavedDataIU extends SavedData {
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
        WorldSavedDataIU dataIU = create();
        dataIU.readNBT(compound, lookupProvider);
        return dataIU;
    }

    public static void loadShellClusterChunks(CompoundTag tag) {
        Map<Integer, Map<Integer, Tuple<Color, Integer>>> result = new HashMap<>();

        if (tag.contains("volcano")) {
            ShellCluster cluster = new ShellCluster();
            CompoundTag volcanoTag = tag.getCompound("volcano");
            cluster.point = new com.denfop.world.vein.noise.Point(volcanoTag.getInt("x"), volcanoTag.getInt("z"));
            volcano = cluster;
        } else {
            volcano = null;
        }

        if (tag.contains(SHELLS_COMPACT)) {
            int[] data = tag.getIntArray(SHELLS_COMPACT);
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
            ListTag outerList = tag.getList("shellClusterChunks", 10);

            for (int i = 0; i < outerList.size(); i++) {
                CompoundTag outerTag = outerList.getCompound(i);
                int outerKey = outerTag.getInt("outer");

                Map<Integer, Tuple<Color, Integer>> innerMap = new HashMap<>();
                ListTag innerList = outerTag.getList("innerList", 10);

                for (int j = 0; j < innerList.size(); j++) {
                    CompoundTag innerTag = innerList.getCompound(j);
                    int innerKey = innerTag.getInt("inner");

                    int r = innerTag.getInt("r");
                    int g = innerTag.getInt("g");
                    int b = innerTag.getInt("b");
                    int a = innerTag.getInt("a");
                    int value = innerTag.getInt("value");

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

    private static<T> T timedSection(String name, Supplier<T> supplier) {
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
            IUCore.LOGGER.warn("[IU saved-data] WorldSavedDataIU.save took {} ms. Keys: {}", elapsed / 1_000_000L,
                    compound.getAllKeys());
        }
    }

    public void readNBT(CompoundTag compound, HolderLookup.Provider lookupProvider) {
        if (VeinSystem.system != null) {
            VeinSystem.system.setChangeListener(null);
        }
        activeInstance = this;
        loadVeinSurveyJournal(compound.getCompound(VEIN_SURVEY_JOURNAL));
        SpaceNet.instance.getFakeSpaceSystem().unload();
        if (!com.denfop.datagen.loader.VeinDataLoader.worldInitialized()) {
            shellClusterChuncks = new HashMap<>();
            volcano = null;
            if (compound.contains("shells"))
                loadShellClusterChunks(compound.getCompound("shells"));
        }
        if (compound.contains("fakePlayers")) {
            ListTag fakePlayersList = compound.getList("fakePlayers", 10);
            for (int i = 0; i < fakePlayersList.size(); i++) {
                CompoundTag nbt = fakePlayersList.getCompound(i);
                UUID name = nbt.getUUID("name");
                ListTag fakesBody = nbt.getList("fakesBody", 10);
                ListTag dataBody = nbt.getList("dataBody", 10);
                final Map<String, Double> map = new HashMap<>();
                for (int ii = 0; ii < dataBody.size(); ii++) {
                    CompoundTag nbt1 = dataBody.getCompound(ii);
                    CompoundTag nbt2 = nbt1.getCompound("data");
                    map.put(nbt2.getString("nameBody"), nbt2.getDouble("percent"));
                }
                SpaceNet.instance.getFakeSpaceSystem().addDataBody(name, map);
                List<IFakeBody> fakeBodies = new LinkedList<>();
                for (int ii = 0; ii < fakesBody.size(); ii++) {
                    CompoundTag nbt1 = fakesBody.getCompound(ii);
                    byte id = nbt1.getByte("id");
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
            ListTag veinsList = compound.getList("veins", 10);
            for (int i = 0; i < veinsList.size(); i++) {
                CompoundTag veinTag = veinsList.getCompound(i);
                VeinSystem.system.addVein(veinTag);
            }
        }

        SpaceNet.instance.getColonieNet().unload();
        if (compound.contains("colonies")) {
            ListTag coloniesList = compound.getList("colonies", 10);
            for (int i = 0; i < coloniesList.size(); i++) {
                CompoundTag colonyTag = coloniesList.getCompound(i);
                SpaceNet.instance.getColonieNet().addColony(colonyTag, lookupProvider);
            }
        }

        RadiationSystem.rad_system.clear();
        if (compound.contains("radiations")) {
            ListTag radiationsList = compound.getList("radiations", 10);
            for (int i = 0; i < radiationsList.size(); i++) {
                CompoundTag radiationTag = radiationsList.getCompound(i);
                RadiationSystem.rad_system.addRadiation(radiationTag);
            }
        }
        IUCore.mapStreakInfo.clear();
        if (compound.contains("streaks")) {
            ListTag streaksList = compound.getList("streaks", 10);
            for (int i = 0; i < streaksList.size(); i++) {
                CompoundTag streakTag = streaksList.getCompound(i);
                String nick = streakTag.getString("nick");
                PlayerStreakInfo streakInfo = new PlayerStreakInfo(streakTag.getCompound("streak"));
                IUCore.mapStreakInfo.putIfAbsent(nick, streakInfo);
            }
        }
        if (compound.contains("pollution")) {
            CompoundTag pollutionTag = compound.getCompound("pollution");
            PollutionManager.pollutionManager.loadData(pollutionTag);
        }

        BlockEntityEarthQuarryController.chunkPos.clear();
        if (compound.contains("earth_quarry")) {
            ListTag earthQuarryList = compound.getList("earth_quarry", 10);
            for (int i = 0; i < earthQuarryList.size(); i++) {
                CompoundTag chunkTag = earthQuarryList.getCompound(i);
                int x = chunkTag.getInt("x");
                int z = chunkTag.getInt("z");
                BlockEntityEarthQuarryController.chunkPos.add(new ChunkPos(x, z));
            }
        }

        WorldGenGas.gasMap.clear();
        if (compound.contains("gen_gas")) {
            ListTag gasMapList = compound.getList("gen_gas", 10);
            for (int i = 0; i < gasMapList.size(); i++) {
                CompoundTag gasTag = gasMapList.getCompound(i);
                int x = gasTag.getInt("x");
                int z = gasTag.getInt("z");
                CompoundTag dataTag = gasTag.getCompound("data");
                WorldGenGas.gasMap.put(new ChunkPos(x, z), new GenData(dataTag));
            }
        }
        PrimitiveHandler.getMapPrimitives().clear();
        if (compound.contains("primitive")) {
            ListTag primitiveList = compound.getList("primitive", 10);

            for (int i = 0; i < primitiveList.size(); i++) {
                CompoundTag primitiveCompound = primitiveList.getCompound(i);
                ListTag playersList = primitiveCompound.getList("listPlayers", 10);
                Map<UUID, Double> playerMap = new HashMap<>();

                for (int j = 0; j < playersList.size(); j++) {
                    CompoundTag playerCompound = playersList.getCompound(j);
                    UUID playerUUID = playerCompound.getUUID("uuid");
                    double value = playerCompound.getDouble("value");

                    playerMap.put(playerUUID, value);
                }

                EnumPrimitive primitiveType = EnumPrimitive.values()[primitiveCompound.getInt("id")];
                PrimitiveHandler.getMapPrimitives().put(primitiveType, playerMap);
            }
        }
        GasVeinSystem.system.unload();
        if (compound.contains("gasvein")) {
            ListTag gasVeinsList = compound.getList("gasvein", 10);
            for (int i = 0; i < gasVeinsList.size(); i++) {
                CompoundTag gasVeinTag = gasVeinsList.getCompound(i);
                GasVeinSystem.system.addVein(gasVeinTag);
            }
        }
        RelocatorNetwork.instance.onUnload();
        if (compound.contains("relocator")) {
            CompoundTag tag8 = compound.getCompound("relocator");

            ListTag nbtTagList = tag8.getList("worldUUID", 10);

            for (int i = 0; i < nbtTagList.size(); i++) {
                CompoundTag tag9 = nbtTagList.getCompound(i);
                ResourceKey<Level> resourceKey = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag9.getString("id")));
                ListTag nbtTagList1 = tag9.getList("listUUID", 10);
                Map<UUID, List<Point>> uuidMap = new HashMap<>();
                for (int j = 0; j < nbtTagList1.size(); j++) {
                    CompoundTag tag10 = nbtTagList1.getCompound(j);
                    if (tag10.contains("listPoint")) {
                        UUID uuid = tag10.getUUID("uuid");
                        ListTag nbtTagList2 = tag10.getList("listPoint", 10);
                        List<Point> points = new LinkedList<>();
                        for (int k = 0; k < nbtTagList2.size(); k++) {
                            CompoundTag pointTag = nbtTagList2.getCompound(k);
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
            CompoundTag data = compound.getCompound("guide_book");
            ListTag list = data.getList("list", 10);

            for (int i = 0; i < list.size(); i++) {
                CompoundTag data1 = list.getCompound(i);
                UUID uuid = data1.getUUID("uuid");

                Map<String, List<String>> mapQuest = new HashMap<>();
                ListTag list1 = data1.getList("list", 10);

                for (int j = 0; j < list1.size(); j++) {
                    CompoundTag data2 = list1.getCompound(j);
                    String tab = data2.getString("tab");

                    ListTag list2 = data2.getList("list", 8);
                    List<String> names = new ArrayList<>();

                    for (int k = 0; k < list2.size(); k++) {
                        names.add(list2.getString(k));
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
        if (!journalTag.contains("players", 9)) {
            return;
        }
        ListTag players = journalTag.getList("players", 10);
        for (int i = 0; i < players.size(); i++) {
            CompoundTag playerTag = players.getCompound(i);
            if (!playerTag.hasUUID("player")) {
                continue;
            }
            UUID playerId = playerTag.getUUID("player");
            Map<String, VeinSurveyEntry> entries = veinSurveyJournal.computeIfAbsent(playerId, id -> new HashMap<>());
            ListTag entryList = playerTag.getList("entries", 10);
            for (int j = 0; j < entryList.size(); j++) {
                VeinSurveyEntry entry = VeinSurveyEntry.load(entryList.getCompound(j));
                if (!entry.getId().isBlank()) {
                    VeinSurveyEntry duplicate = entries.putIfAbsent(entry.getId(), entry);
                    if (duplicate != null) {
                        duplicate.mergeDiscovery(entry);
                    }
                }
            }
            if (!entries.isEmpty()) {
                veinSurveyJournal.put(playerId, entries);
            }
        }
    }

    private CompoundTag saveVeinSurveyJournal() {
        CompoundTag journal = new CompoundTag();
        ListTag players = new ListTag();
        for (Map.Entry<UUID, Map<String, VeinSurveyEntry>> playerEntry : veinSurveyJournal.entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID("player", playerEntry.getKey());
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

    public synchronized int getSurveyEntryCount(UUID playerId) {
        Map<String, VeinSurveyEntry> entries = veinSurveyJournal.get(playerId);
        return entries == null ? 0 : entries.size();
    }

    public synchronized void recordSurveyField(UUID playerId, Level level, VeinBase root) {
        recordSurveyField(playerId, level, root, null);
    }

    public synchronized boolean recordSurveyField(UUID playerId, Level level, VeinBase root, String expectedFieldId) {
        if (playerId == null || root == null)
            return false;
        Map<ChunkPos, VeinSurveyEntry> snapshots = new java.util.LinkedHashMap<>();
        VeinSurveyEntry.snapshotField(level, root, snapshots);
        VeinSurveyEntry selected = snapshots.get(root.getChunk());
        if (selected == null || (expectedFieldId != null && !expectedFieldId.equals(selected.getId())))
            return false;
        recordSurveySnapshots(playerId, snapshots);
        return true;
    }

    public synchronized void recordSurveyArea(UUID playerId, Level level, ChunkPos center) {
        if (playerId == null || center == null)
            return;
        recordSurveySnapshots(playerId, VeinSurveyEntry.snapshotArea(level, center));
    }

    private void recordSurveySnapshots(UUID playerId, Map<ChunkPos, VeinSurveyEntry> snapshots) {
        if (snapshots.isEmpty())
            return;
        Map<String, VeinSurveyEntry> entries = veinSurveyJournal.computeIfAbsent(playerId, id -> new HashMap<>());
        Map<String, VeinSurveyEntry> updates = new java.util.LinkedHashMap<>();
        for (VeinSurveyEntry snapshot : snapshots.values())
            updates.putIfAbsent(snapshot.getId(), snapshot);
        boolean changed = false;
        List<VeinSurveyEntry> oldEntries = new ArrayList<>(entries.values());
        oldEntries.sort(java.util.Comparator.comparingLong(VeinSurveyEntry::getDiscoveredAt)
                .thenComparing(VeinSurveyEntry::getId));
        for (VeinSurveyEntry old : oldEntries) {
            VeinSurveyEntry updated = snapshots.get(new ChunkPos(old.getAnchorChunkX(), old.getAnchorChunkZ()));

            if (updated == null || !updated.matchesResource(old))
                continue;
            updated.mergeDiscovery(old);
            if (!updated.getId().equals(old.getId())) {
                entries.remove(old.getId());
                changed = true;
            }
        }
        for (VeinSurveyEntry updated : updates.values()) {
            VeinSurveyEntry previous = entries.get(updated.getId());
            if (previous != null)
                updated.mergeDiscovery(previous);
            if (previous == null || !previous.hasSameStats(updated)
                    || previous.isPinned() != updated.isPinned()
                    || !previous.getLabel().equals(updated.getLabel())
                    || previous.getDiscoveredAt() != updated.getDiscoveredAt()) {
                entries.put(updated.getId(), updated);
                changed = true;
            }
        }
        if (changed)
            setDirty();
    }

    public synchronized List<VeinSurveyEntry> getSurveyEntries(UUID playerId, Level level) {
        Map<String, VeinSurveyEntry> stored = veinSurveyJournal.get(playerId);
        if (stored == null || stored.isEmpty())
            return List.of();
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
                    if (refreshed != null)
                        current = refreshed.withSavedAnchor(previous);
                }
            }
            if (!previous.hasSameStats(current)) {
                row.setValue(current);
                changed = true;
            }
            result.add(current);
        }
        if (changed)
            setDirty();
        result.sort(java.util.Comparator.comparing(VeinSurveyEntry::isPinned).reversed()
                .thenComparing(VeinSurveyEntry::getDiscoveredAt, java.util.Comparator.reverseOrder())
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

    @Nonnull
    @Override
    public CompoundTag save(@Nonnull CompoundTag compound, HolderLookup.Provider p_323640_) {
        long saveStart = System.nanoTime();
        compound = new CompoundTag();

        ListTag fakePlayersList = new ListTag();
        for (UUID player : new ArrayList<>(SpaceNet.instance.getFakeSpaceSystem().getBodyMap().keySet())) {
            CompoundTag nbt = new CompoundTag();
            nbt.putUUID("name", player);
            final List<IFakeBody> list = SpaceNet.instance.getFakeSpaceSystem().getBodyMap().get(
                    player);
            final Map<String, Double> map = SpaceNet.instance.getFakeSpaceSystem().getDataFromUUID(
                    player);
            ListTag fakesBody = new ListTag();
            for (IFakeBody fakeBody : new ArrayList<>(list)) {
                CompoundTag nbt1 = new CompoundTag();
                if (fakeBody instanceof IFakePlanet) {
                    nbt1.putByte("id",(byte) 0);
                }
                if (fakeBody instanceof IFakeSatellite) {
                    nbt1.putByte("id",(byte) 1);
                }
                if (fakeBody instanceof IFakeAsteroid) {
                    nbt1.putByte("id",(byte) 2);
                }
                fakeBody.writeNBTTagCompound(nbt1, p_323640_);
                fakesBody.add(nbt1);
            }
            nbt.put("fakesBody", fakesBody);
            ListTag dataBody = new ListTag();
            for (Map.Entry<String, Double> dataEntry : map.entrySet()) {
                CompoundTag nbt1 = new CompoundTag();
                CompoundTag nbt2 = new CompoundTag();
                nbt2.putString("nameBody", dataEntry.getKey());
                nbt2.putDouble("percent", dataEntry.getValue());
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
            coloniesList.add(SpaceNet.instance.getColonieNet().writeNBT(new CompoundTag(), player, p_323640_));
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
                player.putUUID("uuid", entry1.getKey());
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

        compound.put("pollution", timedSection("pollution",() -> PollutionManager.pollutionManager.writeCompound()));

        ListTag earthQuarryList = new ListTag();
        for (ChunkPos chunkPos : new ArrayList<>(BlockEntityEarthQuarryController.chunkPos)) {
            CompoundTag chunkTag = new CompoundTag();
            chunkTag.putInt("x", chunkPos.x);
            chunkTag.putInt("z", chunkPos.z);
            earthQuarryList.add(chunkTag);
        }
        compound.put("earth_quarry", earthQuarryList);

        ListTag gasMapList = new ListTag();
        for (Map.Entry<ChunkPos, GenData> entry : new HashMap<>(WorldGenGas.gasMap).entrySet()) {
            CompoundTag gasTag = new CompoundTag();
            gasTag.putInt("x", entry.getKey().x);
            gasTag.putInt("z", entry.getKey().z);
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
            worldTag.putString("id", worldEntry.getKey().location().toString());
            ListTag uuidListTag = new ListTag();

            for (Map.Entry<UUID, List<Point>> uuidEntry : new HashMap<>(worldEntry.getValue()).entrySet()) {
                CompoundTag uuidTag = new CompoundTag();
                uuidTag.putUUID("uuid", uuidEntry.getKey());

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
                data1.putUUID("uuid", entry.getKey());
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
        com.denfop.world.vein.AlgorithmVein.REGISTRY_LOCK.readLock().lock();
        try {
            compound.put("vein_registry", com.denfop.datagen.loader.VeinDataLoader.savedMetadata());
            compound.put("shells", timedSection("shells", WorldSavedDataIU::saveShellClusterChunks));
        } finally {
            com.denfop.world.vein.AlgorithmVein.REGISTRY_LOCK.readLock().unlock();
        }
        this.tagCompound = compound;
        warnSlowSave(saveStart, compound);
        IUCore.LOGGER.warn("[IU saved-data] Saving section successes.");
        return compound;
    }
}
