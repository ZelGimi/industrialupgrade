package com.denfop.api.vein.common;

import com.denfop.world.vein.noise.PerlinNoise;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class VeinFieldMask {
    public static final int SIZE = 256;
    private static final int CELL_COUNT = SIZE * SIZE;
    private static final int FIELD_KEY_MULTIPLIER = 10_000;

    private static final int LEGACY_DENSE_FIRST_ID = 2_000;
    private static final int LEGACY_DENSE_AXIS_COUNT = 72;
    private static final int LEGACY_DENSE_FIELD_COUNT = LEGACY_DENSE_AXIS_COUNT * LEGACY_DENSE_AXIS_COUNT;

    private static final int DENSE_FIRST_ID = 7_200;
    private static final int DENSE_AXIS_COUNT = 52;
    private static final int DENSE_FIELD_COUNT = DENSE_AXIS_COUNT * DENSE_AXIS_COUNT;

    private static final int SCATTER_FIRST_ID = 10_000;
    private static final int SCATTER_FIELD_KEY_BASE = 100_000;
    private static final int SCATTER_CENTER_COUNT = DENSE_FIELD_COUNT;
    private static final int SCATTER_MIN_GAP = 3;
    private static final int SCATTER_MAX_GAP = 7;
    private static final double EDGE_DISTORTION = 0.55D;
    private static final ConcurrentMap<MaskKey, Mask> MASKS = new ConcurrentHashMap<>();

    private VeinFieldMask() {
    }

    public enum Profile {
        NORMAL(0, 620, 4, 2, 2, 0x19A4D3B1L, false, false, 8, 5, -5),
                DESERT(1, 850, 4, 2, 2, 0x4C11DB7L, false, false, 4, 18, 0),
                COLD(2, 500, 4, 2, 2, 0x6D2B79F5L, true, false, 12, 0, 0),
                OCEAN(3, 600, 4, 2, 2, 0x2C9277B5L, false, false, 4, 0, 0),
                DEEP_OCEAN(4, 700, 4, 2, 2, 0x71E4AC39L, false, false, 5, 0, 0),
                RIVER(5, 300, 4, 2, 2, 0x3D8F14A9L, false, false, 2, 0, 0),
                SAVANNA(6, 820, 4, 2, 2, 0x55C2F17BL, false, false, 5, 14, 0),
                HILL(7, 1_050, 4, 2, 2, 0x1468B6D3L, false, true, 28, 0, 0),
                COLD_HILL(8, 1_150, 4, 2, 2, 0x6B91D82FL, true, true, 40, 0, 0);

        private final int id;
        private final int centerCount;
        private final int minCenterDistance;
        private final int minRadius;
        private final int maxRadius;
        private final long salt;
        private final boolean cold;
        private final boolean hill;
        private final int mineralChanceBonus;
        private final int oilChanceBonus;
        private final int gasChanceAdjustment;

        Profile(int id, int centerCount, int minCenterDistance, int minRadius, int maxRadius,
                long salt, boolean cold, boolean hill, int mineralChanceBonus,
                int oilChanceBonus, int gasChanceAdjustment) {
            this.id = id;
            this.centerCount = centerCount;
            this.minCenterDistance = minCenterDistance;
            this.minRadius = minRadius;
            this.maxRadius = maxRadius;
            this.salt = salt;
            this.cold = cold;
            this.hill = hill;
            this.mineralChanceBonus = mineralChanceBonus;
            this.oilChanceBonus = oilChanceBonus;
            this.gasChanceAdjustment = gasChanceAdjustment;
        }

        public boolean hasDenseFields() {
            return this == DESERT || cold || hill;
        }

        public int getDenseCenterCount() {
            return hasDenseFields() ? SCATTER_CENTER_COUNT : 0;
        }

        public int getId() {
            return id;
        }

        public int getCenterCount() {
            return centerCount;
        }

        public int getMinCenterDistance() {
            return minCenterDistance;
        }

        public int getMinRadius() {
            return minRadius;
        }

        public int getMaxRadius() {
            return maxRadius;
        }

        public long getSalt() {
            return salt;
        }

        public boolean isCold() {
            return cold;
        }

        public boolean isHill() {
            return hill;
        }

        public int getMineralChanceBonus() {
            return mineralChanceBonus;
        }

        public int getOilChanceBonus() {
            return oilChanceBonus;
        }

        public int getGasChanceAdjustment() {
            return gasChanceAdjustment;
        }

        public static Profile byId(int id) {
            for (Profile profile : values()) {
                if (profile.id == id) {
                    return profile;
                }
            }
            return NORMAL;
        }

        public static Profile fromBiome(Holder<Biome> biome) {
            if (biome.is(BiomeTags.IS_DEEP_OCEAN)) {
                return DEEP_OCEAN;
            }
            if (biome.is(Tags.Biomes.IS_DESERT)) {
                return DESERT;
            }
            if (biome.is(BiomeTags.IS_OCEAN)) {
                return OCEAN;
            }
            if (biome.is(BiomeTags.IS_RIVER)) {
                return RIVER;
            }
            if (biome.is(BiomeTags.IS_SAVANNA)) {
                return SAVANNA;
            }

            boolean cold = biome.is(BiomeTags.IS_TAIGA) || biome.is(Tags.Biomes.IS_SNOWY);
            boolean hill = biome.is(BiomeTags.IS_HILL)
                    || biome.is(BiomeTags.IS_MOUNTAIN)
                    || biome.is(Tags.Biomes.IS_MOUNTAIN)
                    || biome.is(Tags.Biomes.IS_MOUNTAIN_PEAK)
                    || biome.is(Tags.Biomes.IS_MOUNTAIN_SLOPE);
            if (cold && hill) {
                return COLD_HILL;
            }
            if (cold) {
                return COLD;
            }
            if (hill) {
                return HILL;
            }
            return NORMAL;
        }
    }

    public record Cell(int localFieldId, VeinSize size) {
        public boolean isField() {
            return localFieldId > 0;
        }

        public int getFieldKey(Profile profile) {
            return isField() ? toFieldKey(profile, localFieldId) : -1;
        }
    }

    public static int toFieldKey(Profile profile, int localFieldId) {
        if (localFieldId <= 0) {
            return -1;
        }
        if (localFieldId >= SCATTER_FIRST_ID) {
            return SCATTER_FIELD_KEY_BASE + profile.getId() * FIELD_KEY_MULTIPLIER
                    + localFieldId - SCATTER_FIRST_ID;
        }
        return profile.getId() * FIELD_KEY_MULTIPLIER + localFieldId;
    }

    public static Profile profileFromFieldKey(int fieldKey) {
        if (fieldKey < 0) {
            return Profile.NORMAL;
        }
        int key = fieldKey >= SCATTER_FIELD_KEY_BASE ? fieldKey - SCATTER_FIELD_KEY_BASE : fieldKey;
        return Profile.byId(Math.floorDiv(key, FIELD_KEY_MULTIPLIER));
    }

    public static int localFieldIdFromKey(int fieldKey) {
        if (fieldKey < 0)
            return -1;
        if (fieldKey >= SCATTER_FIELD_KEY_BASE) {
            return SCATTER_FIRST_ID + Math.floorMod(fieldKey - SCATTER_FIELD_KEY_BASE, FIELD_KEY_MULTIPLIER);
        }
        return Math.floorMod(fieldKey, FIELD_KEY_MULTIPLIER);
    }

    public static boolean isDenseField(Profile profile, int localFieldId) {
        return layoutForField(profile, localFieldId) != DenseLayout.BASE;
    }

    private static DenseLayout layoutForField(Profile profile, int localFieldId) {
        if (!profile.hasDenseFields())
            return DenseLayout.BASE;
        if (localFieldId >= LEGACY_DENSE_FIRST_ID
                && localFieldId < LEGACY_DENSE_FIRST_ID + LEGACY_DENSE_FIELD_COUNT) {
            return DenseLayout.V1;
        }
        if (localFieldId >= DENSE_FIRST_ID && localFieldId < DENSE_FIRST_ID + DENSE_FIELD_COUNT) {
            return DenseLayout.V2;
        }
        if (localFieldId >= SCATTER_FIRST_ID && localFieldId < SCATTER_FIRST_ID + SCATTER_CENTER_COUNT) {
            return DenseLayout.V3;
        }
        return DenseLayout.BASE;
    }

    public static Type getDenseFieldType(Profile profile, int localFieldId) {
        if (!isDenseField(profile, localFieldId))
            return Type.EMPTY;
        if (profile == Profile.DESERT)
            return Type.OIL;
        if (profile == Profile.COLD_HILL) {
            DenseLayout layout = layoutForField(profile, localFieldId);

            if (layout == DenseLayout.V3) {
                return ((localFieldId - SCATTER_FIRST_ID) & 1) == 0 ? Type.VEIN : Type.GAS;
            }
            int row = layout == DenseLayout.V1
                    ? (localFieldId - LEGACY_DENSE_FIRST_ID) / LEGACY_DENSE_AXIS_COUNT
                    : (localFieldId - DENSE_FIRST_ID) / DENSE_AXIS_COUNT;
            return (row & 1) == 0 ? Type.VEIN : Type.GAS;
        }
        return profile.isCold() ? Type.GAS : Type.VEIN;
    }

    public static Cell getCell(long worldSeed, Profile profile, ChunkPos chunkPos) {
        return cellAt(getMask(worldSeed, profile, DenseLayout.V3), chunkPos);
    }

    public static Cell getFieldCell(long worldSeed, int fieldKey, ChunkPos chunkPos) {
        Profile profile = profileFromFieldKey(fieldKey);
        return cellAt(getMask(worldSeed, profile, layoutForField(profile, localFieldIdFromKey(fieldKey))),
                chunkPos);
    }

    private static Cell cellAt(Mask mask, ChunkPos chunkPos) {
        int x = Math.floorMod(chunkPos.x, SIZE);
        int z = Math.floorMod(chunkPos.z, SIZE);
        int index = z * SIZE + x;
        int fieldId = mask.fieldIds[index];
        if (fieldId <= 0) {
            return new Cell(-1, VeinSize.SMALL);
        }
        return new Cell(fieldId, VeinSize.byId(mask.sizes[index]));
    }

    public static List<ChunkPos> getFieldChunks(long worldSeed, int fieldKey, ChunkPos origin) {
        if (fieldKey < 0) {
            return List.of(origin);
        }

        Profile profile = profileFromFieldKey(fieldKey);
        int localFieldId = localFieldIdFromKey(fieldKey);
        Mask mask = getMask(worldSeed, profile, layoutForField(profile, localFieldId));
        int localOriginX = Math.floorMod(origin.x, SIZE);
        int localOriginZ = Math.floorMod(origin.z, SIZE);
        int originIndex = localOriginZ * SIZE + localOriginX;

        if (mask.fieldIds[originIndex] != localFieldId) {
            return List.of(origin);
        }

        List<LocalCell> localCells = mask.cellsByField.get(localFieldId);
        if (localCells == null || localCells.isEmpty()) {
            return List.of(origin);
        }

        List<ChunkPos> result = new ArrayList<>(localCells.size());
        for (LocalCell cell : localCells) {
            int dx = wrappedDelta(cell.x - localOriginX);
            int dz = wrappedDelta(cell.z - localOriginZ);
            result.add(new ChunkPos(origin.x + dx, origin.z + dz));
        }
        result.sort(Comparator.comparingLong(p -> distanceSquared(p, origin)));
        return result;
    }

    private static long distanceSquared(ChunkPos a, ChunkPos b) {
        long dx = (long) a.x - b.x;
        long dz = (long) a.z - b.z;
        return dx * dx + dz * dz;
    }

    private static int wrappedDelta(int delta) {
        if (delta > SIZE / 2) {
            return delta - SIZE;
        }
        if (delta < -SIZE / 2) {
            return delta + SIZE;
        }
        return delta;
    }

    public static void clearWorldSeed(long worldSeed) {
        MASKS.keySet().removeIf(key -> key.worldSeed == worldSeed);
    }

    private static Mask getMask(long worldSeed, Profile profile, DenseLayout layout) {
        return MASKS.computeIfAbsent(new MaskKey(worldSeed, profile, profile.hasDenseFields() ? layout : DenseLayout.BASE),
                key -> buildMask(key.worldSeed, key.profile, key.layout));
    }

    private static Mask buildMask(long worldSeed, Profile profile, DenseLayout layout) {
        int[] fieldIds = new int[CELL_COUNT];
        byte[] sizes = new byte[CELL_COUNT];
        double[] bestScore = new double[CELL_COUNT];
        Arrays.fill(fieldIds, -1);
        Arrays.fill(sizes,(byte) VeinSize.SMALL.getId());
        Arrays.fill(bestScore, Double.POSITIVE_INFINITY);

        long maskSeed = mix64(worldSeed ^ profile.getSalt());
        Random random = new Random(maskSeed);
        PerlinNoise noise = new PerlinNoise(mix64(maskSeed ^ 0x632BE59BD9B4E019L));
        List<CenterSeed> centers = generateCenters(random, profile);

        for (CenterSeed center : centers) {
            int radius = center.radius;
            for (int dx = -radius - 2; dx <= radius + 2; dx++) {
                for (int dz = -radius - 2; dz <= radius + 2; dz++) {
                    double rawDistance = Math.sqrt((double) dx * dx + (double) dz * dz);
                    double distortion = noise.noise(
                            (center.x + dx) * 0.075D + center.id * 0.013D,
                            (center.z + dz) * 0.075D - center.id * 0.017D
                    ) * EDGE_DISTORTION;
                    double shapedDistance = rawDistance + distortion;
                    if (shapedDistance > radius) {
                        continue;
                    }

                    int x = Math.floorMod(center.x + dx, SIZE);
                    int z = Math.floorMod(center.z + dz, SIZE);
                    int index = z * SIZE + x;
                    double score = shapedDistance / radius;
                    if (score >= bestScore[index]) {
                        continue;
                    }

                    bestScore[index] = score;
                    fieldIds[index] = center.id;
                    if (score <= 0.28D) {
                        sizes[index] = (byte) VeinSize.BIG.getId();
                    } else if (score <= 0.63D) {
                        sizes[index] = (byte) VeinSize.MEDIUM.getId();
                    } else {
                        sizes[index] = (byte) VeinSize.SMALL.getId();
                    }
                }
            }
        }

        if (layout == DenseLayout.V3) {
            addScatterFields(maskSeed, fieldIds, sizes);
        } else if (layout != DenseLayout.BASE) {
            addDenseFields(maskSeed, fieldIds, sizes, layout);
        }

        Map<Integer, List<LocalCell>> cellsByField = new HashMap<>();
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                int index = z * SIZE + x;
                int fieldId = fieldIds[index];
                if (fieldId > 0) {
                    cellsByField.computeIfAbsent(fieldId, ignored -> new ArrayList<>())
                            .add(new LocalCell(x, z));
                }
            }
        }

        return new Mask(fieldIds, sizes, cellsByField);
    }

    private static void addScatterFields(long maskSeed, int[] fieldIds, byte[] sizes) {
        Random random = new Random(mix64(maskSeed ^ 0x715C2F4B8E96A013L));
        int[] candidates = new int[CELL_COUNT];
        for (int i = 0; i < candidates.length; i++)
            candidates[i] = i;
        for (int i = candidates.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = candidates[i];
            candidates[i] = candidates[j];
            candidates[j] = tmp;
        }

        boolean[] occupied = new boolean[CELL_COUNT];
        List<Integer> centers = new ArrayList<>(SCATTER_CENTER_COUNT);
        for (int candidate : candidates) {
            int desiredGap = SCATTER_MIN_GAP + random.nextInt(SCATTER_MAX_GAP - SCATTER_MIN_GAP + 1);
            if (hasScatterNeighbor(occupied, candidate, SCATTER_MIN_GAP - 1, false)
                    || hasScatterNeighbor(occupied, candidate, desiredGap - 1, true))
                continue;
            occupied[candidate] = true;
            centers.add(candidate);
            if (centers.size() == SCATTER_CENTER_COUNT)
                break;
        }

        if (centers.size() < SCATTER_CENTER_COUNT) {
            for (int candidate : candidates) {
                if (occupied[candidate] || hasScatterNeighbor(occupied, candidate, SCATTER_MIN_GAP - 1, false))
                    continue;
                occupied[candidate] = true;
                centers.add(candidate);
                if (centers.size() == SCATTER_CENTER_COUNT)
                    break;
            }
        }

        int cursor = 0;
        for (int i = 0; i < centers.size(); i++) {
            int center = centers.get(i);
            if (hasScatterNeighbor(occupied, center, SCATTER_MAX_GAP, true))
                continue;
            occupied[center] = false;
            boolean replaced = false;
            for (int attempt = 0; attempt < CELL_COUNT; attempt++) {
                int candidate = candidates[cursor++ % CELL_COUNT];
                if (occupied[candidate]
                        || hasScatterNeighbor(occupied, candidate, SCATTER_MIN_GAP - 1, false)
                        || !hasScatterNeighbor(occupied, candidate, SCATTER_MAX_GAP, true))
                    continue;
                occupied[candidate] = true;
                centers.set(i, candidate);
                replaced = true;
                break;
            }

            if (!replaced)
                centers.remove(i--);
        }

        for (int i = 0; i < centers.size(); i++) {
            int center = centers.get(i);
            int centerX = center % SIZE;
            int centerZ = center / SIZE;
            int id = SCATTER_FIRST_ID + i;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 && dz != 0 && !random.nextBoolean())
                        continue;
                    int x = Math.floorMod(centerX + dx, SIZE);
                    int z = Math.floorMod(centerZ + dz, SIZE);
                    int index = z * SIZE + x;
                    fieldIds[index] = id;
                    sizes[index] = (byte)(dx == 0 && dz == 0 ? VeinSize.BIG.getId()
                            : dx == 0 || dz == 0 ? VeinSize.MEDIUM.getId() : VeinSize.SMALL.getId());
                }
            }
        }
    }

    private static boolean hasScatterNeighbor(boolean[] occupied, int center, int radius, boolean circular) {
        int x = center % SIZE;
        int z = center / SIZE;
        int radiusSquared = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                if (circular && dx * dx + dz * dz > radiusSquared)
                    continue;
                int index = Math.floorMod(z + dz, SIZE) * SIZE + Math.floorMod(x + dx, SIZE);
                if (occupied[index])
                    return true;
            }
        }
        return false;
    }

    private static void addDenseFields(long maskSeed, int[] fieldIds, byte[] sizes, DenseLayout layout) {
        boolean legacy = layout == DenseLayout.V1;
        int axisCount = legacy ? LEGACY_DENSE_AXIS_COUNT : DENSE_AXIS_COUNT;
        int firstId = legacy ? LEGACY_DENSE_FIRST_ID : DENSE_FIRST_ID;
        Random random = new Random(mix64(maskSeed ^ 0x7AC53D0189B32E11L));
        int[] axisX = denseAxis(random, legacy);
        int[] axisZ = denseAxis(random, legacy);
        for (int row = 0; row < axisCount; row++) {
            for (int col = 0; col < axisCount; col++) {
                int id = firstId + row * axisCount + col;
                int centerX = axisX[col];
                int centerZ = axisZ[row];

                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx != 0 && dz != 0 && !random.nextBoolean())
                            continue;
                        int x = Math.floorMod(centerX + dx, SIZE);
                        int z = Math.floorMod(centerZ + dz, SIZE);
                        int index = z * SIZE + x;
                        fieldIds[index] = id;
                        sizes[index] = (byte)(dx == 0 && dz == 0 ? VeinSize.BIG.getId()
                                : dx == 0 || dz == 0 ? VeinSize.MEDIUM.getId() : VeinSize.SMALL.getId());
                    }
                }
            }
        }
    }

    private static int[] denseAxis(Random random, boolean legacy) {
        int[] gaps;
        if (legacy) {
            gaps = new int[LEGACY_DENSE_AXIS_COUNT];
            Arrays.fill(gaps, 0, 32, 3);
            Arrays.fill(gaps, 32, LEGACY_DENSE_AXIS_COUNT, 4);
        } else {
            gaps = new int[DENSE_AXIS_COUNT];
            Arrays.fill(gaps, 0, 12, 3);
            for (int gap = 4; gap <= 7; gap++) {
                int start = 12 + (gap - 4) * 10;
                Arrays.fill(gaps, start, start + 10, gap);
            }
        }
        for (int i = gaps.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int temp = gaps[i];
            gaps[i] = gaps[j];
            gaps[j] = temp;
        }
        int[] axis = new int[gaps.length];
        int position = random.nextInt(SIZE);
        for (int i = 0; i < axis.length; i++) {
            axis[i] = position;
            position = (position + gaps[i]) % SIZE;
        }
        return axis;
    }

    private static List<CenterSeed> generateCenters(Random random, Profile profile) {
        List<CenterSeed> centers = new ArrayList<>(profile.centerCount);
        int attempts = 0;
        int maxAttempts = profile.centerCount * 100;
        int minDistSquared = profile.minCenterDistance * profile.minCenterDistance;

        while (centers.size() < profile.centerCount && attempts++ < maxAttempts) {
            int x = random.nextInt(SIZE);
            int z = random.nextInt(SIZE);
            boolean tooClose = false;

            for (CenterSeed center : centers) {
                int dx = Math.abs(x - center.x);
                int dz = Math.abs(z - center.z);
                dx = Math.min(dx, SIZE - dx);
                dz = Math.min(dz, SIZE - dz);
                if (dx * dx + dz * dz < minDistSquared) {
                    tooClose = true;
                    break;
                }
            }

            if (!tooClose) {
                int radius = profile.minRadius
                        + random.nextInt(profile.maxRadius - profile.minRadius + 1);
                centers.add(new CenterSeed(centers.size() + 1, x, z, radius));
            }
        }
        return centers;
    }

    private static long mix64(long value) {
        value ^= value >>> 30;
        value *= 0xbf58476d1ce4e5b9L;
        value ^= value >>> 27;
        value *= 0x94d049bb133111ebL;
        value ^= value >>> 31;
        return value;
    }

    private enum DenseLayout {
        BASE, V1, V2, V3
    }

    private record MaskKey(long worldSeed, Profile profile, DenseLayout layout) {
    }

    private record CenterSeed(int id, int x, int z, int radius) {
    }

    private record LocalCell(int x, int z) {
    }

    private record Mask(int[] fieldIds, byte[] sizes, Map<Integer, List<LocalCell>> cellsByField) {
    }
}
