package com.denfop.api.guidebook;

import com.denfop.events.WorldSavedDataIU;
import com.denfop.network.packet.PacketUpdateInformationAboutQuestsPlayer;
import com.denfop.utils.ExperienceUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import java.util.*;

public final class QuestProgress {
    private static final String TAB = "iu.guidetab.";
    private static final String Q = "iu.guide_quest_name.";
    private static final String VERSION = "industrialupgrade:quest_schema";
    private static final String V2 = "3";

    public enum Mode {
        ALL_OF, ANY_OF
    }

    public record Ref(String tab, String quest) {}

    private record Rule(Mode mode, List<Ref> dependencies) {}
    private static final Map<Ref, Quest> NODES = new LinkedHashMap<>();
    private static final Map<Ref, Rule> RULES = new LinkedHashMap<>();
    private static final Map<Quest, Ref> REFS = new IdentityHashMap<>();
    private static final Map<UUID, Map<String, List<String>>> CLIENT = new HashMap<>();
    private static List<Ref> ordered = List.of();

    private QuestProgress() {}

    private static Ref ref(String tab, String quest) {
        return new Ref(TAB + tab, Q + quest);
    }

    public static boolean informational(Quest q) {
        return q.itemStacks.isEmpty() && q.fluidStacks.isEmpty();
    }

    public static boolean technology(Quest q) {
        Ref r = REFS.get(q);
        return r != null && !r.tab().equals(TAB + "main");
    }

    public static void initializeGraph() {
        NODES.clear();
        RULES.clear();
        REFS.clear();
        for (GuideTab tab : GuideBookCore.instance.getGuideTabs()) {
            for (Quest q : GuideBookCore.instance.getGuideTabListMap().getOrDefault(tab, List.of())) {
                Ref r = new Ref(tab.unLocalized, q.unLocalizedName);
                if (q.itemStacks.stream().anyMatch(ItemStack::isEmpty) || q.fluidStacks.stream().anyMatch(FluidStack::isEmpty))
                    throw new IllegalStateException("Empty requirement: " + r);
                if (NODES.putIfAbsent(r, q) != null)
                    throw new IllegalStateException("Duplicate quest: " + r);
                REFS.put(q, r);
                RULES.put(r, new Rule(Mode.ALL_OF, q.hasPrev ? List.of(new Ref(r.tab(), q.prevName)) : List.of()));
            }
        }
        validate();
        ordered = List.copyOf(NODES.keySet());

        for (var entry : RULES.entrySet()) {
            Quest q = NODES.get(entry.getKey());
            q.hasPrev = false;
            q.prevName = null;
            for (Ref dependency : entry.getValue().dependencies()) {
                if (!dependency.tab().equals(entry.getKey().tab()))
                    continue;
                Quest p = NODES.get(dependency);
                q.hasPrev = true;
                q.prevName = p.unLocalizedName;
                q.prevX = p.x;
                q.prevY = p.y;
                q.prevShape = p.shape;
                break;
            }
        }
    }

    private static void rule(String tab, String quest, Mode mode, Ref... dependencies) {
        Ref r = ref(tab, quest);
        if (!NODES.containsKey(r))
            throw new IllegalStateException("Unknown quest " + r);
        RULES.put(r, new Rule(mode, List.of(dependencies)));
    }

    public static void validate() {
        Map<Ref, Integer> state = new HashMap<>();
        for (Ref r : NODES.keySet())
            visit(r, state);
    }

    private static void visit(Ref r, Map<Ref, Integer> state) {
        if (!NODES.containsKey(r))
            throw new IllegalStateException("Unknown dependency " + r);
        int s = state.getOrDefault(r, 0);
        if (s == 2)
            return;
        if (s == 1)
            throw new IllegalStateException("Quest dependency cycle: " + r);
        state.put(r, 1);
        for (Ref p : RULES.get(r).dependencies())
            visit(p, state);
        state.put(r, 2);
    }

    public static Map<String, List<String>> clientData(UUID uuid) {
        return CLIENT.get(uuid);
    }

    public static void setClientData(UUID uuid, Map<String, List<String>> map) {
        Map<String, List<String>> copy = new HashMap<>();
        map.forEach((k, v) -> copy.put(k, List.copyOf(v)));
        CLIENT.put(uuid, Collections.unmodifiableMap(copy));
    }

    private static boolean pending(Map<String, List<String>> map, Ref r) {
        if (map == null)
            return false;
        List<String> list = map.get(r.tab());
        return list != null && list.contains(r.quest());
    }

    private static boolean completed(Map<String, List<String>> map, Ref r) {
        return map != null && map.containsKey(r.tab()) && !pending(map, r);
    }

    public static boolean dependenciesMet(Quest q, Map<String, List<String>> map) {
        Rule rule = RULES.get(REFS.get(q));
        if (rule == null || rule.dependencies().isEmpty())
            return true;
        if (rule.mode() == Mode.ANY_OF)
            return rule.dependencies().stream().anyMatch(r -> completed(map, r));
        return rule.dependencies().stream().allMatch(r -> completed(map, r));
    }

    public static boolean clientPending(Player player, Quest q) {
        Ref r = REFS.get(q);
        return r != null && pending(clientData(player.getUUID()), r);
    }

    public static boolean matches(Player player, Quest q) {
        if (informational(q))
            return true;

        List<ItemStack> items = new ArrayList<>();
        for (ItemStack req : q.itemStacks) {
            if (req.isEmpty())
                return false;
            ItemStack same = null;
            for (ItemStack r : items)
                if (ItemStack.isSameItem(r, req)) {
                    same = r;
                    break;
                }
            if (same == null)
                items.add(req.copy());
            else
                same.grow(req.getCount());
        }
        List<ItemStack> inventory = new ArrayList<>(player.getInventory().items);
        inventory.addAll(player.getInventory().armor);
        inventory.addAll(player.getInventory().offhand);
        for (ItemStack req : items) {
            long count = 0;
            for (ItemStack stack : inventory)
                if (!stack.isEmpty() && ItemStack.isSameItem(stack, req))
                    count += stack.getCount();
            if (count < req.getCount())
                return false;
        }
        List<FluidStack> fluids = new ArrayList<>();
        for (FluidStack req : q.fluidStacks) {
            if (req.isEmpty())
                return false;
            FluidStack same = null;
            for (FluidStack r : fluids)
                if (sameFluid(r, req)) {
                    same = r;
                    break;
                }
            if (same == null)
                fluids.add(req.copy());
            else
                same.setAmount(Math.addExact(same.getAmount(), req.getAmount()));
        }
        for (FluidStack req : fluids) {
            long count = 0;
            for (ItemStack stack : inventory) {
                if (stack.isEmpty())
                    continue;
                try {
                    var handler = FluidUtil.getFluidHandler(stack).orElse(null);
                    if (handler == null)
                        continue;
                    long contained = 0;
                    for (int tank = 0; tank < handler.getTanks(); tank++) {
                        FluidStack got = handler.getFluidInTank(tank);
                        if (!got.isEmpty() && sameFluid(got, req))
                            contained += got.getAmount();
                    }
                    count += contained;
                } catch (RuntimeException invalidCapability) {
                    continue;
                }
                if (count >= req.getAmount())
                    break;
            }
            if (count < req.getAmount())
                return false;
        }
        return true;
    }

    private static boolean sameFluid(FluidStack a, FluidStack b) {
        return FluidStack.isSameFluid(a, b);
    }

    public static void markDirty() {
        var data = WorldSavedDataIU.getActive();
        if (data != null)
            data.setDirty();
    }

    private static boolean finish(ServerPlayer p, Ref r, Map<String, List<String>> map, boolean skip, boolean manual) {
        Quest q = NODES.get(r);
        if (q == null || !pending(map, r) || !dependenciesMet(q, map))
            return false;
        if (skip) {
            if (informational(q))
                return false;
        } else {
            if ((!manual && informational(q)) || !matches(p, q))
                return false;
        }
        List<String> list = map.get(r.tab());
        if (!list.remove(r.quest()))
            return false;
        list.removeIf(r.quest()::equals);
        markDirty();
        if (!skip)
            ExperienceUtils.addPlayerXP(p, 20);
        return true;
    }

    public static void request(ServerPlayer p, String tab, String id) {
        Map<String, List<String>> map = GuideBookCore.uuidGuideMap.get(p.getUUID());
        if (map == null)
            return;
        if (finish(p, new Ref(tab, id), map, false, true))
            new PacketUpdateInformationAboutQuestsPlayer(map, p);
    }

    public static void skip(ServerPlayer p, String tab, String id) {
        Map<String, List<String>> map = GuideBookCore.uuidGuideMap.get(p.getUUID());
        if (map == null)
            return;
        if (finish(p, new Ref(tab, id), map, true, true))
            new PacketUpdateInformationAboutQuestsPlayer(map, p);
    }

    public static void tick(ServerPlayer p) {
        Map<String, List<String>> map = GuideBookCore.uuidGuideMap.get(p.getUUID());
        if (map == null || ordered.isEmpty())
            return;
        boolean changed = false;
        int limit = Math.min(12, ordered.size());
        int start = (int) Math.floorMod((long) p.tickCount * limit, ordered.size());
        for (int i = 0; i < limit; i++)
            if (finish(p, ordered.get((start + i) % ordered.size()), map, false, false))
                changed = true;
        if (changed)
            new PacketUpdateInformationAboutQuestsPlayer(map, p);
    }

    public static void migrate(Map<String, List<String>> map) {
        if (map == null)
            return;
        if (!map.containsKey(VERSION)) {
            List<String> reactor = map.get(TAB + "improvedElectricTab");
            if (reactor != null && !reactor.contains(Q + "gas_controller"))
                reactor.add(Q + "gas_controller");
            List<String> lenses = map.get(TAB + "perElectricTab");
            if (lenses != null) {
                boolean six = lenses.contains(Q + "research_lens_5"),
                        seven = lenses.contains(Q + "research_lens_6");
                lenses.removeIf(x -> x.equals(Q + "research_lens_5") || x.equals(Q + "research_lens_6"));
                if (six)
                    lenses.add(Q + "research_lens_6");
                if (seven)
                    lenses.add(Q + "research_lens_7");
            }
            for (Ref r : NODES.keySet())
                if (r.quest().endsWith("_v2") && map.containsKey(r.tab()))
                    map.get(r.tab()).add(r.quest());
        }
        for (GuideTab tab : GuideBookCore.instance.getGuideTabs()) {
            map.computeIfAbsent(tab.unLocalized, k -> {
                List<String> l = new ArrayList<>();
                for (Quest q : GuideBookCore.instance.getGuideTabListMap().getOrDefault(tab, List.of()))
                    l.add(q.unLocalizedName);
                return l;
            });
            map.put(tab.unLocalized, new ArrayList<>(new LinkedHashSet<>(map.get(tab.unLocalized))));
        }

        for (String tab : List.of(TAB + "primal", TAB + "steamTab")) {
            List<String> pending = map.get(tab);
            if (pending != null)
                pending.removeIf(id -> id.equals(Q + "liquid_latex_v2")
                        || id.equals(Q + "hydrogen_sulfide_v2") || id.equals(Q + "sulfur_oxide_v2")
                        || id.equals(Q + "sulfuric_acid_v2"));
        }
        map.put(VERSION, new ArrayList<>(List.of(V2)));
    }
}
