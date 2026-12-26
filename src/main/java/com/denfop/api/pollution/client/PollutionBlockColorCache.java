package com.denfop.api.pollution.client;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntSupplier;

public final class PollutionBlockColorCache {
    private static final int MAX_CACHE_ENTRIES = 4096;
    private static final Map<Key, Integer> CACHE = new LinkedHashMap<>(256, 0.75F, true);
    private static long generation;

    private PollutionBlockColorCache() { }



    private record Key(long cellKey, int baseColor, TintType type, PollutionLocalTintState state) { }

    public static int getOrCompute(long cellKey, int baseColor, TintType tintType,
                                   PollutionLocalTintState state, IntSupplier computer) {
        Key key = new Key(cellKey, baseColor, tintType, state);
        long revision;
        synchronized (CACHE) {
            Integer cached = CACHE.get(key);
            if (cached != null) return cached;
            revision = generation;
        }
        int color = computer.getAsInt();
        synchronized (CACHE) {
            if (revision == generation) {
                CACHE.put(key, color);
                while (CACHE.size() > MAX_CACHE_ENTRIES) {
                    var iterator = CACHE.keySet().iterator();
                    iterator.next();
                    iterator.remove();
                }
            }
        }
        return color;
    }

    public static void invalidateChunkKeys(LongSet chunkKeys) {
        if (chunkKeys == null || chunkKeys.isEmpty()) return;
        synchronized (CACHE) {
            generation++;
            CACHE.keySet().removeIf(key -> {
                int x = PollutionLocalTintCache.getCellSampleX(key.cellKey()) >> 4;
                int z = PollutionLocalTintCache.getCellSampleZ(key.cellKey()) >> 4;
                return chunkKeys.contains(((long) z << 32) | (x & 0xFFFFFFFFL));
            });
        }
    }

    public static void clear() {
        synchronized (CACHE) {
            generation++;
            CACHE.clear();
        }
    }

    public enum TintType { GRASS, FOLIAGE, WATER_PLANT }
}
