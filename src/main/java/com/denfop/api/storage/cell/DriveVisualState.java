package com.denfop.api.storage.cell;

public final class DriveVisualState {
    private DriveVisualState() {
    }

    public static int classify(int stored, int capacity) {
        if (capacity <= 0) {
            return 1;
        }
        if (stored >= capacity) {
            return 3;
        }
        return 100L * Math.max(0, stored) > 65L * capacity ? 2 : 1;
    }

    public static int at(long states, int slot) {
        return (int) ((states >>> (slot * 2)) & 3L);
    }
}
