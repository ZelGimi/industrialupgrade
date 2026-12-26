package com.denfop.api.vein.common;

public enum VeinSize {
    SMALL(0, 5, 25_000),
    MEDIUM(1, 10, 50_000),
    BIG(2, 20, 100_000);

    private final int id;
    private final int maxExtractionPerTick;
    private final int mineralCapacity;

    VeinSize(int id, int maxExtractionPerTick, int mineralCapacity) {
        this.id = id;
        this.maxExtractionPerTick = maxExtractionPerTick;
        this.mineralCapacity = mineralCapacity;
    }

    public int getId() {
        return id;
    }

    public int getMaxExtractionPerTick() {
        return maxExtractionPerTick;
    }

    public int getMineralCapacity() {
        return mineralCapacity;
    }

    public static VeinSize byId(int id) {
        for (VeinSize value : values()) {
            if (value.id == id) {
                return value;
            }
        }
        return MEDIUM;
    }

    public static VeinSize inferLegacy(int maxCol) {
        if (maxCol >= 75_000) {
            return BIG;
        }
        if (maxCol >= 37_500) {
            return MEDIUM;
        }
        return SMALL;
    }
}
