package com.denfop.api.storage.autocrafting.graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class CraftGraphLayout {
    public static final float NODE_WIDTH = 18.0f;
    public static final float NODE_HEIGHT = 18.0f;
    public static final float H_SPACING = 10.0f;
    public static final float V_SPACING = 20.0f;

    public void layout(CraftGraph graph) {
        if (graph == null || !graph.isLayoutDirty()) {
            return;
        }
        Map<Integer, Integer> ranks = dependencyRanks(graph);
        Map<Integer, List<CraftNode>> layers = new TreeMap<>();
        for (CraftNode node : graph.getNodes()) {

            node.setDepth(ranks.getOrDefault(node.getId(), node.getDepth()));
            layers.computeIfAbsent(node.getDepth(), depth -> new ArrayList<>()).add(node);
        }
        List<List<CraftNode>> order = new ArrayList<>(layers.values());
        for (List<CraftNode> layer : order) {
            layer.sort(Comparator.comparingInt(CraftNode::getId));
            position(layer);
        }

        for (int pass = 0; pass < 6; pass++) {
            boolean down = pass % 2 == 0;
            for (int i = 0; i < order.size(); i++) {
                List<CraftNode> layer = order.get(down ? i : order.size() - 1 - i);
                Map<Integer, Double> centers = new HashMap<>();
                for (CraftNode node : layer) {
                    centers.put(node.getId(), neighborCenter(graph, node, down));
                }
                layer.sort(Comparator.comparingDouble((CraftNode node) -> centers.get(node.getId()))
                        .thenComparingInt(CraftNode::getId));
                position(layer);
            }
        }
        graph.setLayoutDirty(false);
    }

    private static Map<Integer, Integer> dependencyRanks(CraftGraph graph) {
        Map<Integer, Integer> remainingParents = new HashMap<>();
        Map<Integer, Integer> pendingRanks = new HashMap<>();
        Map<Integer, Integer> ranks = new HashMap<>();
        var ready = new ArrayDeque<CraftNode>();
        for (CraftNode node : graph.getNodes()) {
            remainingParents.put(node.getId(), node.getParents().size());
            if (node.getParents().isEmpty()) {
                ready.add(node);
            }
        }
        while (!ready.isEmpty()) {
            CraftNode node = ready.remove();
            int rank = pendingRanks.getOrDefault(node.getId(), 0);
            ranks.put(node.getId(), rank);
            for (int id : node.getChildren()) {
                Integer remaining = remainingParents.computeIfPresent(id, (child, count) -> count - 1);
                if (remaining != null) {
                    pendingRanks.merge(id, rank + 1, Math::max);
                    if (remaining == 0) {
                        ready.add(graph.getNode(id));
                    }
                }
            }
        }
        return ranks;
    }

    private static double neighborCenter(CraftGraph graph, CraftNode node, boolean down) {
        List<Integer> neighbors = down ? node.getParents() : node.getChildren();
        double sum = 0;
        int count = 0;
        for (int id : neighbors) {
            CraftNode neighbor = graph.getNode(id);
            if (neighbor != null && (down ? neighbor.getDepth() < node.getDepth() : neighbor.getDepth() > node.getDepth())) {
                sum += neighbor.getX();
                count++;
            }
        }
        return count == 0 ? node.getX() : sum / count;
    }

    private static void position(List<CraftNode> layer) {
        float center = (layer.size() - 1) / 2.0f;
        for (int i = 0; i < layer.size(); i++) {
            CraftNode node = layer.get(i);
            node.setX((i - center) * (NODE_WIDTH + H_SPACING));
            node.setY(node.getDepth() * V_SPACING);
        }
    }
}
