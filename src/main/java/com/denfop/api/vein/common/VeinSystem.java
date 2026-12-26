package com.denfop.api.vein.common;

import com.denfop.config.ModConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;


public class VeinSystem implements VeinBaseSystem {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long FIELD_RANDOM_MULTIPLIER = 0x9E3779B97F4A7C15L;
    private static final long META_RANDOM_SALT = 0x5DEECE66DL;

    public static VeinBaseSystem system;
    public static final VeinBase EMPTY = new VeinBase(
            Type.EMPTY, 0, new ChunkPos(999999999, 999999999));

    private final List<VeinBase> list;
    private final List<ChunkPos> chunkPos;
    private final Map<ChunkPos, VeinBase> chunkPosVeinMap;
    private long worldSeed;
    private boolean worldSeedInitialized;
    private Runnable changeListener = () -> { };

    public VeinSystem() {
        system = this;
        this.list = new ArrayList<>();
        this.chunkPos = new ArrayList<>();
        this.chunkPosVeinMap = new HashMap<>();
        this.worldSeed = 0L;
        this.worldSeedInitialized = false;
    }

    @Override
    public VeinBase getEMPTY() {
        return EMPTY;
    }


    public static Type getDebugFieldType(long seed, VeinFieldMask.Profile profile, int localFieldId) {
        if (localFieldId <= 0) {
            return Type.EMPTY;
        }
        if (VeinFieldMask.isDenseField(profile, localFieldId)) {
            return VeinFieldMask.getDenseFieldType(profile, localFieldId);
        }
        Random fieldRandom = new Random(mix64(seed
                ^ profile.getSalt()
                ^ ((long) localFieldId * FIELD_RANDOM_MULTIPLIER)));
        return resolveFieldType(profile, fieldRandom);
    }

    @Override
    public List<ChunkPos> getChunkPos() {
        return chunkPos;
    }

    @Override
    public List<VeinBase> getVeinsList() {
        return this.list;
    }

    @Override
    public synchronized void setChangeListener(Runnable listener) {
        this.changeListener = listener == null ? () -> { } : listener;
        for (VeinBase vein : list) {
            vein.setChangeListener(this::notifyChanged);
        }
    }

    private void notifyChanged() {
        changeListener.run();
    }

    @Override
    public synchronized void addVein(LevelChunk chunk, BlockPos pos) {
        initializeSeed(chunk.getLevel());
        ChunkPos chunkPosition = chunk.getPos();
        VeinBase existing = chunkPosVeinMap.get(chunkPosition);
        if (existing != null) {
            if (existing.getFieldKey() >= 0
                    && existing.getGenerationVersion() < VeinBase.CURRENT_GENERATION_VERSION) {
                getFieldMembers(chunk.getLevel(), chunkPosition);
            }
            return;
        }


        VeinFieldMask.Profile profile = getSurfaceProfile(chunk);
        VeinFieldMask.Cell cell = VeinFieldMask.getCell(worldSeed, profile, chunkPosition);
        VeinBase vein = createVein(chunkPosition, profile, cell);
        register(vein);
    }

    private static VeinFieldMask.Profile getSurfaceProfile(LevelChunk chunk) {
        Level level = chunk.getLevel();
        ChunkPos pos = chunk.getPos();
        int y = Math.max(level.getMinY(), Math.min(level.getMaxY(),
                chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8) - 1));
        Holder<Biome> biome = level.getBiome(new BlockPos(pos.getMinBlockX() + 8, y, pos.getMinBlockZ() + 8));
        return VeinFieldMask.Profile.fromBiome(biome);
    }

    @Override
    public synchronized void addVein(CompoundTag tag) {
        VeinBase vein = new VeinBase(tag);
        if (!chunkPosVeinMap.containsKey(vein.getChunk())) {
            register(vein);
        }
    }

    @Override
    public synchronized VeinBase getVein(ChunkPos pos) {
        return this.chunkPosVeinMap.getOrDefault(pos, EMPTY);
    }

    @Override
    public synchronized List<VeinBase> getSurveyMembers(Level level, ChunkPos origin) {
        VeinBase root = chunkPosVeinMap.get(origin);
        if (root == null || root == EMPTY || root.getType() == Type.EMPTY || root.getMaxCol() <= 0) {
            return List.of();
        }

        if (root.getFieldKey() < 0 || level == null || !Level.OVERWORLD.equals(level.dimension())) {
            return List.of(root);
        }
        if (!(level instanceof ServerLevel server)) {
            return List.of(root);
        }
        List<VeinBase> members = new ArrayList<>();
        for (ChunkPos pos : VeinFieldMask.getFieldChunks(server.getSeed(), root.getFieldKey(), origin)) {
            VeinBase member = chunkPosVeinMap.get(pos);
            if (VeinSurveyEntry.sameResourceMember(root, member) && member.getMaxCol() > 0) {
                members.add(member);
            }
        }
        if (!members.contains(root)) members.add(root);
        return members;
    }

    @Override
    public synchronized List<VeinBase> getFieldMembers(Level level, ChunkPos origin) {
        initializeSeed(level);
        VeinBase root = this.chunkPosVeinMap.get(origin);
        if (root == null || root == EMPTY) {
            return List.of();
        }

        if (root.getFieldKey() < 0) {
            return getLegacyNearbyMembers(root, origin);
        }

        VeinFieldMask.Profile profile = VeinFieldMask.profileFromFieldKey(root.getFieldKey());
        VeinFieldMask.Cell originCell = VeinFieldMask.getFieldCell(worldSeed, root.getFieldKey(), origin);
        if (!originCell.isField() || originCell.getFieldKey(profile) != root.getFieldKey()) {
            return List.of(root);
        }

        List<ChunkPos> fieldChunks = VeinFieldMask.getFieldChunks(worldSeed, root.getFieldKey(), origin);
        if (fieldChunks.isEmpty()) {
            return List.of(root);
        }

        List<VeinBase> storedMembers = new ArrayList<>(fieldChunks.size());
        for (ChunkPos chunk : fieldChunks) {
            VeinBase stored = chunkPosVeinMap.get(chunk);
            if (stored != null && stored.getFieldKey() == root.getFieldKey()) {
                storedMembers.add(stored);
            }
        }

        int localFieldId = VeinFieldMask.localFieldIdFromKey(root.getFieldKey());
        Type expectedType = getDebugFieldType(worldSeed, profile, localFieldId);
        boolean typeMismatch = storedMembers.stream().anyMatch(v -> v.getType() != expectedType);
        if (typeMismatch) {
            LOGGER.info("Synchronizing saved vein field {} to predicted type {} ({} stored chunks). "
                            + "Remaining amount ratios will be preserved.",
                    root.getFieldKey(), expectedType, storedMembers.size());
        }

        List<VeinBase> members = new ArrayList<>(fieldChunks.size());
        for (ChunkPos chunk : fieldChunks) {
            VeinFieldMask.Cell cell = VeinFieldMask.getFieldCell(worldSeed, root.getFieldKey(), chunk);
            if (!cell.isField() || cell.getFieldKey(profile) != root.getFieldKey()) {
                continue;
            }

            VeinBase vein = chunkPosVeinMap.get(chunk);
            if (vein == null) {


                if (!(level instanceof ServerLevel serverLevel)) continue;
                VeinFieldMask.Cell current = VeinFieldMask.getCell(worldSeed, profile, chunk);
                if (!current.isField() || current.getFieldKey(profile) != root.getFieldKey()) continue;
                LevelChunk actualChunk = serverLevel.getChunkSource().getChunkNow(chunk.x(), chunk.z());
                if (actualChunk == null) continue;
                VeinFieldMask.Profile actualProfile = getSurfaceProfile(actualChunk);
                if (actualProfile != profile) {

                    register(createVein(chunk, actualProfile, VeinFieldMask.getCell(worldSeed, actualProfile, chunk)));
                    continue;
                }
                vein = createVein(chunk, profile, current, expectedType);
                register(vein);
            } else if (vein.getFieldKey() != root.getFieldKey()) {
                continue;
            } else if (typeMismatch && vein.getType() != expectedType) {
                VeinBase regenerated = createVein(chunk, profile, cell, expectedType);
                int oldCol = vein.getCol();
                int oldMaxCol = vein.getMaxCol();
                int migratedCol;
                if (oldMaxCol > 0) {
                    double remainingRatio = Math.max(0.0D,
                            Math.min(1.0D, oldCol / (double) oldMaxCol));
                    migratedCol = (int) Math.round(regenerated.getMaxCol() * remainingRatio);
                } else if (oldCol == 0) {
                    migratedCol = regenerated.getMaxCol();
                } else {
                    migratedCol = Math.min(oldCol, regenerated.getMaxCol());
                }
                regenerated.setCol(migratedCol);
                vein.applyGeneratedData(regenerated);
            } else if (vein.getGenerationVersion() < VeinBase.CURRENT_GENERATION_VERSION) {
                vein.setGenerationVersion(VeinBase.CURRENT_GENERATION_VERSION);
            }

            if (root.get()) {
                vein.setFind(true);
            }
            members.add(vein);
        }

        if (members.isEmpty()) {
            members.add(root);
        }
        return members;
    }

    @Override
    public synchronized List<VeinBase> getVeinsInField(Level level, ChunkPos origin, Type type) {
        List<VeinBase> result = new ArrayList<>();
        for (VeinBase vein : getFieldMembers(level, origin)) {
            if (vein.getType() == type && vein.getCol() > 0) {
                result.add(vein);
            }
        }

        result.sort(Comparator
                .comparingInt((VeinBase vein) -> vein.getSize().getId())
                .thenComparingLong(vein -> distanceSquared(vein.getChunk(), origin))
                .thenComparingInt(vein -> vein.getChunk().x())
                .thenComparingInt(vein -> vein.getChunk().z()));
        return result;
    }

    @Override
    public synchronized void markFieldFound(Level level, VeinBase vein) {
        if (vein == null || vein == EMPTY) {
            return;
        }

        for (VeinBase member : getFieldMembers(level, vein.getChunk())) {
            member.setFind(true);
        }
        vein.setFind(true);
    }

    @Override
    public synchronized void unload() {
        this.list.clear();
        this.chunkPos.clear();
        this.chunkPosVeinMap.clear();
        if (this.worldSeedInitialized) {
            VeinFieldMask.clearWorldSeed(this.worldSeed);
        }
        this.worldSeed = 0L;
        this.worldSeedInitialized = false;
    }

    private void initializeSeed(Level level) {
        if (!worldSeedInitialized && level instanceof ServerLevel serverLevel) {
            this.worldSeed = serverLevel.getSeed();
            this.worldSeedInitialized = true;
        }
    }

    private void register(VeinBase vein) {
        VeinBase previous = chunkPosVeinMap.putIfAbsent(vein.getChunk(), vein);
        if (previous != null) {
            return;
        }
        vein.setChangeListener(this::notifyChanged);
        list.add(vein);
        chunkPos.add(vein.getChunk());
        notifyChanged();
    }

    private VeinBase createVein(ChunkPos chunk, VeinFieldMask.Profile profile,
                                VeinFieldMask.Cell cell) {
        return createVein(chunk, profile, cell, null);
    }


    private VeinBase createVein(ChunkPos chunk, VeinFieldMask.Profile profile,
                                VeinFieldMask.Cell cell, Type forcedType) {
        if (!cell.isField()) {
            return new VeinBase(Type.EMPTY, 0, chunk, VeinSize.SMALL, -1);
        }

        int fieldKey = cell.getFieldKey(profile);
        int localFieldId = cell.localFieldId();
        long fieldSeed = worldSeed ^ profile.getSalt()
                ^ ((long) localFieldId * FIELD_RANDOM_MULTIPLIER);

        Type type = forcedType == null
                ? getDebugFieldType(worldSeed, profile, localFieldId)
                : forcedType;


        Random fieldRandom = new Random(mix64(fieldSeed ^ META_RANDOM_SALT));
        int meta = 0;
        boolean oldMineral = false;
        if (type == Type.VEIN) {
            int rawMeta = fieldRandom.nextInt(30);
            oldMineral = rawMeta <= 15;
            meta = rawMeta % 16;
        } else if (type == Type.OIL || type == Type.GAS) {
            meta = fieldRandom.nextInt(6);
            oldMineral = type == Type.OIL;
        }

        VeinBase vein = new VeinBase(type, meta, chunk, cell.size(), fieldKey);
        vein.setOldMineral(oldMineral);

        Random amountRandom = new Random(mix64(worldSeed
                ^ ((long) chunk.x() * 341873128712L)
                ^ ((long) chunk.z() * 132897987541L)
                ^ ((long) fieldKey * 42317861L)));

        switch (type) {
            case OIL -> {
                int min = Math.max(0, getOilMin(profile));
                int max = Math.max(min, getOilMax(profile));
                int range = max - min + 1;
                int amount = min + amountRandom.nextInt(Math.max(1, range));
                vein.setMaxCol(amount);
                vein.setCol(amount);
            }
            case GAS -> {
                int amount = Math.max(0, ModConfig.COMMON.gasVeinMaxCol.get());
                vein.setMaxCol(amount);
                vein.setCol(amount);
            }
            case VEIN -> {
                int amount = cell.size().getMineralCapacity();
                vein.setMaxCol(amount);
                vein.setCol(amount);
            }
            case EMPTY -> {
                vein.setMaxCol(0);
                vein.setCol(0);
            }
        }

        return vein;
    }


    private static Type resolveFieldType(VeinFieldMask.Profile profile, Random random) {
        int configuredHillBonus = profile.isHill()
                ? ModConfig.COMMON.hillChanceBonus.get()
                : 0;
        int mineralChance = clamp(
                ModConfig.COMMON.baseChance.get()
                        + configuredHillBonus
                        + profile.getMineralChanceBonus(),
                0,
                100
        );
        if (random.nextInt(100) < mineralChance) {
            return Type.VEIN;
        }

        int oilChance = clamp(
                getOilChance(profile) + profile.getOilChanceBonus(),
                0,
                100
        );
        if (random.nextInt(100) < oilChance) {
            return Type.OIL;
        }

        int gasChance;
        if (profile.isCold()) {
            gasChance = calculateColdGasChance(profile, mineralChance, oilChance);
        } else {
            gasChance = clamp(
                    ModConfig.COMMON.gasRollChance.get() + profile.getGasChanceAdjustment(),
                    0,
                    100
            );
        }

        if (random.nextInt(100) < gasChance) {
            return Type.GAS;
        }

        return Type.EMPTY;
    }


    private static int calculateColdGasChance(
            VeinFieldMask.Profile coldProfile,
            int coldMineralChance,
            int coldOilChance
    ) {
        VeinFieldMask.Profile desertProfile = VeinFieldMask.Profile.DESERT;

        int desertMineralChance = clamp(
                ModConfig.COMMON.baseChance.get() + desertProfile.getMineralChanceBonus(),
                0,
                100
        );
        int desertOilChance = clamp(
                getOilChance(desertProfile) + desertProfile.getOilChanceBonus(),
                0,
                100
        );

        double desertOilProbability = (100.0D - desertMineralChance) / 100.0D
                * desertOilChance / 100.0D;
        double expectedDesertOilFields = desertProfile.getCenterCount() * desertOilProbability;
        double targetColdGasProbability = expectedDesertOilFields / coldProfile.getCenterCount();

        double coldEligibleProbability = (100.0D - coldMineralChance) / 100.0D
                * (100.0D - coldOilChance) / 100.0D;
        if (coldEligibleProbability <= 0.0D) {
            return 0;
        }

        int requiredGasChance = (int) Math.round(
                targetColdGasProbability / coldEligibleProbability * 100.0D
        );
        return clamp(requiredGasChance, 0, 100);
    }

    private static int getOilChance(VeinFieldMask.Profile profile) {
        return switch (profile) {
            case DESERT -> ModConfig.COMMON.desertChance.get();
            case OCEAN -> ModConfig.COMMON.oceanChance.get();
            case DEEP_OCEAN -> ModConfig.COMMON.deepOceanChance.get();
            case RIVER -> ModConfig.COMMON.riverChance.get();
            case SAVANNA -> ModConfig.COMMON.savannaChance.get();
            default -> ModConfig.COMMON.defaultChance.get();
        };
    }

    private int getOilMin(VeinFieldMask.Profile profile) {
        return switch (profile) {
            case DESERT -> ModConfig.COMMON.desertMin.get();
            case OCEAN -> ModConfig.COMMON.oceanMin.get();
            case DEEP_OCEAN -> ModConfig.COMMON.deepOceanMin.get();
            case RIVER -> ModConfig.COMMON.riverMin.get();
            case SAVANNA -> ModConfig.COMMON.savannaMin.get();
            default -> ModConfig.COMMON.defaultMin.get();
        };
    }

    private int getOilMax(VeinFieldMask.Profile profile) {
        return switch (profile) {
            case DESERT -> ModConfig.COMMON.desertMax.get();
            case OCEAN -> ModConfig.COMMON.oceanMax.get();
            case DEEP_OCEAN -> ModConfig.COMMON.deepOceanMax.get();
            case RIVER -> ModConfig.COMMON.riverMax.get();
            case SAVANNA -> ModConfig.COMMON.savannaMax.get();
            default -> ModConfig.COMMON.defaultMax.get();
        };
    }

    private List<VeinBase> getLegacyNearbyMembers(VeinBase root, ChunkPos origin) {
        List<VeinBase> result = new ArrayList<>();
        for (VeinBase vein : chunkPosVeinMap.values()) {
            if (vein == EMPTY || vein.getFieldKey() >= 0 || vein.getType() != root.getType()) {
                continue;
            }
            int dx = Math.abs(vein.getChunk().x() - origin.x());
            int dz = Math.abs(vein.getChunk().z() - origin.z());
            if (dx <= 2 && dz <= 2) {
                result.add(vein);
            }
        }
        if (!result.contains(root)) {
            result.add(root);
        }
        result.sort(Comparator
                .comparingInt((VeinBase vein) -> vein.getSize().getId())
                .thenComparingLong(vein -> distanceSquared(vein.getChunk(), origin)));
        return result;
    }

    private static long distanceSquared(ChunkPos a, ChunkPos b) {
        long dx = (long) a.x() - b.x();
        long dz = (long) a.z() - b.z();
        return dx * dx + dz * dz;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static long mix64(long value) {
        value ^= value >>> 30;
        value *= 0xbf58476d1ce4e5b9L;
        value ^= value >>> 27;
        value *= 0x94d049bb133111ebL;
        value ^= value >>> 31;
        return value;
    }
}
