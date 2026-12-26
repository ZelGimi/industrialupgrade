package com.denfop.api.reactors;

public enum ITypeRector {
    FLUID(1.0D, 0.10D),
    HIGH_SOLID(1.50D, 0.20D),
    GRAPHITE_FLUID(1.30D, 0.175D),
    GAS_COOLING_FAST(1.15D, 0.15D);

    private final double baseEfficiency;
    private final double levelEfficiency;

    ITypeRector(double baseEfficiency, double levelEfficiency) {
        this.baseEfficiency = baseEfficiency;
        this.levelEfficiency = levelEfficiency;
    }

    public double getGenerationMultiplier(int level) {
        int unlockedLevel = Math.max(1, Math.min(4, level));
        return baseEfficiency * (1.0D + (unlockedLevel - 1) * levelEfficiency);
    }
}
