package com.denfop.api.storage.autocrafting.graph;

import com.denfop.api.storage.autocrafting.*;
import java.util.*;

public final class CraftGraphViews {
    private CraftGraphViews() {}

    public static CraftGraph production(CraftGraph source) {
        CraftGraph result = new CraftGraph();
        result.setRootNodeId(source.getRootNodeId());
        result.setBlocked(source.isBlocked());
        result.setIncomplete(source.isIncomplete());
        result.setActive(source.isActive());
        Map<Integer, Integer> operations = new HashMap<>();
        int next = source.getNodes().stream().mapToInt(CraftNode::getId).max().orElse(0) + 1;
        for (CraftNode n : source.getNodes()) {
            CraftNode copy = n.viewCopy(n.getId(), n.getType());
            copy.setDepth(n.getDepth() * 2);
            result.addNode(copy);
        }
        for (CraftNode n : source.getNodes())
            if (n.getOperations() > 0 && n.getPattern() != null) {
                CraftNode op = n.viewCopy(next++, CraftNodeType.OPERATION);
                op.setDepth(n.getDepth() * 2 + 1);
                result.addNode(op);
                operations.put(n.getId(), op.getId());
                result.addQuantityEdge(n.getId(), op.getId(), n.getProduced(), false);
            }
        for (CraftEdge edge : source.getEdges())
            result.addQuantityEdge(operations.getOrDefault(edge.getFromNodeId(), edge.getFromNodeId()), edge.getToNodeId(),
                    edge.getAmount(), edge.isByproduct());
        return result;
    }

    public static CraftGraph active(AutoCraftSystem system) {
        CraftGraph result = new CraftGraph();
        result.setActive(true);
        if (system == null || system.getAutoCraftOutput() == null)
            return result;
        AutoCraftOutput output = system.getAutoCraftOutput();
        CraftNode root = liveNode(0, output.getSameStack(), output.getPatternStack(), output.getAll(), output.getCreate(),
                output.getGraphInitial(), CraftNodeType.TARGET);
        result.addNode(root);
        result.setRootNodeId(0);
        Map<SameStack, List<CraftNode>> producers = new HashMap<>();
        for (AutoCraftStack step : system.getAutoStacks()) {
            if (result.size() >= 12000) {
                result.setIncomplete(true);
                break;
            }
            if (step == null || step.getSameStack() == null || step.getSameStack().isEmpty())
                continue;
            CraftNode node = liveNode(result.size(), step.getSameStack(), step.getPatternStack(), step.getAll(),
                    step.getCreate(), step.getGraphInitial(), CraftNodeType.CRAFTABLE);
            result.addNode(node);
            producers.computeIfAbsent(node.getStack(), k -> new ArrayList<>()).add(node);
        }
        List<CraftNode> jobs = new ArrayList<>(result.getNodes());
        Map<SameStack, CraftNode> resources = new HashMap<>();
        Map<SameStack, Long> reserveRemaining = new HashMap<>();
        Map<Integer, Long> supplyRemaining = new HashMap<>();
        for (CraftNode node : jobs)
            supplyRemaining.put(node.getId(), node.getRequiredLong());
        for (CraftNode job : jobs) {
            if (result.size() >= 12000) {
                result.setIncomplete(true);
                break;
            }
            if (job.getPattern() == null)
                continue;
            for (SameStack input : job.getPattern().inputs()) {
                if (input == null || input.isEmpty())
                    continue;
                long needed = (long) input.getAmount() * job.getOperations();
                if (needed <= 0)
                    continue;
                List<CraftNode> suppliers = producers.getOrDefault(input, Collections.emptyList());
                long remaining = needed;
                long availableReserve = reserveRemaining.computeIfAbsent(input, k -> (long) Math.max(0, system.getReservedAmount(k)));
                long used = Math.min(remaining, availableReserve);
                if (used > 0) {
                    CraftNode leaf = resources.get(input);
                    if (leaf == null) {
                        leaf = new CraftNode(result.size(), input.copy(), CraftNodeType.RESOURCE);
                        leaf.setReserved(system.getReservedAmount(input));
                        leaf.setJobReservation(true);
                        result.addNode(leaf);
                        resources.put(leaf.getStack(), leaf);
                    }
                    leaf.addDemand(used);
                    leaf.addAllocation(used, 0);
                    result.addQuantityEdge(job.getId(), leaf.getId(), used, false);
                    reserveRemaining.put(input, availableReserve - used);
                    remaining -= used;
                }
                for (CraftNode producer : suppliers) {
                    if (remaining <= 0)
                        break;
                    if (producer == job || result.collectDescendantsInclusive(producer.getId()).contains(job.getId()))
                        continue;
                    long supply = supplyRemaining.getOrDefault(producer.getId(), 0L),
                            share = Math.min(remaining, supply);
                    if (share > 0) {
                        result.addQuantityEdge(job.getId(), producer.getId(), share, false);
                        supplyRemaining.put(producer.getId(), supply - share);
                        remaining -= share;
                    }
                }
                if (remaining > 0) {
                    CraftNode leaf = resources.get(input);
                    if (leaf == null) {
                        leaf = new CraftNode(result.size(), input.copy(), CraftNodeType.RESOURCE);
                        leaf.setReserved(system.getReservedAmount(input));
                        leaf.setJobReservation(true);
                        result.addNode(leaf);
                        resources.put(leaf.getStack(), leaf);
                    }
                    leaf.addDemand(remaining);
                    result.addQuantityEdge(job.getId(), leaf.getId(), remaining, false);
                }
            }
        }

        for (CraftNode job : jobs)
            if (job != root && job.getParents().isEmpty())
                result.addQuantityEdge(root.getId(), job.getId(), 0, false);
        return result;
    }

    private static CraftNode liveNode(int id, SameStack stack, PatternStack pattern, int all, int pending,
            long initial, CraftNodeType type) {
        CraftNode n = new CraftNode(id, stack.copy(), type);
        n.setPattern(pattern);
        n.addDemand(Math.max(0, all));
        n.setLive(true);
        n.setPending(Math.max(0, Math.min(all, pending)));
        n.setInitial(initial);
        long operations = (Math.max(0L,(long) all - pending) + Math.max(1, stack.getAmount()) - 1) / Math.max(1,
                stack.getAmount());
        n.addOperations(operations);
        n.addProduced(Math.max(0, all));
        return n;
    }
}
