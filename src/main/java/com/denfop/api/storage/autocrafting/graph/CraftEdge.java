package com.denfop.api.storage.autocrafting.graph;

public class CraftEdge {
    private final int fromNodeId;
    private final int toNodeId;
    private long amount;
    private boolean byproduct;

    public CraftEdge(int fromNodeId, int toNodeId) {
        this.fromNodeId = fromNodeId;
        this.toNodeId = toNodeId;
    }

    public int getFromNodeId() {
        return fromNodeId;
    }

    public int getToNodeId() {
        return toNodeId;
    }

    public long getAmount() {
        return amount;
    }

    public boolean isByproduct() {
        return byproduct;
    }

    public void addAmount(long value, boolean byproduct) {
        if (value > 0)
            amount = Long.MAX_VALUE - amount < value ? Long.MAX_VALUE : amount + value;
        this.byproduct = byproduct;
    }
}
