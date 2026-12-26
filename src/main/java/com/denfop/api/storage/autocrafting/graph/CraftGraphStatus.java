package com.denfop.api.storage.autocrafting.graph;

import com.denfop.api.storage.autocrafting.*;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class CraftGraphStatus {
    public static final String KEY = "iu.autocraft.graph.v2.";

    private CraftGraphStatus() {}

    public static Component tr(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    public static String t(String key, Object... args) {
        return tr(key, args).getString();
    }

    public static String status(CraftNode n) {
        if (n.isCycle())
            return "cycle";
        if (n.getType() == CraftNodeType.BYPRODUCT)
            return "byproduct";
        if (n.isLive())
            return n.getPending() > 0 ? "running" : n.getRequiredLong() == 0 ? "done" : "waiting";
        if (n.getMissing() > 0)
            return "missing";
        if (n.getOperations() > 0 || n.getToCraft() > 0)
            return "craft";
        return "ready";
    }

    public static String label(CraftNode n) {
        return t("status." + status(n));
    }

    public static int color(CraftNode n) {
        return switch (status(n)) {
            case "cycle" -> 0xFFFFAC69;
            case "missing" -> 0xFFFFA1A1;
            case "running" -> 0xFFE1BDFF;
            case "waiting" -> 0xFFFFD58B;
            case "craft" -> 0xFFB0DAFF;
            case "byproduct" -> 0xFFE9CA8A;
            default -> 0xFFBCE4A8;
        };
    }

    private static Component name(SameStack stack) {
        if (stack != null && !stack.isEmpty()) {
            if (stack.isItem())
                return stack.getStack().getHoverName().copy();
            if (stack.isFluid())
                return stack.getFluidStack().getDisplayName().copy();
        }
        return tr("unknown_resource");
    }

    private static Component method(PatternStack p) {
        if (p.typeRecipe() == TypeRecipe.WORKBENCH)
            return Component.translatable("block.minecraft.crafting_table");
        if (p.typeRecipe() == TypeRecipe.BLOCK)
            return tr("machine");
        return tr("unknown_method");
    }

    public static String title(CraftNode n) {
        if (n.getType() == CraftNodeType.OPERATION)
            return "→ " + name(n.getStack()).getString();
        return name(n.getStack()).getString();
    }

    public static String searchText(CraftNode n) {
        return title(n) + (n.getPattern() == null ? "" : " " + method(n.getPattern()).getString());
    }

    private static String amount(SameStack stack, long value) {
        return value + (stack != null && stack.isFluid() ? " mB" : "");
    }

    private static String recipeId(PatternStack p) {
        if (p.location() == null)
            return null;
        String id = p.location().toString();
        return id.isBlank() || id.equals("minecraft:minecraft") ? null : id;
    }

    public static List<Component> details(CraftNode n) {
        return details(n, false);
    }

    public static List<Component> fullDetails(CraftNode n) {
        return details(n, true);
    }

    private static List<Component> details(CraftNode n, boolean full) {
        if (n == null)
            return Collections.emptyList();
        List<Component> lines = new ArrayList<>();
        boolean operation = n.getType() == CraftNodeType.OPERATION;
        SameStack stack = n.getStack();
        PatternStack pattern = n.getPattern();
        lines.add(operation ? tr("operation_output", name(stack)) : name(stack));
        lines.add(tr("state", label(n)));
        if (n.getType() == CraftNodeType.BYPRODUCT) {
            lines.add(tr("produced", amount(stack, n.getProduced())));
            return lines;
        }
        if (operation) {
            if (pattern != null)
                lines.add(tr("type", method(pattern)));
            lines.add(tr(n.isLive() ? "operations_remaining" : "operations", n.getOperations()));
            if (n.isLive()) {
                lines.add(tr("remaining", amount(stack, n.getRequiredLong())));
                lines.add(tr("pending", amount(stack, n.getPending())));
            } else
                lines.add(tr("produced", amount(stack, n.getProduced())));
        } else if (n.isLive()) {
            lines.add(tr("remaining", amount(stack, n.getRequiredLong())));
            lines.add(tr("pending", amount(stack, n.getPending())));
            if (n.getInitial() > 0)
                lines.add(tr("completed", amount(stack, Math.max(0, n.getInitial() - n.getRequiredLong())),
                        amount(stack, n.getInitial())));
            else
                lines.add(tr("unknown_progress"));
        } else {
            lines.add(tr("required", amount(stack, n.getRequiredLong())));
            lines.add(tr("allocated", amount(stack, n.getAllocated())));

            lines.add(tr("craft", amount(stack, Math.min(n.getToCraft(), Math.max(0, n.getRequiredLong() - n.getAllocated())))));
            if (n.getMissing() > 0)
                lines.add(tr("missing", amount(stack, n.getMissing())));
            if (n.getProduced() > 0)
                lines.add(tr("produced", amount(stack, n.getProduced())));
        }
        if (!operation && n.getReserved() > 0)
            lines.add(tr((n.isLive() || n.isJobReservation()) ? "reserved_job" : "reserved_other", amount(stack,
                    n.getReserved())));
        if (pattern != null) {
            if (!operation) {
                lines.add(tr("type", method(pattern)));
                lines.add(tr(n.isLive() ? "operations_remaining" : "operations", n.getOperations()));
            }
            if (full) {
                if (pattern.typeRecipe() == TypeRecipe.BLOCK)
                    lines.add(tr("machine_unspecified"));
                addRecipeRows(lines, "inputs_per_operation", pattern.inputs());
                addRecipeRows(lines, "outputs_per_operation", pattern.output());
                String id = recipeId(pattern);
                if (id != null)
                    lines.add(tr("recipe", id));
                if (n.getOperations() > 0)
                    lines.add(tr("no_estimate"));
            }
        }
        if (n.isCycle())
            lines.add(tr("cycle_reason"));
        else if (n.isLive() && n.getPending() == 0 && n.getRequiredLong() > 0)
            lines.add(tr("waiting_reason"));
        return lines;
    }

    private static void addRecipeRows(List<Component> lines, String heading, List<SameStack> stacks) {
        if (stacks == null)
            return;

        Map<SameStack, Long> totals = new LinkedHashMap<>();
        for (SameStack s : stacks)
            if (s != null && !s.isEmpty() && s.getAmount() > 0)
                totals.merge(s,(long) s.getAmount(), Long::sum);
        if (totals.isEmpty())
            return;
        lines.add(tr(heading));
        totals.forEach((s, count) -> lines.add(tr("recipe_row", name(s), amount(s, count))));
    }
}
