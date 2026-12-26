package com.denfop.api.storage.autocrafting.graph;

import java.util.*;

public final class CraftGraphRenderCache {
    public record Route(CraftEdge edge, CraftNode from, CraftNode to, double x1, double y1, double x2, double y2) {}
    private CraftGraph current;
    private final NavigableMap<Integer, List<CraftNode>> rows = new TreeMap<>();
    private final List<Route> routes = new ArrayList<>();

    public void ensure(CraftGraph graph) {
        if (current == graph && !graph.isLayoutDirty())
            return;
        current = graph;
        rows.clear();
        routes.clear();
        for (CraftNode n : graph.getNodes())
            rows.computeIfAbsent(n.getDepth(), k -> new ArrayList<>()).add(n);
        for (List<CraftNode> row : rows.values())
            row.sort(Comparator.comparingDouble(CraftNode::getX));
        for (CraftEdge e : graph.getEdges()) {
            CraftNode a = graph.getNode(e.getFromNodeId()), b = graph.getNode(e.getToNodeId());
            if (a != null && b != null)
                routes.add(new Route(e, a, b, a.getX(), a.getY() + CraftGraphLayout.NODE_HEIGHT / 2, b.getX(),
                        b.getY() - CraftGraphLayout.NODE_HEIGHT / 2));
        }
    }

    public List<Route> routes() {
        return routes;
    }

    public List<CraftNode> nodes(double left, double top, double right, double bottom) {
        double halfW = CraftGraphLayout.NODE_WIDTH / 2, halfH = CraftGraphLayout.NODE_HEIGHT / 2;
        int lo = (int) Math.floor((top - halfH) / CraftGraphLayout.V_SPACING),
                hi = (int) Math.ceil((bottom + halfH) / CraftGraphLayout.V_SPACING);
        List<CraftNode> result = new ArrayList<>();
        for (List<CraftNode> row : rows.subMap(lo, true, hi, true).values()) {
            int l = 0, r = row.size();
            while (l < r) {
                int m = (l + r) >>> 1;
                if (row.get(m).getX() < left - halfW)
                    l = m + 1;
                else
                    r = m;
            }
            for (int i = l; i < row.size(); i++) {
                CraftNode n = row.get(i);
                if (n.getX() > right + halfW)
                    break;
                if (n.getY() + halfH >= top && n.getY() - halfH <= bottom)
                    result.add(n);
            }
        }
        return result;
    }
}
