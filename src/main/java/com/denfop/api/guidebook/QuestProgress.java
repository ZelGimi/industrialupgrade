package com.denfop.api.guidebook;

import com.denfop.events.WorldSavedDataIU;
import com.denfop.network.packet.PacketUpdateInformationAboutQuestsPlayer;
import com.denfop.utils.ExperienceUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.access.ItemAccess;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class QuestProgress {

    public static final String MAIN_TAB = "iu.guidetab.main";
    private static final String TAB_PREFIX = "iu.guidetab.";
    private static final String QUEST_PREFIX = "iu.guide_quest_name.";
    private static final String SCHEMA = "industrialupgrade:quest_schema";
    private static final String CURRENT_SCHEMA = "3";
    private static final List<EquipmentSlot> EXTRA_INVENTORY = List.of(
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND);
    private static final Set<String> RETIRED_QUESTS = Set.of(
            QUEST_PREFIX + "liquid_latex_v2", QUEST_PREFIX + "hydrogen_sulfide_v2",
            QUEST_PREFIX + "sulfur_oxide_v2", QUEST_PREFIX + "sulfuric_acid_v2");
    private static final Map<QuestId, Quest> QUESTS = new LinkedHashMap<>();
    private static List<QuestId> orderedQuests = List.of();

    private QuestProgress() {}

    static void initialize() {
        QUESTS.clear();
        for (GuideTab tab : GuideBookCore.instance.getGuideTabs()) {
            for (Quest quest : GuideBookCore.instance.getGuideTabListMap().getOrDefault(tab, List.of())) {
                QuestId id = new QuestId(tab.unLocalized, quest.unLocalizedName);
                if (QUESTS.putIfAbsent(id, quest) != null) {
                    throw new IllegalStateException("Duplicate guidebook quest " + id);
                }
                if (quest.itemStacks.stream().anyMatch(ItemStack::isEmpty)
                        || quest.fluidStacks.stream().anyMatch(FluidStack::isEmpty)) {
                    throw new IllegalStateException("Empty requirement in guidebook quest " + id);
                }
            }
        }
        Set<QuestId> validated = new LinkedHashSet<>();
        for (QuestId id : QUESTS.keySet()) {
            validateDependencies(id, validated, new LinkedHashSet<>());
        }
        orderedQuests = List.copyOf(QUESTS.keySet());
    }

    private static void validateDependencies(QuestId id, Set<QuestId> validated, Set<QuestId> visiting) {
        if (validated.contains(id)) return;
        Quest quest = QUESTS.get(id);
        if (quest == null || !visiting.add(id)) {
            throw new IllegalStateException("Invalid guidebook dependency " + id + " along " + visiting);
        }
        if (quest.hasPrev) {
            validateDependencies(new QuestId(id.tab(), quest.prevName), validated, visiting);
        }
        visiting.remove(id);
        validated.add(id);
    }

    static void newProgress(Map<String, List<String>> progress) {
        addMissingTabs(progress);
        progress.put(SCHEMA, List.of(CURRENT_SCHEMA));
    }

    static boolean migrate(Map<String, List<String>> progress) {
        Map<String, List<String>> oldProgress = new HashMap<>(progress);
        if (!progress.containsKey(SCHEMA)) {
            List<String> reactors = progress.get(TAB_PREFIX + "improvedElectricTab");
            if (reactors != null) {
                List<String> updated = new ArrayList<>(reactors);
                updated.add(QUEST_PREFIX + "gas_controller");
                progress.put(TAB_PREFIX + "improvedElectricTab", updated);
            }
            List<String> lenses = progress.get(TAB_PREFIX + "perElectricTab");
            if (lenses != null) {
                List<String> updated = new ArrayList<>(lenses.size());
                for (String lens : lenses) {
                    updated.add(switch (lens) {
                        case QUEST_PREFIX + "research_lens_5" -> QUEST_PREFIX + "research_lens_6";
                        case QUEST_PREFIX + "research_lens_6" -> QUEST_PREFIX + "research_lens_7";
                        default -> lens;
                    });
                }
                progress.put(TAB_PREFIX + "perElectricTab", updated);
            }
        }
        addMissingTabs(progress);
        for (GuideTab tab : GuideBookCore.instance.getGuideTabs()) {
            var unique = new LinkedHashSet<>(progress.get(tab.unLocalized));
            unique.removeAll(RETIRED_QUESTS);
            progress.put(tab.unLocalized, new ArrayList<>(unique));
        }
        progress.put(SCHEMA, List.of(CURRENT_SCHEMA));
        return !progress.equals(oldProgress);
    }

    private static void addMissingTabs(Map<String, List<String>> progress) {
        for (GuideTab tab : GuideBookCore.instance.getGuideTabs()) {
            progress.computeIfAbsent(tab.unLocalized, key -> {
                List<String> pending = new ArrayList<>();
                for (Quest quest : GuideBookCore.instance.getGuideTabListMap().getOrDefault(tab, List.of())) {
                    pending.add(quest.unLocalizedName);
                }
                return pending;
            });
        }
    }

    public static boolean canAttempt(Map<String, List<String>> progress, String tab, Quest quest) {
        if (progress == null || QUESTS.get(new QuestId(tab, quest.unLocalizedName)) != quest) return false;
        List<String> pending = progress.get(tab);
        return pending != null && pending.contains(quest.unLocalizedName)
                && (!quest.hasPrev || !pending.contains(quest.prevName));
    }

    public static boolean informational(Quest quest) {
        return quest.itemStacks.isEmpty() && quest.fluidStacks.isEmpty();
    }

    public static boolean matches(Player player, Quest quest) {
        if (informational(quest)) return false;
        Map<Item, Long> wantedItems = new HashMap<>();
        for (ItemStack stack : quest.itemStacks) wantedItems.merge(stack.getItem(), (long) stack.getCount(), Long::sum);
        Map<Fluid, Long> wantedFluids = new HashMap<>();
        for (FluidStack stack : quest.fluidStacks) wantedFluids.merge(stack.getFluid(), (long) stack.getAmount(), Long::sum);

        List<ItemStack> inventory = new ArrayList<>(player.getInventory().getNonEquipmentItems());
        for (EquipmentSlot slot : EXTRA_INVENTORY) inventory.add(player.getItemBySlot(slot));

        for (ItemStack stack : inventory) {
            if (stack.isEmpty()) continue;
            wantedItems.computeIfPresent(stack.getItem(), (item, remaining) -> remaining <= stack.getCount()
                    ? null : remaining - stack.getCount());
            if (!wantedFluids.isEmpty()) {
                var handler = ItemAccess.forStack(stack.copyWithCount(1)).getCapability(Capabilities.Fluid.ITEM);
                if (handler != null) {
                    for (int tank = 0; tank < handler.size(); tank++) {
                        var resource = handler.getResource(tank);
                        if (resource.isEmpty()) continue;
                        int contents = handler.getAmountAsInt(tank);
                        long total = (long) contents * stack.getCount();
                        wantedFluids.computeIfPresent(resource.getFluid(), (fluid, remaining) -> remaining <= total
                                ? null : remaining - total);
                    }
                }
            }
            if (wantedItems.isEmpty() && wantedFluids.isEmpty()) return true;
        }
        return false;
    }

    private enum Action { AUTOMATIC, CONFIRM, SKIP }


    public static boolean tryComplete(ServerPlayer player, String tab, String quest) {
        return finish(player, new QuestId(tab, quest), GuideBookCore.uuidGuideMap.get(player.getUUID()), Action.CONFIRM);
    }

    public static boolean trySkip(ServerPlayer player, String tab, String quest) {
        return finish(player, new QuestId(tab, quest), GuideBookCore.uuidGuideMap.get(player.getUUID()), Action.SKIP);
    }

    public static void tick(ServerPlayer player) {
        var progress = GuideBookCore.uuidGuideMap.get(player.getUUID());
        int size = orderedQuests.size();
        if (progress == null || size == 0) return;
        int limit = Math.min(12, size);
        int start = Math.floorMod((long) player.tickCount * limit, size);
        boolean changed = false;
        for (int index = 0; index < limit; index++) {
            if (finish(player, orderedQuests.get((start + index) % size), progress, Action.AUTOMATIC)) changed = true;
        }
        if (changed) new PacketUpdateInformationAboutQuestsPlayer(progress, player);
    }

    private static boolean finish(ServerPlayer player, QuestId id, Map<String, List<String>> progress, Action action) {
        Quest quest = QUESTS.get(id);
        if (quest == null || !canAttempt(progress, id.tab(), quest)) return false;
        boolean allowed = switch (action) {
            case AUTOMATIC -> !informational(quest) && matches(player, quest);
            case CONFIRM -> informational(quest) || matches(player, quest);
            case SKIP -> !informational(quest);
        };
        if (!allowed) return false;
        progress.get(id.tab()).removeIf(id.quest()::equals);
        if (action != Action.SKIP) ExperienceUtils.addPlayerXP(player, 20);
        markDirty();
        return true;
    }

    static void markDirty() {
        var data = WorldSavedDataIU.getActive();
        if (data != null) data.setDirty();
    }

    private record QuestId(String tab, String quest) {}
}
