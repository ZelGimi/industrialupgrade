package com.denfop.api.storage.autocrafting.graph;

import com.denfop.api.storage.autocrafting.PatternStack;
import com.denfop.api.storage.autocrafting.SameStack;

import java.util.HashMap;
import java.util.Map;


public final class CraftPlanTrace {
    private static final int MAX_NODES = 12_000;
    private static final int MAX_EDGES = MAX_NODES * 4;
    private static final int MAX_DEPTH = 128;

    private final CraftGraph graph = new CraftGraph();
    private final Map<NodeKey, CraftNode> nodes = new HashMap<>();
    private final CraftNode root;

    private record NodeKey(int depth, SameStack resource, CraftNodeType type) {}

    public CraftPlanTrace(SameStack output) {
        this.root = new CraftNode(0, output.copy(), CraftNodeType.TARGET);
        this.root.setRequiredAmount(output.getAmount());
        this.graph.addNode(this.root);
        this.graph.setRootNodeId(this.root.getId());
    }

    public CraftGraph graph() {
        return this.graph;
    }

    public CraftNode root() {
        return this.root;
    }

    public CraftNode ingredient(CraftNode parent, SameStack resource, CraftNodeType type, int required, int available) {
        CraftNode child = this.child(parent, resource, type);
        if (child != null) {
            child.setRequiredAmount(addDisplayCount(child.getRequiredAmount(), required));
            child.setAvailableAmount(addDisplayCount(child.getAvailableAmount(), available));
        }
        return child;
    }

    public void recipe(CraftNode node, PatternStack pattern, SameStack output, int produced) {
        if (node != null) {
            node.setPattern(pattern);
            node.setMatchedOutput(output.copy());
            node.setCraftAmount(addDisplayCount(node.getCraftAmount(), produced));
        }
    }

    public void byproduct(CraftNode parent, SameStack resource, int produced) {
        CraftNode node = this.child(parent, resource, CraftNodeType.BYPRODUCT);
        if (node != null) {
            node.setCraftAmount(addDisplayCount(node.getCraftAmount(), produced));
        }
    }

    private CraftNode child(CraftNode parent, SameStack resource, CraftNodeType type) {
        if (parent == null || resource.isEmpty()) {
            return null;
        }
        int depth = parent.getDepth() + 1;
        if (depth > MAX_DEPTH) {
            this.graph.setIncomplete(true);
            return null;
        }

        CraftNode node = this.nodes.get(new NodeKey(depth, resource, type));
        if (node != null && node.getParents().contains(parent.getId())) {
            return node;
        }
        if (this.graph.getEdges().size() >= MAX_EDGES || (node == null && this.graph.size() >= MAX_NODES)) {
            this.graph.setIncomplete(true);
            return null;
        }
        if (node == null) {
            SameStack copy = resource.copy();
            node = new CraftNode(this.graph.size(), copy, type);
            node.setDepth(depth);
            this.graph.addNode(node);
            this.nodes.put(new NodeKey(depth, copy, type), node);
        }
        this.graph.addEdge(new CraftEdge(parent.getId(), node.getId()));
        return node;
    }

    private static int addDisplayCount(int first, int second) {
        return (int) Math.min(Integer.MAX_VALUE, (long) first + second);
    }
}
