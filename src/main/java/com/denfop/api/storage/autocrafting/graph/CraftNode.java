package com.denfop.api.storage.autocrafting.graph;

import com.denfop.api.storage.autocrafting.PatternStack;
import com.denfop.api.storage.autocrafting.SameStack;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CraftNode {
    private final int id;
    private final SameStack stack;
    private final CraftNodeType type;
    private long demand, allocated, toCraft, produced, operations,
            reserved, pending, initial = -1;
    private boolean cycle, live;
    private final List<Integer> children = new ArrayList<>();
    private final List<Integer> parents = new ArrayList<>();
    private PatternStack pattern;
    private SameStack matchedOutput;
    private int depth;
    private float x;
    private float y;
    private int requiredAmount;
    private int availableAmount;
    private int craftAmount;
    private int craftTime;
    private boolean expanded = true;

    public CraftNode(int id, SameStack stack, CraftNodeType type) {
        this.id = id;
        this.stack = stack;
        this.type = type;
    }

    public int getId() {
        return id;
    }

    public SameStack getStack() {
        return stack;
    }

    public CraftNodeType getType() {
        return type;
    }

    public PatternStack getPattern() {
        return pattern;
    }

    public void setPattern(PatternStack pattern) {
        this.pattern = pattern;
    }

    public SameStack getMatchedOutput() {
        return matchedOutput;
    }

    public void setMatchedOutput(SameStack matchedOutput) {
        this.matchedOutput = matchedOutput;
    }

    public int getDepth() {
        return depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
    }

    public float getX() {
        return x;
    }

    public void setX(float x) {
        this.x = x;
    }

    public float getY() {
        return y;
    }

    public void setY(float y) {
        this.y = y;
    }

    public int getRequiredAmount() {
        return requiredAmount;
    }

    public void setRequiredAmount(int requiredAmount) {
        this.requiredAmount = requiredAmount;
        this.demand = Math.max(0, requiredAmount);
    }

    public int getAvailableAmount() {
        return availableAmount;
    }

    public void setAvailableAmount(int availableAmount) {
        this.availableAmount = availableAmount;
        this.allocated = Math.max(0, availableAmount);
    }

    public int getCraftAmount() {
        return craftAmount;
    }

    public void setCraftAmount(int craftAmount) {
        this.craftAmount = craftAmount;
        this.toCraft = Math.max(0, craftAmount);
    }

    public int getCraftTime() {
        return craftTime;
    }

    public void setCraftTime(int craftTime) {
        this.craftTime = craftTime;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    public List<Integer> getChildren() {
        return children;
    }

    public List<Integer> getParents() {
        return parents;
    }

    public void addChild(int childId) {
        if (!children.contains(childId)) {
            children.add(childId);
        }
    }

    public void addParent(int parentId) {
        if (!parents.contains(parentId)) {
            parents.add(parentId);
        }
    }

    public boolean isItem() {
        return stack != null && stack.isItem();
    }

    public ItemStack getDisplayItemStack() {
        if (stack == null || !stack.isItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.getStack().copy();
        copy.setCount(Math.max(1, stack.getAmount()));
        return copy;
    }

    public String getCacheKey() {
        return stack == null ? "empty" : stack.getKey() + "|" + stack.getTag();
    }

    private static int legacy(long value) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, value));
    }

    private static long add(long a, long b) {
        return b <= 0 ? a : (Long.MAX_VALUE - a < b ? Long.MAX_VALUE : a + b);
    }

    public long getRequiredLong() {
        return demand;
    }

    public long getAllocated() {
        return allocated;
    }

    public long getToCraft() {
        return toCraft;
    }

    public long getProduced() {
        return produced;
    }

    public long getOperations() {
        return operations;
    }

    public long getReserved() {
        return reserved;
    }

    public long getPending() {
        return pending;
    }

    public long getInitial() {
        return initial;
    }

    public long getMissing() {
        return Math.max(0, Math.max(0, demand - allocated) - toCraft);
    }

    public boolean isCycle() {
        return cycle || type == CraftNodeType.CYCLE;
    }
    private boolean jobReservation;

    public boolean isJobReservation() {
        return jobReservation;
    }

    public void setJobReservation(boolean value) {
        jobReservation = value;
    }

    public boolean isLive() {
        return live;
    }

    public void setLive(boolean value) {
        live = value;
    }

    public void setCycle(boolean value) {
        cycle = value;
    }

    public void setReserved(long value) {
        reserved = Math.max(0, value);
    }

    public void setPending(long value) {
        pending = Math.max(0, value);
    }

    public void setInitial(long value) {
        initial = value;
    }

    public void addDemand(long value) {
        demand = add(demand, value);
        requiredAmount = legacy(demand);
    }

    public void addAllocation(long have, long craft) {
        allocated = add(allocated, have);
        toCraft = add(toCraft, craft);
        availableAmount = legacy(allocated);
        craftAmount = legacy(toCraft);
    }

    public void addProduced(long value) {
        produced = add(produced, value);
    }

    public void addOperations(long value) {
        operations = add(operations, value);
    }

    public CraftNode viewCopy(int newId, CraftNodeType newType) {
        CraftNode n = new CraftNode(newId, stack == null ? null : stack.copy(), newType);
        n.pattern = pattern;
        n.matchedOutput = matchedOutput;
        n.depth = depth;
        n.addDemand(demand);
        n.addAllocation(allocated, toCraft);
        n.produced = produced;
        n.operations = operations;
        n.reserved = reserved;
        n.pending = pending;
        n.initial = initial;
        n.cycle = cycle;
        n.live = live;
        n.jobReservation = jobReservation;
        return n;
    }
}
