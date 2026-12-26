package com.denfop.api.storage.autocrafting.graph;

import java.util.*;

public class CraftGraphLayout {
    public static final float NODE_WIDTH = 124, NODE_HEIGHT = 52,
            H_SPACING = 28, V_SPACING = 92;

    public void layout(CraftGraph graph) {
        if (graph == null || !graph.isLayoutDirty())
            return;
        Map<Integer, Integer> degrees = new HashMap<>(), ranks = new HashMap<>();
        PriorityQueue<Integer> ready = new PriorityQueue<>();
        for (CraftNode n : graph.getNodes()) {
            degrees.put(n.getId(), n.getParents().size());
            ranks.put(n.getId(), 0);
            if (n.getParents().isEmpty())
                ready.add(n.getId());
        }
        int processed = 0;
        while (!ready.isEmpty()) {
            int id = ready.remove();
            processed++;
            CraftNode n = graph.getNode(id);
            for (int child : n.getChildren()) {
                ranks.merge(child, ranks.get(id) + 1, Math::max);
                if (degrees.computeIfPresent(child,(k, d) -> d - 1) == 0)
                    ready.add(child);
            }
        }
        if (processed != graph.size())
            graph.setIncomplete(true);
        Map<Integer, List<CraftNode>> layers = new TreeMap<>();
        for (CraftNode n : graph.getNodes()) {
            n.setDepth(ranks.getOrDefault(n.getId(), 0));
            layers.computeIfAbsent(n.getDepth(), k -> new ArrayList<>()).add(n);
        }
        for (List<CraftNode> layer : layers.values()) {
            layer.sort(Comparator.comparingInt(CraftNode::getId));
            position(layer);
        }
        List<List<CraftNode>> order = new ArrayList<>(layers.values());
        for (int pass = 0; pass < 6; pass++) {
            boolean down = pass % 2 == 0;
            for (int i = 0; i < order.size(); i++) {
                List<CraftNode> layer = order.get(down ? i : order.size() - 1 - i);
                Map<Integer, Double> bary = new HashMap<>();
                for (CraftNode n : layer) {
                    List<Integer> peers = down ? n.getParents() : n.getChildren();
                    double sum = 0;
                    int count = 0;
                    for (int peer : peers) {
                        CraftNode p = graph.getNode(peer);
                        if (p != null) {
                            sum += p.getX();
                            count++;
                        }
                    }
                    bary.put(n.getId(), count == 0 ? (double) n.getX() : sum / count);
                }
                layer.sort(Comparator.<CraftNode> comparingDouble(n -> bary.get(n.getId())).thenComparingInt(CraftNode::getId));
                position(layer);
            }
        }
        graph.setLayoutDirty(false);
    }

    private static void position(List<CraftNode> layer) {
        float step = NODE_WIDTH + H_SPACING;
        for (int i = 0; i < layer.size(); i++) {
            CraftNode n = layer.get(i);
            n.setX((i - (layer.size() - 1) / 2f) * step);
            n.setY(n.getDepth() * V_SPACING);
        }
    }
}
