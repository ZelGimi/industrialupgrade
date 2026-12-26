package com.denfop.api.storage.autocrafting;

import com.denfop.api.storage.StorageStack;
import com.denfop.api.storage.autocrafting.graph.CraftGraph;
import com.denfop.api.storage.autocrafting.graph.CraftNode;
import com.denfop.api.storage.autocrafting.graph.CraftNodeType;
import com.denfop.api.storage.autocrafting.graph.CraftPlanTrace;
import com.denfop.api.storage.cell.ICell;
import com.denfop.utils.ModUtils;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.*;

public class AutoCraftSystemVisual {

    private final SameStack output;
    private CraftGraph craftGraph;
    private final Map<Identifier, List<PatternStack>> patternCacheItem = new HashMap<>();
    private final Map<Identifier, List<PatternStack>> patternCacheFluid = new HashMap<>();
    Map<Pair<PatternStack, SameStack>, AutoCraftStack> patternStackList = new HashMap<>();
    boolean canAdd = true;
    AutoCraftOutput autoCraftOutput;
    List<AutoCraftVisualStep> visualSteps = new LinkedList<>();
    Map<SameStack, Integer> stacksForCraft = new HashMap<>();

    public AutoCraftSystemVisual(SameStack stack) {
        this.output = stack;
    }

    public static AutoCraftSystemVisual readFromNBT(CompoundTag tag, RegistryAccess access) {
        SameStack output = SameStack.readFromNBT(tag.getCompoundOrEmpty("Output"), access);
        AutoCraftSystemVisual system = new AutoCraftSystemVisual(output);
        ListTag list = tag.getListOrEmpty("PatternStacks");
        for (Tag value : list) {
            if (!(value instanceof CompoundTag stackTag)) {
                continue;
            }
            AutoCraftStack stack = AutoCraftStack.readFromNBT(stackTag, access);
            system.patternStackList.put(Pair.of(stack.getPatternStack(), stack.getSameStack()), stack);
        }

        if (tag.contains("CanAdd")) {
            system.canAdd = tag.getBooleanOr("CanAdd", false);
        }
        if (tag.contains("AutoCraftOutput")) {
            system.autoCraftOutput = AutoCraftOutput.readFromNBT(tag.getCompoundOrEmpty("AutoCraftOutput"), access);
        }
        ListTag craftList = tag.getListOrEmpty("StacksForCraft");

        for (Tag value : craftList) {
            if (!(value instanceof CompoundTag element)) {
                continue;
            }

            SameStack stack =
                    SameStack.readFromNBT(element.getCompoundOrEmpty("Stack"), access);
            int count = element.getIntOr("Count", 0);
            system.stacksForCraft.merge(stack, count, Integer::sum);
        }
        return system;
    }

    private void buildPatternCache(List<PatternStack> patterns) {
        patternCacheItem.clear();
        patternCacheFluid.clear();

        for (PatternStack ps : patterns) {
            for (SameStack s : ps.output()) {
                if (s.isItem()) {
                    Identifier rl = BuiltInRegistries.ITEM.getKey(s.getStack().getItem());
                    patternCacheItem.computeIfAbsent(rl, k -> new ArrayList<>()).add(ps);
                } else if (s.isFluid()) {
                    Identifier rl = BuiltInRegistries.FLUID.getKey(s.getFluidStack().getFluid());
                    patternCacheFluid.computeIfAbsent(rl, k -> new ArrayList<>()).add(ps);
                }
            }
        }
    }

    public void create(List<PatternStack> patterns, List<ICell> cellItemStack, List<ICell> cellFluidStack) {
        create(patterns, cellItemStack, cellFluidStack, false);
    }

    public void createPreview(List<PatternStack> patterns, List<ICell> itemCells, List<ICell> fluidCells) {
        create(patterns, itemCells, fluidCells, true);
    }

    private void create(List<PatternStack> patterns, List<ICell> cellItemStack, List<ICell> cellFluidStack, boolean captureGraph) {
        resetPlan();
        CraftPlanTrace trace = captureGraph ? new CraftPlanTrace(output) : null;
        buildPatternCache(patterns);
        int requested = output.getAmount();
        try {
            resolveCraft(output, requested, cellItemStack, cellFluidStack, trace);
        } catch (ArithmeticException overflow) {
            resetPlan();
            canAdd = false;
            visualSteps.add(new AutoCraftVisualStep(output, 0, 0, requested, 0));
            if (trace != null) {
                trace = new CraftPlanTrace(output);
                trace.graph().setIncomplete(true);
            }
        }
        craftGraph = trace == null ? null : trace.graph();
    }

    public CraftGraph getCraftGraph() {
        return craftGraph;
    }

    private void resetPlan() {
        canAdd = true;
        autoCraftOutput = null;
        visualSteps.clear();
        patternStackList.clear();
        stacksForCraft.clear();
    }

    public boolean canAddToProcessor() {
        return canAdd;
    }

    public SameStack getOutput() {
        return output;
    }

    public CompoundTag writeToNBT(RegistryAccess access) {
        CompoundTag tag = new CompoundTag();
        CompoundTag outputTag = output.writeToNBT(access);
        tag.put("Output", outputTag);
        ListTag patternList = new ListTag();
        for (AutoCraftStack stack : patternStackList.values()) {
            patternList.add(stack.writeToNBT(access));
        }
        tag.put("PatternStacks", patternList);
        tag.putBoolean("CanAdd", canAdd);
        if (autoCraftOutput != null) {
            tag.put("AutoCraftOutput", autoCraftOutput.writeToNBT(access));
        }
        ListTag craftList = new ListTag();
        for (Map.Entry<SameStack, Integer> entry : stacksForCraft.entrySet()) {
            CompoundTag element = new CompoundTag();

            element.put("Stack", entry.getKey().writeToNBT(access));
            element.putInt("Count", entry.getValue());

            craftList.add(element);
        }
        tag.put("StacksForCraft", craftList);
        return tag;
    }

    public List<AutoCraftVisualStep> getVisualSteps() {
        return visualSteps;
    }

    public AutoCraftOutput getAutoCraftOutput() {
        return autoCraftOutput;
    }

    public List<AutoCraftStack> getPatternStackList() {
        return new ArrayList<>(patternStackList.values());
    }

    private record RecipePath(PatternStack pattern, RecipePath parent) {
        boolean contains(PatternStack candidate) {
            for (RecipePath branch = this; branch != null; branch = branch.parent()) {
                if (branch.pattern().equals(candidate)) {
                    return true;
                }
            }
            return false;
        }
    }

    private record Demand(Object resource, int multiplier, RecipePath path, CraftNode owner) {}

    private void resolveCraft(SameStack target, int countMultiplier, List<ICell> cellItemStacks, List<ICell> cellFluidStacks, CraftPlanTrace trace) {
        Tuple<PatternStack, SameStack> pattern = findPatternFor(target);
        if (pattern == null || countMultiplier <= 0) {
            canAdd = false;
            visualSteps.add(new AutoCraftVisualStep(target, 0, 0, Math.max(0, countMultiplier), 0));
            return;
        }

        countMultiplier = Math.ceilDiv(countMultiplier, pattern.getB().getAmount());
        autoCraftOutput = new AutoCraftOutput(pattern, countMultiplier);
        int produced = autoCraftOutput.getAll();
        visualSteps.add(new AutoCraftVisualStep(target, 0, produced, produced, 0));
        CraftNode rootNode = trace == null ? null : trace.root();
        if (trace != null) {
            trace.recipe(rootNode, pattern.getA(), pattern.getB(), produced);
        }
        addByproducts(pattern, countMultiplier, trace, rootNode);
        Map<String, List<StorageStack>> itemStock = copyAvailable(cellItemStacks);
        Map<String, List<StorageStack>> fluidStock = copyAvailable(cellFluidStacks);
        Deque<Demand> pending = new ArrayDeque<>();
        RecipePath root = new RecipePath(pattern.getA(), null);
        for (SameStack input : pattern.getA().inputs()) {
            if (!input.isEmpty()) {
                pending.push(new Demand(input.isItem() ? input.getStack() : input.getFluidStack(), countMultiplier, root, rootNode));
            }
        }

        while (!pending.isEmpty()) {
            Demand demand = pending.pop();
            SameStack ingredient = getSameStack(demand.resource());
            int required = Math.multiplyExact(ingredient.getAmount(), demand.multiplier());
            boolean item = ingredient.isItem();
            Map<String, List<StorageStack>> stock = item ? itemStock : fluidStock;
            DataComponentMap components = item ? ingredient.getTag() : ingredient.getFluidStack().getComponents();
            int allocated = allocate(stock.get(ingredient.getKey()), components, required);
            if (allocated == required) {
                if (trace != null) {
                    trace.ingredient(demand.owner(), ingredient, CraftNodeType.RESOURCE, required, allocated);
                }
                visualSteps.add(new AutoCraftVisualStep(demand.resource(), allocated, 0, required, 0));
                continue;
            }

            Tuple<PatternStack, SameStack> match = findPatternFor(ingredient);
            if (match == null || demand.path().contains(match.getA())) {
                canAdd = false;
                if (trace != null) {
                    CraftNodeType type = match == null ? CraftNodeType.MISSING : CraftNodeType.CYCLE;
                    trace.ingredient(demand.owner(), ingredient, type, required, allocated);
                }
                visualSteps.add(new AutoCraftVisualStep(demand.resource(), allocated, 0, required, 0));
                continue;
            }

            int missing = required - allocated;
            int crafts = Math.ceilDiv(missing, match.getB().getAmount());
            var key = Pair.of(match.getA(), match.getB());
            AutoCraftStack existing = patternStackList.get(key);
            if (existing == null) {
                patternStackList.put(key, new AutoCraftStack(match, crafts));
            } else {
                existing.addAmountAll(crafts);
            }

            visualSteps.add(new AutoCraftVisualStep(demand.resource(), allocated, missing, required, 0));
            CraftNode node = null;
            if (trace != null) {
                node = trace.ingredient(demand.owner(), ingredient, CraftNodeType.CRAFTABLE, required, allocated);
                trace.recipe(node, match.getA(), match.getB(), Math.multiplyExact(crafts, match.getB().getAmount()));
            }
            addByproducts(match, crafts, trace, node);

            RecipePath path = new RecipePath(match.getA(), demand.path());
            for (SameStack input : match.getA().inputs()) {
                if (input.isItem()) {
                    pending.push(new Demand(input.getStack(), crafts, path, node));
                }
                if (input.isFluid()) {
                    pending.push(new Demand(input.getFluidStack(), crafts, path, node));
                }
            }
        }
        AutoCraftVisualStep step = visualSteps.remove(0);
        visualSteps = mergeDuplicateSteps(visualSteps);
        for (AutoCraftVisualStep autoCraftVisualStep : visualSteps) {
            if (autoCraftVisualStep.have() != 0)
                stacksForCraft.put(getSameStack(autoCraftVisualStep.stack()), Math.min(autoCraftVisualStep.have(), autoCraftVisualStep.need()));
        }
        visualSteps.add(0, step);
    }

    private void addByproducts(Tuple<PatternStack, SameStack> match, int crafts, CraftPlanTrace trace, CraftNode node) {
        for (SameStack byproduct : match.getA().output()) {
            if (!byproduct.equals(match.getB())) {
                int produced = Math.multiplyExact(crafts, byproduct.getAmount());
                visualSteps.add(new AutoCraftVisualStep(byproduct, 0, 0, 0, produced));
                if (trace != null) {
                    trace.byproduct(node, byproduct, produced);
                }
            }
        }
    }

    public Map<SameStack, Integer> getStacksForCraft() {
        return stacksForCraft;
    }

    private SameStack getSameStack(Object stack) {
        if (stack instanceof SameStack sameStack)
            return sameStack;
        if (stack instanceof ItemStack sameStack)
            return new SameStack(sameStack);
        else
            return new SameStack((FluidStack) stack);
    }

    private List<AutoCraftVisualStep> mergeDuplicateSteps(List<AutoCraftVisualStep> steps) {
        Map<Object, AutoCraftVisualStep> merged = new HashMap<>();

        for (AutoCraftVisualStep step : steps) {
            Object key = step.stack();
            if (key instanceof ItemStack)
                key = new SameStack((ItemStack) key);
            if (key instanceof FluidStack)
                key = new SameStack((FluidStack) key);
            merged.merge(key, step, (a, b) -> {
                long toCreate = (long) a.create() + b.create() - a.willBeCreate() - b.willBeCreate();
                return new AutoCraftVisualStep(
                        a.stack(),
                        Math.addExact(a.have(), b.have()),
                        Math.toIntExact(Math.max(0L, toCreate)),
                        Math.addExact(a.need(), b.need()),
                        Math.toIntExact(Math.max(0L, -toCreate))
                );
            });
        }

        return new ArrayList<>(merged.values());
    }

    private static int allocate(List<StorageStack> entries, DataComponentMap components, int required) {
        if (entries == null) {
            return 0;
        }
        int remaining = required;
        Iterator<StorageStack> it = entries.iterator();
        while (remaining > 0 && it.hasNext()) {
            StorageStack entry = it.next();
            if (ModUtils.compareNbt(entry.getTag(), components, true)) {
                int take = Math.min(remaining, entry.getCount());
                entry.removeCount(take);
                remaining -= take;
                if (entry.getCount() == 0) {
                    it.remove();
                }
            }
        }
        return required - remaining;
    }

    private static Map<String, List<StorageStack>> copyAvailable(List<ICell> cells) {
        Map<String, List<StorageStack>> available = new HashMap<>();
        for (ICell cell : cells) {
            Map<Integer, Integer> reservations = cell.getStacksForCraft();
            cell.getStorageStack().forEach((id, stacks) -> {
                List<StorageStack> entries = available.computeIfAbsent(id, key -> new ArrayList<>());
                for (StorageStack source : stacks) {
                    int reserved = Math.max(0, reservations.getOrDefault(source.getSlot(), 0));
                    if (source.getCount() > reserved) {
                        StorageStack copy = source.copy();
                        copy.removeCount(reserved);
                        entries.add(copy);
                    }
                }
            });
        }
        return available;
    }

    private Tuple<PatternStack, SameStack> findPatternFor(SameStack stack) {
        if (stack.isItem()) {
            List<PatternStack> list = patternCacheItem.get(BuiltInRegistries.ITEM.getKey(stack.getStack().getItem()));
            if (list == null) return null;
            for (PatternStack ps : list) {
                for (SameStack sameStack : ps.output())
                    if (sameStack.isItem())
                        if (sameStack.getStack().is(stack.getStack().getItem()) && ModUtils.compareNbt(sameStack.getStack().getComponents(), stack.getStack().getComponents(), true)) {
                            return new Tuple<>(ps, sameStack);
                        }
            }
        }
        if (stack.isFluid()) {
            List<PatternStack> list = patternCacheFluid.get(BuiltInRegistries.FLUID.getKey(stack.getFluidStack().getFluid()));
            if (list == null) return null;
            for (PatternStack ps : list) {
                for (SameStack sameStack : ps.output())
                    if (sameStack.isFluid())
                        if (sameStack.isCorrect(stack.getFluidStack())) {
                            return new Tuple<>(ps, sameStack);
                        }
            }
        }
        return null;
    }
}
