package com.denfop.api.storage.autocrafting;

import com.denfop.api.storage.StorageStack;
import com.denfop.api.storage.StorageNetwork;
import com.denfop.api.storage.autocrafting.graph.*;
import com.denfop.api.storage.cell.ICell;
import com.denfop.utils.ModUtils;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.*;

public class AutoCraftSystemVisual {
    private final SameStack output;
    private final Map<ResourceLocation, List<PatternStack>> patternCacheItem = new HashMap<>();
    private final Map<ResourceLocation, List<PatternStack>> patternCacheFluid = new HashMap<>();
    Map<Pair<PatternStack, SameStack>, AutoCraftStack> patternStackList = new HashMap<>();
    boolean canAdd = true;
    AutoCraftOutput autoCraftOutput;
    List<AutoCraftVisualStep> visualSteps = new LinkedList<>();
    Map<SameStack, Integer> stacksForCraft = new HashMap<>();
    Map<String, List<StorageStack>> storage;

    private CraftPlanTrace graphTrace;
    private CraftGraph craftGraph;
    private CraftNode graphCurrent;

    private record RecipePath(PatternStack pattern, RecipePath previous) {
        boolean contains(PatternStack candidate) {
            for (RecipePath p = this; p != null; p = p.previous)
                if (p.pattern.equals(candidate))
                    return true;
            return false;
        }
    }

    private record GraphDemand(Object resource, int multiplier, CraftNode owner, RecipePath path) {}

    public CraftGraph getCraftGraph() {
        return craftGraph;
    }

    public static AutoCraftSystemVisual createGraphPreview(StorageNetwork network, SameStack stack) {
        AutoCraftSystemVisual plan = new AutoCraftSystemVisual(stack);
        plan.create(network.getAllPatterns(), network.getAllItemCells(), network.getAllFluidCells(), true);
        return plan;
    }

    private void recordVisualStep(AutoCraftVisualStep step) {
        visualSteps.add(step);
        if (graphTrace != null)
            graphTrace.step(graphCurrent, getSameStack(step.stack()), step);
    }

    public AutoCraftSystemVisual(SameStack stack) {
        this.output = stack;
    }

    public static AutoCraftSystemVisual readFromNBT(CompoundTag tag, RegistryAccess access) {
        SameStack output = SameStack.readFromNBT(tag.getCompound("Output"), access);
        AutoCraftSystemVisual system = new AutoCraftSystemVisual(output);
        ListTag list = tag.getList("PatternStacks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag stackTag = list.getCompound(i);
            AutoCraftStack stack = AutoCraftStack.readFromNBT(stackTag, access);
            system.patternStackList.put(Pair.of(stack.getPatternStack(), stack.getSameStack()), stack);
        }

        if (tag.contains("CanAdd")) {
            system.canAdd = tag.getBoolean("CanAdd");
        }
        if (tag.contains("AutoCraftOutput")) {
            system.autoCraftOutput = AutoCraftOutput.readFromNBT(tag.getCompound("AutoCraftOutput"), access);
        }
        if (tag.contains("StacksForCraft", Tag.TAG_LIST)) {
            ListTag craftList = tag.getList("StacksForCraft", Tag.TAG_COMPOUND);

            for (int i = 0; i < craftList.size(); i++) {
                CompoundTag element = craftList.getCompound(i);

                SameStack stack =
                        SameStack.readFromNBT(element.getCompound("Stack"), access);
                int count = element.getInt("Count");
                system.stacksForCraft.merge(stack, count, Integer::sum);
            }
        }
        return system;
    }

    private void buildPatternCache(List<PatternStack> patterns) {
        patternCacheItem.clear();
        patternCacheFluid.clear();

        for (PatternStack ps : patterns) {
            if (ps == null || ps.output() == null)
                continue;
            for (SameStack s : ps.output()) {
                if (s == null || s.isEmpty() || s.getAmount() <= 0)
                    continue;
                if (s.isItem()) {
                    ResourceLocation rl = BuiltInRegistries.ITEM.getKey(s.getStack().getItem());
                    patternCacheItem.computeIfAbsent(rl, k -> new ArrayList<>()).add(ps);
                } else if (s.isFluid()) {
                    ResourceLocation rl = BuiltInRegistries.FLUID.getKey(s.getFluidStack().getFluid());
                    patternCacheFluid.computeIfAbsent(rl, k -> new ArrayList<>()).add(ps);
                }
            }
        }
    }

    public void create(List<PatternStack> patterns, List<ICell> itemCells, List<ICell> fluidCells) {
        create(patterns, itemCells, fluidCells, false);
    }

    private void create(List<PatternStack> patterns, List<ICell> itemCells, List<ICell> fluidCells, boolean capture) {
        canAdd = true;
        autoCraftOutput = null;
        visualSteps.clear();
        patternStackList.clear();
        stacksForCraft.clear();
        buildPatternCache(patterns);
        graphTrace = capture ? new CraftPlanTrace(output, itemCells, fluidCells) : null;
        craftGraph = graphTrace == null ? null : graphTrace.graph();
        graphCurrent = graphTrace == null ? null : graphTrace.root();
        try {
            resolveCraft(output, output.getAmount(), itemCells, fluidCells);
        }
        catch (ArithmeticException overflow) {
            canAdd = false;
            if (craftGraph != null)
                craftGraph.setIncomplete(true);
        }
        finally {
            if (craftGraph != null)
                craftGraph.setBlocked(!canAdd);
            graphCurrent = null;
            graphTrace = null;
        }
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

    private void resolveCraft(SameStack target, int countMultiplier, List<ICell> cellItemStacks, List<ICell> cellFluidStacks) {
        Tuple<PatternStack, SameStack> pattern = findPatternFor(target);
        if (pattern == null) {
            canAdd = false;
            recordVisualStep(new AutoCraftVisualStep(target, 0, 0, countMultiplier, 0));
            return;
        }

        if (pattern.getB().getAmount() <= 0 || countMultiplier <= 0)
            throw new ArithmeticException("Invalid craft amount");
        countMultiplier = (int) Math.ceil(countMultiplier / (1D * pattern.getB().getAmount()));
        if (pattern.getB().getAmount() <= 0)
            throw new ArithmeticException("Invalid recipe output");
        Math.multiplyExact(countMultiplier, pattern.getB().getAmount());
        autoCraftOutput = new AutoCraftOutput(pattern, countMultiplier);
        if (graphTrace != null)
            graphTrace.recipe(graphCurrent, pattern.getA(), pattern.getB(), countMultiplier);
        RecipePath rootPath = new RecipePath(pattern.getA(), null);
        recordVisualStep(new AutoCraftVisualStep(target, 0, Math.multiplyExact(countMultiplier, pattern.getB().getAmount()),
                Math.multiplyExact(countMultiplier, pattern.getB().getAmount()), 0));
        for (SameStack sameStack : pattern.getA().output()) {
            if (!sameStack.equals(pattern.getB())) {
                recordVisualStep(new AutoCraftVisualStep(sameStack, 0, 0, 0, Math.multiplyExact(countMultiplier,
                        sameStack.getAmount())));
            }
        }
        storage = new HashMap<>();
        findAllStacks(cellItemStacks, cellFluidStacks);
        Deque<GraphDemand> stack = new ArrayDeque<>();
        for (SameStack sameStack : pattern.getA().inputs()) {
            if (sameStack == null || sameStack.isEmpty())
                continue;
            if (sameStack.isItem())
                stack.push(new GraphDemand(sameStack.getStack(), countMultiplier, graphCurrent, rootPath));
            else
                stack.push(new GraphDemand(sameStack.getFluidStack(), countMultiplier, graphCurrent, rootPath));
        }
        cycle_main:
                while (!stack.isEmpty()) {
            GraphDemand pair = stack.pop();
            Object current = pair.resource();
            int multiplier = pair.multiplier();
            if (graphTrace != null) {
                SameStack traceResource = getSameStack(current);
                graphCurrent = graphTrace.demand(pair.owner(), traceResource,(long) traceResource.getAmount() * multiplier);
            }

            if (current instanceof ItemStack currentItem) {
                Tuple<PatternStack, SameStack> ps = findPatternFor(currentItem);
                int craftsNeeded;
                if (ps == null) {
                    int availableCount = 0;

                    int required = Math.multiplyExact(currentItem.getCount(), multiplier);

                    Tuple<Integer, Integer> tuple = getAvailableStacks(currentItem);
                    if (tuple != null) {
                        availableCount = tuple.getA();
                    }
                    if (availableCount > 0) {
                        if (availableCount < required) {
                            canAdd = false;
                        }
                        removeAvailableStacks(currentItem, new Tuple<>(Math.min(availableCount, required),
                                tuple.getB()));
                        recordVisualStep(new AutoCraftVisualStep(currentItem, Math.min(availableCount, required),
                                0, required, 0));
                    } else {
                        canAdd = false;
                        recordVisualStep(new AutoCraftVisualStep(currentItem, 0, 0, required, 0));
                    }
                    continue;
                } else {
                    int availableCount = 0;
                    int required = Math.multiplyExact(currentItem.getCount(), multiplier);
                    Tuple<Integer, Integer> tuple = getAvailableStacks(currentItem);

                    if (tuple != null) {
                        availableCount = tuple.getA();
                    }

                    if (required > availableCount) {
                        if (pair.path().contains(ps.getA())) {
                            canAdd = false;
                            if (graphTrace != null)
                                graphTrace.cycle(graphCurrent);
                            int taken = Math.min(required, Math.max(0, availableCount));
                            if (tuple != null && taken > 0)
                                removeAvailableStacks(currentItem, new Tuple<>(taken, tuple.getB()));
                            recordVisualStep(new AutoCraftVisualStep(currentItem, taken, 0, required, 0));
                            continue cycle_main;
                        }
                        if (ps.getB().getAmount() <= 0)
                            throw new ArithmeticException("Invalid recipe output");
                        craftsNeeded = (int) Math.ceil((required - availableCount) / (double) ps.getB().getAmount());
                        int graphProduced = Math.multiplyExact(craftsNeeded, ps.getB().getAmount());
                        if (graphTrace != null)
                            graphTrace.recipe(graphCurrent, ps.getA(), ps.getB(), craftsNeeded);
                        AutoCraftStack autoCraftStack = patternStackList.get(Pair.of(ps.getA(), ps.getB()));
                        if (autoCraftStack == null) {
                            autoCraftStack = new AutoCraftStack(ps, craftsNeeded);
                            patternStackList.put(Pair.of(ps.getA(), ps.getB()), autoCraftStack);
                        } else {
                            Math.addExact(autoCraftStack.getAll(), graphProduced);
                            autoCraftStack.addAmountAll(craftsNeeded);
                        }

                        recordVisualStep(new AutoCraftVisualStep(currentItem, availableCount,(required - availableCount),
                                required, 0));
                        for (SameStack sameStack : ps.getA().output()) {
                            if (!sameStack.equals(ps.getB())) {
                                recordVisualStep(new AutoCraftVisualStep(sameStack, 0, 0, 0, Math.multiplyExact(craftsNeeded,
                                        sameStack.getAmount())));
                            }
                        }
                        if (tuple != null)
                            removeAvailableStacks(currentItem, new Tuple<>(availableCount, tuple.getB()));
                    } else {
                        if (tuple != null) {
                            removeAvailableStacks(currentItem, new Tuple<>(required, tuple.getB()));
                            recordVisualStep(new AutoCraftVisualStep(currentItem, required, 0, required, 0));
                        }
                        continue;
                    }
                }

                for (SameStack input : ps.getA().inputs()) {
                    if (input == null || input.isEmpty())
                        continue;
                    if (!input.getStack().isEmpty()) {
                        stack.push(new GraphDemand(input.getStack(), craftsNeeded, graphCurrent, new RecipePath(ps.getA(),
                                pair.path())));
                    }
                    if (!input.getFluidStack().isEmpty()) {
                        stack.push(new GraphDemand(input.getFluidStack(), craftsNeeded, graphCurrent, new RecipePath(ps
                                .getA(), pair.path())));
                    }
                }
            } else if (current instanceof FluidStack currentFluid) {
                Tuple<PatternStack, SameStack> ps = findPatternFor(currentFluid);
                int craftsNeeded;
                if (ps == null) {
                    int availableAmount = 0;
                    Tuple<Integer, Integer> tuple = getAvailableStacks(currentFluid.copy());
                    if (tuple != null) {
                        availableAmount = tuple.getA();
                    }

                    int required = Math.multiplyExact(currentFluid.getAmount(), multiplier);
                    if (availableAmount > 0) {
                        if (availableAmount < required) {
                            canAdd = false;
                        }
                        removeAvailableStacks(currentFluid, new Tuple<>(Math.min(availableAmount, required),
                                tuple.getB()));
                        recordVisualStep(new AutoCraftVisualStep(currentFluid, Math.min(availableAmount, required),
                                0, required, 0));
                    } else {
                        canAdd = false;
                        recordVisualStep(new AutoCraftVisualStep(currentFluid, 0, 0, required - availableAmount,
                                0));
                    }
                    continue;
                } else {
                    int availableCount = 0;
                    Tuple<Integer, Integer> tuple = getAvailableStacks(currentFluid.copy());

                    if (tuple != null) {
                        availableCount = tuple.getA();
                    }
                    int required = Math.multiplyExact(currentFluid.getAmount(), multiplier);
                    if (required > availableCount) {
                        if (pair.path().contains(ps.getA())) {
                            canAdd = false;
                            if (graphTrace != null)
                                graphTrace.cycle(graphCurrent);
                            int taken = Math.min(required, Math.max(0, availableCount));
                            if (tuple != null && taken > 0)
                                removeAvailableStacks(currentFluid, new Tuple<>(taken, tuple.getB()));
                            recordVisualStep(new AutoCraftVisualStep(currentFluid, taken, 0, required, 0));
                            continue cycle_main;
                        }
                        if (ps.getB().getAmount() <= 0)
                            throw new ArithmeticException("Invalid recipe output");
                        craftsNeeded = (int) Math.ceil((required - availableCount) / (double) ps.getB().getAmount());
                        int graphProduced = Math.multiplyExact(craftsNeeded, ps.getB().getAmount());
                        if (graphTrace != null)
                            graphTrace.recipe(graphCurrent, ps.getA(), ps.getB(), craftsNeeded);
                        AutoCraftStack autoCraftStack = patternStackList.get(Pair.of(ps.getA(), ps.getB()));
                        if (autoCraftStack == null) {
                            autoCraftStack = new AutoCraftStack(ps, craftsNeeded);
                            patternStackList.put(Pair.of(ps.getA(), ps.getB()), autoCraftStack);
                        } else {
                            Math.addExact(autoCraftStack.getAll(), graphProduced);
                            autoCraftStack.addAmountAll(craftsNeeded);
                        }
                        recordVisualStep(new AutoCraftVisualStep(currentFluid, availableCount, required - availableCount,
                                required, 0));
                        for (SameStack sameStack : ps.getA().output()) {
                            if (!sameStack.equals(ps.getB())) {
                                recordVisualStep(new AutoCraftVisualStep(sameStack, 0, 0, 0, Math.multiplyExact(craftsNeeded,
                                        sameStack.getAmount())));
                            }
                        }
                        if (tuple != null)
                            removeAvailableStacks(currentFluid, new Tuple<>(availableCount, tuple.getB()));
                    } else {
                        if (tuple != null) {
                            removeAvailableStacks(currentFluid, new Tuple<>(required, tuple.getB()));
                            recordVisualStep(new AutoCraftVisualStep(currentFluid, required, 0, required, 0));
                        }
                        continue;
                    }
                }

                for (SameStack input : ps.getA().inputs()) {
                    if (input == null || input.isEmpty())
                        continue;
                    if (!input.getStack().isEmpty()) {
                        stack.push(new GraphDemand(input.getStack(), craftsNeeded, graphCurrent, new RecipePath(ps.getA(),
                                pair.path())));
                    }
                    if (!input.getFluidStack().isEmpty()) {
                        stack.push(new GraphDemand(input.getFluidStack(), craftsNeeded, graphCurrent, new RecipePath(ps
                                .getA(), pair.path())));
                    }
                }
            }
        }
        AutoCraftVisualStep step = visualSteps.remove(0);
        visualSteps = mergeDuplicateSteps(visualSteps);
        for (AutoCraftVisualStep autoCraftVisualStep : visualSteps) {
            if (autoCraftVisualStep.have() != 0)
                stacksForCraft.put(getSameStack(autoCraftVisualStep.stack()), Math.min(autoCraftVisualStep.have(),
                        autoCraftVisualStep.need()));
        }
        visualSteps.add(0, step);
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
            merged.merge(key, step,(a, b) -> new AutoCraftVisualStep(
                    a.stack(),
                    Math.addExact(a.have(), b.have()),
                    Math.toIntExact(Math.max(0L,(long) a.create() + b.create() - a.willBeCreate() - b.willBeCreate())),
                    Math.addExact(a.need(), b.need()), Math.toIntExact(Math.max(0L,(long) a.willBeCreate()
                    - a.create() + b.willBeCreate() - b.create()))
            ));
        }

        return new ArrayList<>(merged.values());
    }

    private Tuple<Integer, Integer> getAvailableStacks(ItemStack stack) {
        return available("item:" + BuiltInRegistries.ITEM.getKey(stack.getItem()), entry -> ModUtils.compareNbt(entry.getTag(),
                stack.getComponents(), true));
    }

    private Tuple<Integer, Integer> getAvailableStacks(FluidStack stack) {
        return available("fluid:" + BuiltInRegistries.FLUID.getKey(stack.getFluid()), entry -> ModUtils.compareNbt(entry
                .getTag(), stack.getComponents(), true));
    }

    private Tuple<Integer, Integer> available(String key, java.util.function.Predicate<StorageStack> match) {
        List<StorageStack> entries = storage.get(key);
        if (entries == null)
            return null;
        long count = 0;
        int first = -1;
        for (int i = 0; i < entries.size(); i++) {
            StorageStack entry = entries.get(i);
            if (entry.getCount() > 0 && match.test(entry)) {
                count += entry.getCount();
                if (first < 0)
                    first = i;
            }
        }
        return first < 0 ? null : new Tuple<>((int) Math.min(Integer.MAX_VALUE, count), first);
    }

    private void removeAvailableStacks(ItemStack stack, Tuple<Integer, Integer> amount) {
        consume("item:" + BuiltInRegistries.ITEM.getKey(stack.getItem()), amount.getA(), entry -> ModUtils.compareNbt(entry
                .getTag(), stack.getComponents(), true));
    }

    private void removeAvailableStacks(FluidStack stack, Tuple<Integer, Integer> amount) {
        consume("fluid:" + BuiltInRegistries.FLUID.getKey(stack.getFluid()), amount.getA(), entry -> ModUtils.compareNbt(entry
                .getTag(), stack.getComponents(), true));
    }

    private void consume(String key, int left, java.util.function.Predicate<StorageStack> match) {
        List<StorageStack> entries = storage.get(key);
        if (entries == null)
            return;
        Iterator<StorageStack> it = entries.iterator();
        while (left > 0 && it.hasNext()) {
            StorageStack entry = it.next();
            if (!match.test(entry))
                continue;
            int take = Math.min(left, Math.max(0, entry.getCount()));
            entry.removeCount(take);
            left -= take;
            if (entry.getCount() <= 0)
                it.remove();
        }
    }

    private void findAllStacks(List<ICell> itemCells, List<ICell> fluidCells) {
        copyAvailable(itemCells, "item:");
        copyAvailable(fluidCells, "fluid:");
    }

    private void copyAvailable(List<ICell> cells, String prefix) {
        for (ICell cell : cells)
            for (Map.Entry<String, List<StorageStack>> entry : cell.getStorageStack().entrySet()) {
                List<StorageStack> target = storage.computeIfAbsent(prefix + entry.getKey(), k -> new ArrayList<>());
                for (StorageStack source : entry.getValue()) {
                    int reserved = Math.max(0, cell.getStacksForCraft().getOrDefault(source.getSlot(), 0));
                    int free = Math.max(0, source.getCount() - Math.min(Math.max(0, source.getCount()), reserved));
                    if (free == 0)
                        continue;
                    StorageStack copy = source.copy();
                    copy.removeCount(source.getCount() - free);
                    target.add(copy);
                }
            }
    }

    private Tuple<PatternStack, SameStack> findPatternFor(ItemStack stack) {
        List<PatternStack> list = patternCacheItem.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (list == null)
            return null;
        for (PatternStack ps : list) {
            for (SameStack sameStack : ps.output())
                if (sameStack.isItem())
                    if (sameStack.getStack().is(stack.getItem()) && ModUtils.compareNbt(sameStack.getStack().getComponents(),
                            stack.getComponents(), true))
                        return new Tuple<>(ps, sameStack);
        }
        return null;
    }

    private Tuple<PatternStack, SameStack> findPatternFor(SameStack stack) {
        if (stack.isItem()) {
            List<PatternStack> list = patternCacheItem.get(BuiltInRegistries.ITEM.getKey(stack.getStack().getItem()));
            if (list == null)
                return null;
            for (PatternStack ps : list) {
                for (SameStack sameStack : ps.output())
                    if (sameStack.isItem())
                        if (sameStack.getStack().is(stack.getStack().getItem()) && ModUtils.compareNbt(sameStack.getStack()
                                .getComponents(), stack.getStack().getComponents(), true)) {
                            return new Tuple<>(ps, sameStack);
                        }
            }
        }
        if (stack.isFluid()) {
            List<PatternStack> list = patternCacheFluid.get(BuiltInRegistries.FLUID.getKey(stack.getFluidStack().getFluid()));
            if (list == null)
                return null;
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

    private Tuple<PatternStack, SameStack> findPatternFor(FluidStack stack) {
        List<PatternStack> list = patternCacheFluid.get(BuiltInRegistries.FLUID.getKey(stack.getFluid()));
        if (list == null)
            return null;
        for (PatternStack ps : list) {
            for (SameStack sameStack : ps.output())
                if (sameStack.isFluid())
                    if (sameStack.isCorrect(stack))
                        return new Tuple<>(ps, sameStack);
        }
        return null;
    }
}
