package com.denfop.api.storage.autocrafting.graph;

import com.denfop.api.storage.autocrafting.*;
import com.denfop.api.storage.StorageStack;
import com.denfop.api.storage.cell.ICell;
import java.util.*;

public final class CraftPlanTrace {
    private static final int MAX_NODES = 12000, MAX_DEPTH = 128;
    private final CraftGraph graph = new CraftGraph();
    private final Map<Key, CraftNode> nodes = new HashMap<>();
    private final Map<SameStack, Long> reservations = new HashMap<>();
    private final List<ICell> itemCells, fluidCells;

    private record Key(int depth, SameStack resource, boolean byproduct) {}

    public CraftPlanTrace(SameStack target, List<ICell> items, List<ICell> fluids) {
        this.itemCells = items;
        this.fluidCells = fluids;
        CraftNode root = new CraftNode(0, target.copy(), CraftNodeType.TARGET);
        root.addDemand(Math.max(0, target.getAmount()));
        graph.addNode(root);
        graph.setRootNodeId(0);
    }

    public CraftGraph graph() {
        return graph;
    }

    public CraftNode root() {
        return graph.getNode(graph.getRootNodeId());
    }

    public CraftNode demand(CraftNode parent, SameStack resource, long amount) {
        CraftNode node = child(parent, resource, false);
        if (node != null) {
            node.addDemand(amount);
            graph.addQuantityEdge(parent.getId(), node.getId(), amount, false);
        }
        return node;
    }

    private CraftNode child(CraftNode parent, SameStack resource, boolean byproduct) {
        if (parent == null || resource == null || resource.isEmpty())
            return null;
        int depth = parent.getDepth() + 1;
        if (depth > MAX_DEPTH) {
            graph.setIncomplete(true);
            return null;
        }
        Key key = new Key(depth, resource, byproduct);
        CraftNode node = nodes.get(key);
        if (node == null) {
            if (graph.size() >= MAX_NODES) {
                graph.setIncomplete(true);
                return null;
            }
            SameStack copy = resource.copy();
            node = new CraftNode(graph.size(), copy, byproduct ? CraftNodeType.BYPRODUCT : CraftNodeType.RESOURCE);
            node.setDepth(depth);
            if (!byproduct)
                node.setReserved(reservations.computeIfAbsent(copy, this::reserved));
            graph.addNode(node);
            nodes.put(new Key(depth, copy, byproduct), node);
        }
        return node;
    }

    public void step(CraftNode current, SameStack resource, AutoCraftVisualStep step) {
        if (current == null)
            return;
        if (step.need() == 0 && step.willBeCreate() > 0) {
            CraftNode byproduct = child(current, resource, true);
            if (byproduct != null) {
                byproduct.addProduced(step.willBeCreate());
                graph.addQuantityEdge(current.getId(), byproduct.getId(), step.willBeCreate(), true);
            }
        } else {
            current.addAllocation(Math.max(0, step.have()), Math.max(0, step.create()));
        }
    }

    public void recipe(CraftNode node, PatternStack pattern, SameStack output, int operations) {
        if (node == null || operations <= 0)
            return;
        node.setPattern(pattern);
        node.setMatchedOutput(output.copy());
        node.addOperations(operations);
        node.addProduced((long) operations * output.getAmount());
    }

    public void cycle(CraftNode node) {
        if (node != null)
            node.setCycle(true);
    }

    private long reserved(SameStack resource) {
        long amount = 0;
        for (ICell cell : resource.isItem() ? itemCells : fluidCells) {
            List<StorageStack> stacks = cell.getStorageStack().get(resource.getKey());
            if (stacks == null)
                continue;
            for (StorageStack entry : stacks) {
                if (!(resource.isItem() ? SameStack.itemTagsEqual(entry.getTag(), resource.getStack().getTag())
                        : SameStack.exactTagsEqual(entry.getTag(), resource.getFluidStack().getTag())))
                    continue;
                amount += Math.max(0, Math.min(entry.getCount(), cell.getStacksForCraft().getOrDefault(entry.getSlot(),
                        0)));
            }
        }
        return amount;
    }
}
