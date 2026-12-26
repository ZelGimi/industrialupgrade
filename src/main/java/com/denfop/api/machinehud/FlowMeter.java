package com.denfop.api.machinehud;

import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.minecraft.server.MinecraftServer;

public final class FlowMeter {
    private static final long WINDOW = 20;
    private long current = -1, previous = -1;
    private double sum, previousSum;
    public static long tick() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? -1 : Integer.toUnsignedLong(server.getTickCount());
    }
    public void record(long tick, double amount, boolean peak) {
        if (tick < 0 || !Double.isFinite(amount) || amount <= 0)
            return;
        long window = tick / WINDOW;
        if (window != current) {
            previous = current;
            previousSum = sum;
            current = window;
            sum = 0;
        }
        sum = peak ? Math.max(sum, amount) : sum + amount;
    }
    public double read(long tick, boolean peak) {
        if (tick < 0)
            return 0;
        long wanted = tick / WINDOW - 1;
        double total = wanted == current ? sum : wanted == previous ? previousSum : 0;
        return peak ? total : total / WINDOW;
    }
}
