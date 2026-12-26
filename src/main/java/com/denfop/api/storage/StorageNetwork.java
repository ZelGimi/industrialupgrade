package com.denfop.api.storage;

import com.denfop.api.transfer.FluidContainerAccess;
import com.denfop.IUCore;
import com.denfop.api.otherenergies.common.ISink;
import com.denfop.api.otherenergies.common.Path;
import com.denfop.api.storage.autocrafting.*;
import com.denfop.api.storage.cell.ICell;
import com.denfop.api.storage.cell.ItemStackCell;
import com.denfop.api.storage.statistics.StorageMonitorStatistics;
import com.denfop.blockentity.storage.BlockEntityDisplayMonitor;
import com.denfop.componets.Energy;
import com.denfop.componets.Fluids;
import com.denfop.network.WorldData;
import com.denfop.network.packet.PacketUpdateNetworkSystem;
import com.denfop.network.packet.PacketUpdateStorageCell;
import com.denfop.network.packet.PacketUpdateStorageForCraft;
import com.denfop.utils.ModUtils;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.SetMultimap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;
import java.util.concurrent.ConcurrentHashMap;

public class StorageNetwork {
    private static final int STORAGE_LIMIT = 2000000000;
    private final Controller controller;
    public List<StorageDeviceCell> storageDeviceCells = new LinkedList<>();
    public List<ICell> storageDeviceItemsCells = new LinkedList<>();
    public List<ICell> storageDeviceFluidCells = new LinkedList<>();
    public boolean reworkCell = false;
    public boolean reBuildPreCraft = false;
    public Map<PatternStack, Interface> patternStackInterfaceMap = new HashMap<>();
    public Map<String, Map<SameStack, Integer>> stacksMapCount = new HashMap<>();
    public boolean canUpdate = false;
    public boolean reBuildPatterns = false;
    List<Processor> processors = new ArrayList<>();
    Map<Integer, Processor> processorsIds = new HashMap<>();
    List<Export> exports = new ArrayList<>();
    List<IMonitor> monitors = new ArrayList<>();
    private final List<BlockEntityDisplayMonitor> displayMonitors = new ArrayList<>();
    private final StorageMonitorStatistics displayStatistics = new StorageMonitorStatistics();
    List<Import> imports = new ArrayList<>();
    List<PreCraft> preCrafts = new ArrayList<>();
    List<Interface> interfaces = new ArrayList<>();
    double consumeEnergy = 0;
    int indexProcessor = 0;
    List<PatternStack> patternStacks = new LinkedList<>();
    List<SameStack> preCraftStacks = new LinkedList<>();
    private List<SameStack> stacks;
    private List<SameStack> fluids;
    private List<SameStack> stacksCanCreate;
    private List<SameStack> fluidsCanCreate;

    public StorageNetwork(Controller controller) {
        this.controller = controller;
    }

    public void addElement(ElectricStorage electricStorage) {
        if (electricStorage instanceof Export export) addExport(export);
        if (electricStorage instanceof Import imp) addImport(imp);
        if (electricStorage instanceof Interface intf) addInterface(intf);
        if (electricStorage instanceof PreCraft intf) addPreCraft(intf);
        if (electricStorage instanceof Processor processor) addProcessor(processor);
        if (electricStorage instanceof StorageDeviceCell storageDeviceCell)
            addStorageDevice(storageDeviceCell);
        if (electricStorage instanceof IMonitor monitor) {
            monitor.setStorageNetwork(this);
            monitors.add(monitor);
            if (monitor instanceof BlockEntityDisplayMonitor display) displayMonitors.add(display);
        }
        this.consumeEnergy += electricStorage.getRequiredPower();
    }

    public Controller getController() {
        return controller;
    }

    public Tuple<List<SameStack>, List<SameStack>> getAllStoredItemStacks() {
        Map<String, Map<StorageStack, SameStack>> combined = new HashMap<>();
        SetMultimap<String, SameStack> multimap = HashMultimap.create();

        for (ICell cell : getAllItemCells()) {
            Map<String, List<StorageStack>> entries = cell.getStorageStack();
            ItemStack[] stacks = cell.getStacks();
            for (Map.Entry<String, List<StorageStack>> entry : entries.entrySet()) {
                Map<StorageStack, SameStack> map =
                        combined.computeIfAbsent(entry.getKey(), k -> new HashMap<>());

                for (StorageStack storageStack : entry.getValue()) {
                    SameStack sameStack = map.get(storageStack);
                    if (sameStack == null) {
                        sameStack = new SameStack();
                        sameStack.setStack(stacks[storageStack.getSlot()].copy());
                        map.put(storageStack, sameStack);
                        multimap.put(entry.getKey(), sameStack);
                    } else {
                        sameStack.addCount(storageStack.getCount());
                    }
                }
            }
        }

        List<SameStack> result = new ArrayList<>(combined.size() * 2);
        for (Map<StorageStack, SameStack> map : combined.values()) {
            result.addAll(map.values());
        }
        result.sort((a, b) -> Integer.compare(b.getStack().getCount(), a.getStack().getCount()));
        List<SameStack> canCreate = new LinkedList<>();
        cycle:
        for (PatternStack patternStack : getAllPatterns()) {
            for (SameStack sameStack : patternStack.output())
                if (sameStack.isItem()) {
                    Collection<SameStack> collection = multimap.get(sameStack.getKey());
                    for (SameStack stack : collection) {
                        if (stack.isCorrect(sameStack.getStack())) continue cycle;
                    }
                    canCreate.add(sameStack);
                }
        }
        return new Tuple<>(result, canCreate);
    }

    public Tuple<List<SameStack>, List<SameStack>> getAllStoredFluidStacks() {
        Map<String, Map<StorageStack, SameStack>> combined = new HashMap<>();

        for (ICell cell : getAllFluidCells()) {
            Map<String, List<StorageStack>> entries = cell.getStorageStack();
            FluidStack[] stacks = cell.getFluids();
            for (Map.Entry<String, List<StorageStack>> entry : entries.entrySet()) {
                Map<StorageStack, SameStack> map =
                        combined.computeIfAbsent(entry.getKey(), k -> new HashMap<>());

                for (StorageStack storageStack : entry.getValue()) {
                    SameStack sameStack = map.get(storageStack);
                    if (sameStack == null) {
                        sameStack = new SameStack();
                        sameStack.setFluidStack(stacks[storageStack.getSlot()].copy());
                        map.put(storageStack, sameStack);
                    } else {
                        sameStack.addCount(storageStack.getCount());
                    }
                }
            }
        }

        List<SameStack> result = new ArrayList<>(combined.size() * 2);
        for (Map<StorageStack, SameStack> map : combined.values()) {
            result.addAll(map.values());
        }
        result.sort(
                (a, b) ->
                        Integer.compare(
                                b.getFluidStack().getAmount(), a.getFluidStack().getAmount()));

        List<SameStack> canCreate = new ArrayList<>();
        cycle:
        for (PatternStack patternStack : getAllPatterns()) {
            for (SameStack sameStack : patternStack.output())
                if (sameStack.isFluid()) {
                    for (SameStack stack : result) {
                        if (stack.isCorrect(sameStack.getFluidStack())) continue cycle;
                    }
                    canCreate.add(sameStack);
                }
        }
        return new Tuple<>(result, canCreate);
    }

    private void addProcessor(Processor processor) {
        this.processors.add(processor);
        processor.setStorageNetwork(this);
        processor.setId(indexProcessor);
        this.processorsIds.put(indexProcessor, processor);
        indexProcessor++;
    }

    private void addStorageDevice(StorageDeviceCell processor) {
        this.storageDeviceCells.add(processor);
        processor.setStorageNetwork(this);
        reworkCell = true;
    }

    private void removeStorageDevice(StorageDeviceCell processor) {
        this.storageDeviceCells.remove(processor);

        processor.setStorageNetwork(null);
    }

    public void removeElement(ElectricStorage electricStorage) {
        if (electricStorage instanceof Export export) removeExport(export);
        if (electricStorage instanceof Import imp) removeImport(imp);
        if (electricStorage instanceof PreCraft imp) removePreCraft(imp);
        if (electricStorage instanceof Interface intf) removeInterface(intf);
        if (electricStorage instanceof Processor processor) removeProccessor(processor);
        if (electricStorage instanceof StorageDeviceCell storageDeviceCell)
            removeStorageDevice(storageDeviceCell);
        if (electricStorage instanceof IMonitor monitor && monitors.remove(monitor)) {
            if (monitor instanceof BlockEntityDisplayMonitor display)
                displayMonitors.remove(display);
            if (displayMonitors.isEmpty()) displayStatistics.clear();
            monitor.setStorageNetwork(null);
        }
        this.consumeEnergy -= electricStorage.getRequiredPower();
        if (this.consumeEnergy < 0) this.consumeEnergy = 0;
    }

    private void removeProccessor(Processor processor) {
        this.processors.remove(processor);
        processor.setStorageNetwork(null);
    }

    public void addExport(Export export) {
        exports.add(export);
    }

    public void addImport(Import imp) {
        imports.add(imp);
    }

    public void addPreCraft(PreCraft imp) {
        preCrafts.add(imp);
        imp.setStorageNetwork(this);
    }

    public void addInterface(Interface intf) {
        interfaces.add(intf);
        for (PatternStack patternStack : intf.getPatterns()) {
            patternStackInterfaceMap.put(patternStack, intf);
        }
        intf.setStorageNetwork(this);
    }

    public void removeExport(Export export) {
        exports.remove(export);
    }

    public void removeImport(Import imp) {
        imports.remove(imp);
    }

    public void removePreCraft(PreCraft imp) {
        preCrafts.remove(imp);
    }

    public void removeInterface(Interface intf) {
        interfaces.remove(intf);
        intf.setStorageNetwork(null);
        patternStackInterfaceMap.entrySet().removeIf(entry -> entry.getValue().equals(intf));
    }

    public boolean hasAvailableProcessors() {
        for (Processor processor : processors) if (processor.canAddAutoCraft()) return true;
        return false;
    }

    public void addAutoCraft(AutoCraftSystem system) {
        if (system == null) {
            return;
        }
        for (Processor processor : processors) {
            if (!processor.canAddAutoCraft()) {
                continue;
            }
            processor.addAutoCraft(system);
            if (system.getIndex() >= 0 && processor.getAutoCraft(system.getIndex()) == system) {
                markProcessorChanged(processor);
                return;
            }
        }
        removeAutoCraft(system);
    }

    public AutoCraftSystemVisual createAutoCraftVisual(SameStack stack) {
        AutoCraftSystemVisual autoCraftSystemVisual = new AutoCraftSystemVisual(stack);
        autoCraftSystemVisual.create(getAllPatterns(), getAllItemCells(), getAllFluidCells());
        return autoCraftSystemVisual;
    }

    public AutoCraftSystemVisual createAutoCraftPreview(SameStack stack) {
        AutoCraftSystemVisual preview = new AutoCraftSystemVisual(stack);
        preview.createPreview(getAllPatterns(), getAllItemCells(), getAllFluidCells());
        return preview;
    }

    public List<PatternStack> getAllPatterns() {
        if (reBuildPatterns) {
            patternStacks = new ArrayList<>();
            patternStackInterfaceMap.clear();
            for (Interface intf : interfaces) {
                intf.reload();
                patternStacks.addAll(intf.getPatterns());
                for (PatternStack patternStack : new ArrayList<>(intf.getPatterns())) {
                    patternStackInterfaceMap.put(patternStack, intf);
                }
            }
            reBuildPatterns = false;
            return patternStacks;
        } else {
            return patternStacks;
        }
    }

    public List<Processor> getProcessors() {
        return processors;
    }

    public List<SameStack> getPreCraftStacks() {
        if (reBuildPreCraft) {
            preCraftStacks = new ArrayList<>();
            for (PreCraft preCraft : preCrafts) {
                preCraftStacks.addAll(preCraft.getPreCrafts());
            }
            reBuildPreCraft = false;
            return preCraftStacks;
        } else {
            return preCraftStacks;
        }
    }

    public List<ICell> getAllItemCells() {
        if (reworkCell) {
            this.storageDeviceItemsCells = new LinkedList<>();
            for (StorageDeviceCell device : storageDeviceCells) {
                storageDeviceItemsCells.addAll(device.getItemCells());
            }
            return new ArrayList<>(storageDeviceItemsCells);
        } else {
            return storageDeviceItemsCells;
        }
    }

    public Map<Integer, Processor> getProcessorsIds() {
        return processorsIds;
    }

    public List<ICell> getAll() {
        List<ICell> result = new LinkedList<>();
        for (StorageDeviceCell device : storageDeviceCells) {
            result.addAll(device.getItemCells());
            result.addAll(device.getFluidCells());
        }
        return new ArrayList<>(result);
    }

    public List<ICell> getAllFluidCells() {
        if (reworkCell) {
            this.storageDeviceFluidCells = new LinkedList<>();
            for (StorageDeviceCell device : storageDeviceCells) {
                storageDeviceFluidCells.addAll(device.getFluidCells());
            }
            return new ArrayList<>(storageDeviceFluidCells);
        } else {
            return storageDeviceFluidCells;
        }
    }

    public AutoCraftSystem createAutoCraft(AutoCraftSystemVisual autoCraftSystemVisual) {
        if (autoCraftSystemVisual == null
                || !autoCraftSystemVisual.canAddToProcessor()
                || autoCraftSystemVisual.getAutoCraftOutput() == null) return null;
        Map<SameStack, Integer> stackCountMap =
                new ConcurrentHashMap<>(autoCraftSystemVisual.getStacksForCraft());
        AutoCraftSystem system =
                new AutoCraftSystem(
                        autoCraftSystemVisual.getAutoCraftOutput(),
                        autoCraftSystemVisual.getPatternStackList());
        for (Map.Entry<SameStack, Integer> entry : stackCountMap.entrySet()) {
            SameStack sameStack = entry.getKey();
            if (sameStack.isItem()) {
                ItemStack stack = sameStack.getStack();
                int amountToCraft = entry.getValue();
                for (ICell cell : getAllItemCells()) {
                    if (amountToCraft == 0) break;
                    Identifier rl = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    Map<String, List<StorageStack>> map = cell.getStorageStack();
                    List<StorageStack> list = map.get(rl.toString());
                    if (list != null)
                        for (StorageStack storageStack : list) {
                            if (ModUtils.checkNbtEquality(
                                    storageStack.getTag(), stack.getComponents())) {
                                int amount = storageStack.getCount();
                                int toCraft =
                                        cell.getStacksForCraft()
                                                .getOrDefault(storageStack.getSlot(), 0);
                                amount -= toCraft;
                                if (amount > 0 && amountToCraft > 0) {
                                    int amount2 = Math.min(amount, amountToCraft);
                                    if (amount2 > 0) {
                                        amountToCraft -= amount2;
                                        cell.getStacksForCraft()
                                                .merge(
                                                        storageStack.getSlot(),
                                                        amount2,
                                                        Integer::sum);
                                        cell.setUpdate(true);
                                        system.addReserve(
                                                system.getReservedItemSlots(),
                                                rl.toString(),
                                                sameStack,
                                                amount2);
                                    }
                                }
                            }
                        }
                }
                if (amountToCraft > 0) {
                    removeAutoCraft(system);
                    return null;
                }
            }
            if (sameStack.isFluid()) {
                FluidStack stack = sameStack.getFluidStack();
                int amountToCraft = entry.getValue();
                for (ICell cell : getAllFluidCells()) {
                    if (amountToCraft == 0) break;
                    Identifier rl = BuiltInRegistries.FLUID.getKey(stack.getFluid());
                    Map<String, List<StorageStack>> map = cell.getStorageStack();
                    List<StorageStack> list = map.get(rl.toString());
                    if (list != null)
                        for (StorageStack storageStack : list) {
                            if (ModUtils.checkNbtEquality(
                                    storageStack.getTag(), stack.getComponents())) {
                                int amount = storageStack.getCount();
                                int toCraft =
                                        cell.getStacksForCraft()
                                                .getOrDefault(storageStack.getSlot(), 0);
                                amount -= toCraft;
                                if (amount > 0 && amountToCraft > 0) {
                                    int amount2 = Math.min(amount, amountToCraft);
                                    if (amount2 > 0) {
                                        amountToCraft -= amount2;
                                        cell.getStacksForCraft()
                                                .merge(
                                                        storageStack.getSlot(),
                                                        amount2,
                                                        Integer::sum);
                                        cell.setUpdate(true);
                                        system.addReserve(
                                                system.getReservedFluidSlots(),
                                                rl.toString(),
                                                sameStack,
                                                amount2);
                                    }
                                }
                            }
                        }
                }
                if (amountToCraft > 0) {
                    removeAutoCraft(system);
                    return null;
                }
            }
        }
        refreshCraftReservations();
        canUpdate = true;
        return system;
    }

    public PatternStack findPatternFor(ItemStack stack) {
        for (Interface intf : interfaces) {
            for (PatternStack ps : intf.getPatterns()) {
                for (SameStack sameStack : ps.output())
                    if (sameStack.isItem()
                            && sameStack.getStack().is(stack.getItem())
                            && ModUtils.compareNbt(
                                    sameStack.getStack().getComponents(),
                                    stack.getComponents(),
                                    true)) {
                        return ps;
                    }
            }
        }
        return null;
    }

    public PatternStack findPatternFor(FluidStack stack) {
        for (Interface intf : interfaces) {
            for (PatternStack ps : intf.getPatterns()) {
                for (SameStack sameStack : ps.output())
                    if (sameStack.isFluid() && sameStack.isCorrect(stack)) {
                        return ps;
                    }
            }
        }
        return null;
    }

    public void tick(Level level, Energy energy, BlockPos pos) {
        boolean powered = energy.useEnergy(this.consumeEnergy);
        if (!displayMonitors.isEmpty() && level.getGameTime() % 5 == 0) {
            displayStatistics.update(this, displayMonitors, System.nanoTime(), powered);
        }
        if (!powered) return;
        if (reworkCell) {
            getAllFluidCells();
            getAllItemCells();
            reworkCell = false;
        }
        if (reBuildPatterns) {
            this.getAllPatterns();
            reBuildPatterns = false;
        }
        if (reBuildPreCraft) {
            this.getPreCraftStacks();
            reBuildPreCraft = false;
        }
        if (level.getGameTime() % 2 == 0) {
            for (Import imp : imports) workImport(imp);
            for (Export exp : exports) workExport(exp);
        }

        stacksMapCount.clear();
        this.updateStacksMapCount();
        if (level.getGameTime() % 1200 == 0) {
            for (SameStack stack : preCraftStacks) {

                int amount =
                        stack.isFluid()
                                ? this.canRemoveExport(stack.getFluidStack())
                                : this.canRemoveExport(stack.getStack());
                if (amount < stack.getAmount()) {
                    int need = stack.getAmount() - amount;
                    Iterator<Processor> it3 = processors.iterator();
                    mainCycle:
                    while (it3.hasNext()) {
                        Processor processor = it3.next();
                        Iterator<AutoCraftSystem> it = processor.getAutoCrafts().iterator();

                        cycle2:
                        while (it.hasNext()) {
                            AutoCraftSystem autoCraftSystem = it.next();
                            if (autoCraftSystem.getAutoCraftOutput().getSameStack().equals(stack)) {
                                need -= autoCraftSystem.getAutoCraftOutput().getAll();
                                if (need <= 0) break mainCycle;
                            }
                        }
                    }
                    if (need > 0) {
                        SameStack sameStack = stack.copy();
                        sameStack.setAmount(need);
                        AutoCraftSystemVisual visual = this.createAutoCraftVisual(sameStack);
                        if (visual.canAddToProcessor() && this.hasAvailableProcessors()) {
                            this.addAutoCraft(this.createAutoCraft(visual));
                        }
                    }
                }
            }
        }
        if ((level.getGameTime() % 5 == 0 && canUpdate)) {

            Tuple<List<SameStack>, List<SameStack>> tupleItem = this.getAllStoredItemStacks();
            Tuple<List<SameStack>, List<SameStack>> tupleFluid = this.getAllStoredFluidStacks();
            this.stacks = tupleItem.getA();
            this.fluids = tupleFluid.getA();
            this.stacksCanCreate = tupleItem.getB();
            this.fluidsCanCreate = tupleFluid.getB();
            new PacketUpdateStorageCell(stacks, false, false, pos, level);
            new PacketUpdateStorageCell(fluids, true, false, pos, level);
            new PacketUpdateStorageCell(stacksCanCreate, false, true, pos, level);
            new PacketUpdateStorageCell(fluidsCanCreate, true, true, pos, level);
            new PacketUpdateStorageForCraft(stacksMapCount, pos, level);
            canUpdate = false;
        }
        for (Processor processor : processors) {
            Iterator<AutoCraftSystem> jobs = processor.getAutoCrafts().iterator();
            while (jobs.hasNext()) {
                AutoCraftSystem system = jobs.next();
                Iterator<AutoCraftStack> steps = system.getAutoStacks().iterator();
                while (steps.hasNext()) {
                    AutoCraftStack step = steps.next();
                    int operations =
                            executeRecipe(
                                    system,
                                    step.getPatternStack(),
                                    step.getSameStack(),
                                    step.getAll(),
                                    step.getCreate(),
                                    false);
                    if (operations > 0) {
                        markProcessorChanged(processor);
                        int produced = operations * step.getSameStack().getAmount();
                        if (step.getPatternStack().typeRecipe() == TypeRecipe.BLOCK) {
                            step.addCreate(produced);
                            recordPending(processor, system, step.getSameStack(), produced);
                        } else {
                            step.removeAllAmount(produced);
                        }
                    }
                    if (step.getAll() <= 0) steps.remove();
                }
                AutoCraftOutput output = system.getAutoCraftOutput();
                int operations =
                        executeRecipe(
                                system,
                                output.getPatternStack(),
                                output.getSameStack(),
                                output.getAll(),
                                output.getCreate(),
                                true);
                if (operations > 0) {
                    markProcessorChanged(processor);
                    int produced = operations * output.getSameStack().getAmount();
                    if (output.getPatternStack().typeRecipe() == TypeRecipe.BLOCK) {
                        output.addCreate(produced);
                        recordPending(processor, system, output.getSameStack(), produced);
                    } else {
                        output.removeAllAmount(produced);
                        displayStatistics.crafted(output.getSameStack(), produced);
                        system.removeCountAutoCraftStack(operations);
                    }
                }
                if (output.getAll() <= 0 || system.isEnd()) {
                    removeAutoCraft(system);
                    processor.removeNetworkCraft(system.getIndex());
                    jobs.remove();
                }
            }
        }
    }

    private static void markProcessorChanged(Processor processor) {
        if (processor instanceof BlockEntity block && block.getLevel() != null) block.setChanged();
    }

    private void recordPending(
            Processor processor, AutoCraftSystem system, SameStack output, int amount) {
        processor
                .getItemsForCraft(system.getIndex())
                .computeIfAbsent(output.getKey(), k -> new HashMap<>())
                .merge(output.copy(), amount, Integer::sum);
    }

    private void refreshCraftReservations() {
        stacksMapCount.clear();
        updateStacksMapCount();
    }

    private int executeRecipe(
            AutoCraftSystem system,
            PatternStack pattern,
            SameStack output,
            int remaining,
            int inFlight,
            boolean finalOutput) {
        if (pattern == null
                || output.isEmpty()
                || remaining <= inFlight
                || pattern.inputs().isEmpty()) return 0;
        int batch =
                Math.min(
                        (remaining - inFlight) / output.getAmount(),
                        getDifferenceStorage(output.isFluid()) / output.getAmount());
        if (batch <= 0) return 0;
        Map<SameStack, Integer> required = new LinkedHashMap<>();
        for (SameStack input : pattern.inputs()) {
            if (input.isEmpty()) return 0;
            long count = (long) required.getOrDefault(input, 0) + input.getAmount();
            if (count <= 0 || count > Integer.MAX_VALUE) return 0;
            required.put(input.copy(), (int) count);
        }
        for (var e : required.entrySet()) {
            int available = Math.min(system.getReservedAmount(e.getKey()), findStack(e.getKey()));
            batch = Math.min(batch, available / e.getValue());
        }
        if (batch <= 0) return 0;
        if (pattern.typeRecipe() == TypeRecipe.WORKBENCH) {

            if (!output.isItem() || required.keySet().stream().anyMatch(SameStack::isFluid))
                return 0;
            ItemStack result = output.getStack().copy();
            result.setCount(batch * output.getAmount());
            batch = Math.min(batch, canAdd(result) / output.getAmount());
            if (batch <= 0) return 0;
            int produced = batch * output.getAmount();
            int operations = batch;
            try (Transaction transaction = Transaction.openRoot()) {
                if (!extractRecipeInputs(required, operations, transaction)) return 0;
                List<ItemStackCell.ImportSlot> deposits =
                        planDeposits(output, getAllItemCells(), produced);
                if (deposits.stream().mapToInt(ItemStackCell.ImportSlot::amount).sum() != produced)
                    return 0;
                for (var slot : deposits) {
                    slot.insert(finalOutput ? 0 : slot.amount(), transaction);
                }
                StorageImportTransfer.afterCommit(
                        transaction,
                        () -> {
                            consumeReservations(system, required, operations);
                            if (!finalOutput) system.addReserve(output, produced);
                            displayStatistics.transfer(output, produced);
                        });
                transaction.commit();
            }
            refreshCraftReservations();
            canUpdate = true;
            return batch;
        }
        if (!(patternStackInterfaceMap.get(pattern) instanceof IMechanismInterface intf)) return 0;
        InterfaceSide sides = intf.getSides(pattern);
        if (sides == null) return 0;
        for (Direction direction : sides.getDirections()) {
            BlockEntity block = intf.getBlockEntity(direction);
            if (block == null || block.isRemoved() || block.getLevel() == null) continue;
            Level level = block.getLevel();
            BlockPos machinePos = block.getBlockPos();
            if (!level.hasChunkAt(machinePos)) continue;
            Direction machineSide = direction.getOpposite();
            ResourceHandler<ItemResource> items =
                    level.getCapability(Capabilities.Item.BLOCK, machinePos, machineSide);
            ResourceHandler<FluidResource> fluids =
                    level.getCapability(Capabilities.Fluid.BLOCK, machinePos, machineSide);
            int operations = dispatchMechanism(system, required, batch, items, fluids);
            if (operations > 0) return operations;
        }
        return 0;
    }

    private boolean extractRecipeInputs(
            Map<SameStack, Integer> required, int operations, TransactionContext transaction) {
        for (var entry : required.entrySet()) {
            SameStack resource = entry.getKey();
            int left = entry.getValue() * operations;
            for (ICell cell : resource.isFluid() ? getAllFluidCells() : getAllItemCells()) {
                if (cell instanceof ItemStackCell itemCell) {
                    Object type =
                            resource.isFluid()
                                    ? resource.getFluidStack().getFluid()
                                    : resource.getStack().getItem();
                    var measurement = displayStatistics.before(cell, type);
                    left -= itemCell.extractReservedForCraft(resource, left, transaction);
                    if (measurement != null)
                        StorageImportTransfer.afterCommit(transaction, measurement.completion());
                    if (left == 0) break;
                }
            }
            if (left > 0) return false;
        }
        return true;
    }

    private static void consumeReservations(
            AutoCraftSystem system, Map<SameStack, Integer> required, int operations) {
        required.forEach((resource, count) -> system.removeReserve(resource, count * operations));
    }

    private int dispatchMechanism(
            AutoCraftSystem system,
            Map<SameStack, Integer> required,
            int batch,
            @Nullable ResourceHandler<ItemResource> items,
            @Nullable ResourceHandler<FluidResource> fluids) {
        Map<SameStack, Integer> itemSlots = new LinkedHashMap<>();
        Set<Integer> usedSlots = new HashSet<>();
        if (required.keySet().stream().filter(SameStack::isFluid).count() > 1)
            batch = Math.min(batch, 1);
        try (Transaction planning = Transaction.openRoot()) {
            for (var requirement : required.entrySet()) {
                SameStack resource = requirement.getKey();
                int perRecipe = requirement.getValue();
                if (perRecipe <= 0) return 0;
                batch = Math.min(batch, Integer.MAX_VALUE / perRecipe);
                if (batch == 0) return 0;
                int wanted = perRecipe * batch;

                if (resource.isFluid()) {
                    if (fluids == null) return 0;
                    int accepted =
                            fluids.insert(
                                    FluidResource.of(resource.getFluidStack()), wanted, planning);
                    batch = Math.min(batch, accepted / perRecipe);
                } else {
                    if (items == null) return 0;
                    ItemResource item = ItemResource.of(resource.getStack());
                    int bestSlot = -1;
                    int bestAmount = 0;
                    for (int slot = 0; slot < items.size(); slot++) {
                        if (usedSlots.contains(slot)) continue;
                        try (Transaction simulation = Transaction.open(planning)) {
                            int accepted =
                                    items.insert(
                                            slot,
                                            item,
                                            Math.min(wanted, item.getMaxStackSize()),
                                            simulation);
                            if (accepted > bestAmount) {
                                bestAmount = accepted;
                                bestSlot = slot;
                            }
                        }
                    }
                    if (bestSlot < 0) return 0;
                    batch = Math.min(batch, bestAmount / perRecipe);
                    if (batch == 0) return 0;
                    int staged = batch * perRecipe;
                    if (items.insert(bestSlot, item, staged, planning) != staged) return 0;
                    usedSlots.add(bestSlot);
                    itemSlots.put(resource, bestSlot);
                }
                if (batch == 0) return 0;
            }
        }

        int operations = batch;
        try (Transaction transaction = Transaction.openRoot()) {
            if (!extractRecipeInputs(required, operations, transaction)) return 0;
            StorageImportTransfer.afterCommit(
                    transaction, () -> consumeReservations(system, required, operations));
            for (var requirement : required.entrySet()) {
                SameStack resource = requirement.getKey();
                int requested = requirement.getValue() * batch;
                int accepted =
                        resource.isFluid()
                                ? fluids.insert(
                                        FluidResource.of(resource.getFluidStack()),
                                        requested,
                                        transaction)
                                : items.insert(
                                        itemSlots.get(resource),
                                        ItemResource.of(resource.getStack()),
                                        requested,
                                        transaction);
                if (accepted != requested) return 0;
            }
            transaction.commit();
        }
        refreshCraftReservations();
        canUpdate = true;
        return batch;
    }

    private void updateStacksMapCount() {

        for (ICell cell : getAllItemCells()) {
            Map<String, List<StorageStack>> entries = cell.getStorageStack();
            ItemStack[] stacks = cell.getStacks();
            Map<Integer, Integer> toCraft = cell.getStacksForCraft();

            for (Map.Entry<String, List<StorageStack>> entry : entries.entrySet()) {

                for (StorageStack storageStack : entry.getValue()) {
                    int slot = storageStack.getSlot();
                    if (slot < 0
                            || slot >= stacks.length
                            || stacks[slot] == null
                            || stacks[slot].isEmpty()) {
                        continue;
                    }
                    SameStack sameStack = new SameStack(stacks[slot].copy());
                    int amount =
                            Math.max(
                                    0,
                                    Math.min(
                                            stacks[slot].getCount(),
                                            toCraft.getOrDefault(slot, 0)));
                    if (amount > 0) {
                        stacksMapCount
                                .computeIfAbsent(entry.getKey(), k -> new HashMap<>())
                                .merge(sameStack, amount, Integer::sum);
                    }
                }
            }
        }
        for (ICell cell : getAllFluidCells()) {
            Map<String, List<StorageStack>> entries = cell.getStorageStack();
            FluidStack[] stacks = cell.getFluids();
            Map<Integer, Integer> toCraft = cell.getStacksForCraft();

            for (Map.Entry<String, List<StorageStack>> entry : entries.entrySet()) {

                for (StorageStack storageStack : entry.getValue()) {
                    int slot = storageStack.getSlot();
                    if (slot < 0
                            || slot >= stacks.length
                            || stacks[slot] == null
                            || stacks[slot].isEmpty()) {
                        continue;
                    }
                    SameStack sameStack = new SameStack(stacks[slot].copy());
                    int amount =
                            Math.max(
                                    0,
                                    Math.min(
                                            stacks[slot].getAmount(),
                                            toCraft.getOrDefault(slot, 0)));
                    if (amount > 0) {
                        stacksMapCount
                                .computeIfAbsent(entry.getKey(), k -> new HashMap<>())
                                .merge(sameStack, amount, Integer::sum);
                    }
                }
            }
        }
    }

    public void addStack(ItemStack addItem) {
        DataComponentMap tag = addItem.getComponents();
        Item item = addItem.getItem();
        for (ICell cell : getAllItemCells()) {
            if (addItem.isEmpty()) return;
            if (addItem.getCount() <= 0) return;
            int amount = cell.canAddStack(addItem);
            if (amount > 0) {
                addItem.shrink(amount);
                try (var measurement = displayStatistics.before(cell, item)) {
                    cell.addStack(item, tag, amount);
                }
            }
        }
    }

    public void addStack(Item addItem, DataComponentMap tag, int amount) {

        for (ICell cell : getAllItemCells()) {
            if (addItem == Items.AIR) return;
            if (amount <= 0) return;
            int amount1 = cell.canAddStack(addItem, tag, amount);
            if (amount1 > 0) {
                amount -= amount1;
                try (var measurement = displayStatistics.before(cell, addItem)) {
                    cell.addStack(addItem, tag, amount1);
                }
            }
        }
    }

    public void addStackImport(
            ItemStack itemStack, Item addItem, DataComponentMap tag, int amount) {
        if (itemStack == null || addItem == null || addItem == Items.AIR || amount <= 0) {
            return;
        }

        storeImportedOutput(new SameStack(itemStack.copy()), tag, amount);
    }

    private int storeImportedOutput(SameStack resource, DataComponentMap tag, int amount) {
        if (resource.isEmpty() || amount <= 0) return 0;
        boolean fluid = resource.isFluid();
        int left = amount;
        for (ICell cell : fluid ? getAllFluidCells() : getAllItemCells()) {
            if (left <= 0) break;
            int capacity =
                    fluid
                            ? cell.canAddStack(resource.getFluidStack().getFluid(), tag, left)
                            : cell.canAddStack(resource.getStack().getItem(), tag, left);
            int accepted = Math.min(left, capacity);
            if (accepted <= 0) continue;
            List<CraftImport> claims = planCraftImports(resource, accepted);
            int reserved = reservedBy(claims);
            if (reserved > 0) storeInCell(cell, resource, tag, reserved, true);
            if (accepted > reserved) storeInCell(cell, resource, tag, accepted - reserved, false);
            completeImports(resource, claims);
            left -= accepted;
        }
        if (left != amount) refreshAfterImport();
        return amount - left;
    }

    private List<CraftImport> planCraftImports(SameStack resource, int amount) {
        List<CraftImport> claims = new ArrayList<>();
        int available = amount;
        for (Processor processor : processors) {
            for (Integer craftId : processor.getIndexes()) {
                if (available <= 0) return claims;
                AutoCraftSystem system = processor.getAutoCraft(craftId);
                if (system == null) continue;
                var pending = processor.getAllItemsForCraft().get(craftId);
                if (pending == null) continue;
                var byType = pending.get(resource.getKey());
                if (byType == null) continue;
                int expected = byType.getOrDefault(resource, 0);
                int budget = Math.min(expected, available);
                if (budget <= 0) continue;

                List<StepImport> steps = new ArrayList<>();
                int reserved = 0;
                for (AutoCraftStack step : system.getAutoStacks()) {
                    if (reserved >= budget) break;
                    if (!matchesImport(step.getPatternStack(), step.getSameStack(), resource))
                        continue;
                    int amountForStep =
                            Math.min(budget - reserved, Math.min(step.getAll(), step.getCreate()));
                    if (amountForStep <= 0) continue;
                    steps.add(new StepImport(step, amountForStep));
                    reserved += amountForStep;
                }
                AutoCraftOutput output = system.getAutoCraftOutput();
                int finished =
                        matchesImport(output.getPatternStack(), output.getSameStack(), resource)
                                ? Math.max(
                                        0,
                                        Math.min(
                                                budget - reserved,
                                                Math.min(output.getAll(), output.getCreate())))
                                : 0;
                claims.add(
                        new CraftImport(
                                processor, craftId, system, steps, reserved, finished, expected));
                available -= reserved + finished;
            }
        }
        return claims;
    }

    private static int reservedBy(List<CraftImport> claims) {
        return claims.stream().mapToInt(CraftImport::reserved).sum();
    }

    private static boolean matchesImport(
            PatternStack pattern, SameStack output, SameStack resource) {
        return pattern != null
                && pattern.typeRecipe() == TypeRecipe.BLOCK
                && output.equals(resource);
    }

    private void completeImports(SameStack resource, List<CraftImport> claims) {
        for (CraftImport claim : claims) {
            AutoCraftSystem system = claim.system();
            for (StepImport match : claim.steps()) {
                match.step().removeAllAmount(match.amount());
                match.step().removeCreate(match.amount());
            }
            if (claim.reserved() > 0) {
                system.addReserve(resource, claim.reserved());
                system.getAutoStacks()
                        .removeIf(
                                step ->
                                        step.getAll() <= 0
                                                && matchesImport(
                                                        step.getPatternStack(),
                                                        step.getSameStack(),
                                                        resource));
            }

            AutoCraftOutput output = system.getAutoCraftOutput();
            if (claim.finished() > 0) {

                int perRecipe = output.getSameStack().getAmount();
                int before = (int) ((output.getAll() + (long) perRecipe - 1) / perRecipe);
                output.removeAllAmount(claim.finished());
                output.removeCreate(claim.finished());
                displayStatistics.crafted(output.getSameStack(), claim.finished());
                int after = (int) ((output.getAll() + (long) perRecipe - 1) / perRecipe);
                system.removeCountAutoCraftStack(before - after);
            }
            long livePending = 0;
            for (AutoCraftStack step : system.getAutoStacks()) {
                if (matchesImport(step.getPatternStack(), step.getSameStack(), resource)) {
                    livePending += Math.max(0, Math.min(step.getAll(), step.getCreate()));
                }
            }
            if (matchesImport(output.getPatternStack(), output.getSameStack(), resource)) {
                livePending += Math.max(0, Math.min(output.getAll(), output.getCreate()));
            }
            var pending = claim.processor().getItemsForCraft(claim.id());
            var byType = pending.get(resource.getKey());
            int outstanding =
                    (int)
                            Math.min(
                                    claim.expected() - claim.reserved() - claim.finished(),
                                    livePending);
            if (outstanding <= 0) byType.remove(resource);
            else byType.put(resource.copy(), outstanding);
            if (byType.isEmpty()) pending.remove(resource.getKey());
            if (claim.reserved() > 0 || claim.finished() > 0 || outstanding != claim.expected()) {
                markProcessorChanged(claim.processor());
            }
            if (output.getAll() <= 0) {
                removeAutoCraft(system);
                claim.processor().removeCraft(claim.id());
            }
        }
    }

    private void refreshAfterImport() {
        refreshCraftReservations();
        canUpdate = true;
    }

    private record StepImport(AutoCraftStack step, int amount) {}

    private record CraftImport(
            Processor processor,
            int id,
            AutoCraftSystem system,
            List<StepImport> steps,
            int reserved,
            int finished,
            int expected) {}

    private void storeInCell(
            ICell cell, SameStack resource, DataComponentMap tag, int amount, boolean reserved) {
        if (resource.isFluid()) {
            Fluid fluid = resource.getFluidStack().getFluid();
            try (var measurement = displayStatistics.before(cell, fluid)) {
                if (reserved) cell.addFluidCrafting(fluid, tag, amount);
                else cell.addFluid(fluid, tag, amount);
            }
        } else {
            Item item = resource.getStack().getItem();
            try (var measurement = displayStatistics.before(cell, item)) {
                if (reserved) cell.addStackCrafting(item, tag, amount);
                else cell.addStack(item, tag, amount);
            }
        }
    }

    public void addStackCrafting(Item addItem, DataComponentMap tag, int amount) {

        for (ICell cell : getAllItemCells()) {
            if (addItem == Items.AIR) return;
            if (amount <= 0) return;
            int amount1 = cell.canAddStack(addItem, tag, amount);
            if (amount1 > 0) {
                amount -= amount1;
                try (var measurement = displayStatistics.before(cell, addItem)) {
                    cell.addStackCrafting(addItem, tag, amount1);
                }
            }
        }
    }

    public void addStackCraftingOutput(Item addItem, DataComponentMap tag, int amount) {

        for (ICell cell : getAllItemCells()) {
            if (addItem == Items.AIR) return;
            if (amount <= 0) return;
            int amount1 = cell.canAddStack(addItem, tag, amount);
            if (amount1 > 0) {
                amount -= amount1;
                try (var measurement = displayStatistics.before(cell, addItem)) {
                    cell.addStack(addItem, tag, amount1);
                }
            }
        }
    }

    public void addStackImport(FluidStack keyStack, Fluid fluid, DataComponentMap tag, int amount) {
        if (keyStack == null
                || keyStack.isEmpty()
                || fluid == null
                || fluid == Fluids.EMPTY
                || amount <= 0) return;
        storeImportedOutput(new SameStack(keyStack.copy()), tag, amount);
    }

    public void addStack(Fluid fluid, DataComponentMap tag, int amount) {

        for (ICell cell : getAllFluidCells()) {
            if (fluid == Fluids.EMPTY) return;
            if (amount <= 0) return;
            int amount1 = cell.canAddStack(fluid, tag, amount);
            if (amount1 > 0) {
                amount -= amount1;
                try (var measurement = displayStatistics.before(cell, fluid)) {
                    cell.addFluid(fluid, tag, amount1);
                }
            }
        }
    }

    public void addStack(FluidStack addItem) {
        DataComponentMap tag = addItem.getComponents();
        Fluid fluid = addItem.getFluid();
        for (ICell cell : getAllFluidCells()) {
            if (addItem.isEmpty()) return;
            if (addItem.getAmount() <= 0) return;
            int amount = cell.canAddStack(addItem);
            if (amount > 0) {
                addItem.shrink(amount);
                try (var measurement = displayStatistics.before(cell, fluid)) {
                    cell.addFluid(fluid, tag, amount);
                }
            }
        }
    }

    public int getDifferenceStorage() {
        long sum = 0L;

        for (ICell cell : getAllItemCells()) {
            long diff = (long) cell.getCellInfo().capacity() - cell.getStorage();

            if (diff <= 0) {
                continue;
            }

            if (diff > STORAGE_LIMIT) {
                sum = STORAGE_LIMIT;
                break;
            }

            if (sum + diff > STORAGE_LIMIT) {
                sum = STORAGE_LIMIT;
                break;
            }

            sum += diff;
        }

        return (int) sum;
    }

    public int getDifferenceStorage(boolean fluid) {
        long sum = 0L;
        Iterable<ICell> cells = fluid ? getAllFluidCells() : getAllItemCells();

        for (ICell cell : cells) {
            long diff = (long) cell.getCellInfo().capacity() - cell.getStorage();

            if (diff <= 0) {
                continue;
            }

            if (diff > STORAGE_LIMIT) {
                sum = STORAGE_LIMIT;
                break;
            }

            if (sum + diff > STORAGE_LIMIT) {
                sum = STORAGE_LIMIT;
                break;
            }

            sum += diff;
        }

        return (int) sum;
    }

    public double getItemStorage() {
        double sum = 0;
        for (ICell cell : getAllItemCells()) {
            sum += cell.getStorage();
        }
        return sum;
    }

    public double getItemMaxStorage() {
        double sum = 0;
        for (ICell cell : getAllItemCells()) {
            sum += cell.getCellInfo().capacity();
        }
        return sum;
    }

    public int findStackForWorkBench(SameStack stack) {

        Map<SameStack, Integer> map = stacksMapCount.get(stack.getKey());
        if (map == null) return 0;
        Integer amount = map.get(stack);
        if (amount == null || amount == 0) return 0;
        return amount;
    }

    public int findStack(SameStack stack) {
        Identifier rl;
        if (!stack.getStack().isEmpty()) {
            rl = BuiltInRegistries.ITEM.getKey(stack.getStack().getItem());
        } else {
            rl = BuiltInRegistries.FLUID.getKey(stack.getFluidStack().getFluid());
        }
        Map<SameStack, Integer> map = stacksMapCount.get(rl.toString());
        if (map == null) return 0;
        Integer amount = map.get(stack);
        if (amount == null || amount == 0) return 0;
        return amount;
    }

    public void workImport(Import imp) {
        TypeRedstone redstone = imp.getRedstone();
        if (redstone != TypeRedstone.NONE) {
            int signal = imp.getRedstoneSignal();
            if (redstone == TypeRedstone.FULL ? signal != 15 : signal <= 7) return;
        }
        BlockEntity block = imp.getBlockEntityNeighbor();
        if (block == null || block.isRemoved()) return;
        Level level = block.getLevel();
        BlockPos pos = block.getBlockPos();
        if (level == null || !level.hasChunkAt(pos)) return;
        boolean blacklist = imp.getTypeSlots() == EnumTypeSlots.BLACKLIST;
        if (imp.getTypeStack() == TypeStack.ITEM) {
            var items = level.getCapability(Capabilities.Item.BLOCK, pos, imp.getDirection());
            if (items == null) return;
            List<ItemStack> filters = imp.getStacks();
            List<ICell> cells = getAllItemCells();
            int capacity = getDifferenceStorage();
            for (int slot = 0; slot < items.size() && capacity > 0; slot++) {
                ItemResource item = items.getResource(slot);
                if (item.isEmpty()) continue;
                ItemStack candidate = item.toStack(1);
                if (!checkItemFilter(imp, candidate, filters, blacklist, slot)) continue;
                SameStack resource = new SameStack(candidate);
                capacity -=
                        StorageImportTransfer.pull(
                                items,
                                slot,
                                item,
                                capacity,
                                (offered, tx) -> stageImport(resource, cells, offered, tx));
            }
        } else if (imp.getTypeStack() == TypeStack.FLUID) {
            var fluids = level.getCapability(Capabilities.Fluid.BLOCK, pos, imp.getDirection());
            if (fluids == null) return;
            List<FluidStack> filters = imp.getFluidStacks();
            List<ICell> cells = getAllFluidCells();
            int capacity = getDifferenceStorage(true);
            for (int tank = 0; tank < fluids.size() && capacity > 0; tank++) {
                FluidResource fluid = fluids.getResource(tank);
                if (fluid.isEmpty()) continue;
                FluidStack candidate = fluid.toStack(1);
                if (!checkFluidFilter(imp, candidate, filters, blacklist, tank)) continue;
                SameStack resource = new SameStack(candidate);
                capacity -=
                        StorageImportTransfer.pull(
                                fluids,
                                tank,
                                fluid,
                                capacity,
                                (offered, tx) -> stageImport(resource, cells, offered, tx));
            }
        }
    }

    @Nullable
    private StorageImportTransfer.Deposit stageImport(
            SameStack resource, List<ICell> cells, int amount, TransactionContext transaction) {
        List<ItemStackCell.ImportSlot> deposits = planDeposits(resource, cells, amount);
        int accepted = deposits.stream().mapToInt(ItemStackCell.ImportSlot::amount).sum();
        if (accepted == 0) return null;

        List<CraftImport> claims = planCraftImports(resource, accepted);
        int reserved = reservedBy(claims);
        for (var slot : deposits) {
            int reservedHere = Math.min(slot.amount(), reserved);
            slot.insert(reservedHere, transaction);
            reserved -= reservedHere;
        }
        return new StorageImportTransfer.Deposit(
                accepted,
                () -> {
                    displayStatistics.transfer(resource, accepted);
                    completeImports(resource, claims);
                    refreshAfterImport();
                });
    }

    private static List<ItemStackCell.ImportSlot> planDeposits(
            SameStack resource, List<ICell> cells, int amount) {
        List<ItemStackCell.ImportSlot> deposits = new ArrayList<>();
        int left = amount;
        for (ICell cell : cells) {
            if (!(cell instanceof ItemStackCell itemCell)) continue;
            var slot = itemCell.planImport(resource, left);
            if (slot == null) continue;
            deposits.add(slot);
            left -= slot.amount();
            if (left == 0) break;
        }
        return deposits;
    }

    public void workExport(Export exp) {
        TypeRedstone redstone = exp.getRedstone();
        if (redstone != TypeRedstone.NONE) {
            int levelRedstone = exp.getRedstoneSignal();
            boolean can =
                    (TypeRedstone.FULL == redstone && levelRedstone == 15)
                            || (TypeRedstone.HALF == redstone && levelRedstone > 7);
            if (!can) return;
        }
        TypeStack typeStack = exp.getTypeStack();
        BlockEntity block = exp.getBlockEntityNeighbor();
        List<ItemStack> listStacks = exp.getStacks();
        List<FluidStack> listFluidStacks = exp.getFluidStacks();

        if (block == null
                || block.isRemoved()
                || block.getLevel() == null
                || !block.getLevel().hasChunkAt(block.getBlockPos())) return;

        if (typeStack == TypeStack.ITEM) {

            if (listStacks == null || listStacks.isEmpty()) return;

            ResourceHandler<ItemResource> itemHandler =
                    block.getLevel()
                            .getCapability(
                                    Capabilities.Item.BLOCK,
                                    block.getBlockPos(),
                                    exp.getDirection());
            if (itemHandler == null) return;

            TypeSlot slotType = exp.getSlotMode();

            int n = listStacks.size();
            int[] order = null;

            if (slotType == TypeSlot.RANDOM) {
                order = new int[n];
                for (int i = 0; i < n; i++) order[i] = i;

                for (int i = n - 1; i > 0; i--) {
                    int j = IUCore.random.nextInt(i + 1);
                    int tmp = order[i];
                    order[i] = order[j];
                    order[j] = tmp;
                }
            }

            for (int t = 0; t < n; t++) {
                int i = (slotType == TypeSlot.QUEUE) ? t : order[t];
                ItemStack filter = listStacks.get(i);
                if (filter.isEmpty()) continue;

                int available = this.canRemoveExport(filter);
                if (available <= 0) continue;

                int index = exp.getIndexFromSlot(i);
                if (index < -1 || index >= itemHandler.size()) continue;
                ResourceHandler<ItemResource> destination =
                        index == -1
                                ? itemHandler
                                : RangedResourceHandler.ofSingleIndex(itemHandler, index);
                ItemResource resource = ItemResource.of(filter);
                int limit = Math.min(available, filter.getMaxStackSize() * 4);
                transferFromStorage(
                        destination,
                        resource,
                        limit,
                        getAllItemCells(),
                        (cell, amount, transaction) ->
                                cell.extractForTransfer(resource, amount, transaction));
            }
        }

        if (typeStack == TypeStack.FLUID) {

            if (listFluidStacks == null || listFluidStacks.isEmpty()) return;

            ResourceHandler<FluidResource> fluidHandler =
                    block.getLevel()
                            .getCapability(
                                    Capabilities.Fluid.BLOCK,
                                    block.getBlockPos(),
                                    exp.getDirection());
            if (fluidHandler == null) return;

            int n = listFluidStacks.size();
            int[] order = null;
            TypeSlot slotType = exp.getSlotMode();

            if (slotType == TypeSlot.RANDOM) {
                order = new int[n];
                for (int i = 0; i < n; i++) order[i] = i;

                for (int i = n - 1; i > 0; i--) {
                    int j = IUCore.random.nextInt(i + 1);
                    int tmp = order[i];
                    order[i] = order[j];
                    order[j] = tmp;
                }
            }
            for (int t = 0; t < listFluidStacks.size(); t++) {
                int i = (slotType == TypeSlot.QUEUE) ? t : order[t];

                FluidStack filter = listFluidStacks.get(i);
                if (filter.isEmpty()) continue;

                int available = this.canRemoveExport(filter);
                if (available <= 0) continue;
                FluidResource resource = FluidResource.of(filter);
                transferFromStorage(
                        fluidHandler,
                        resource,
                        available,
                        getAllFluidCells(),
                        (cell, amount, transaction) ->
                                cell.extractForTransfer(resource, amount, transaction));
            }
        }
    }

    public int removeStack(FluidStack request) {
        if (request == null || request.isEmpty()) {
            return 0;
        }

        int remaining = request.getAmount();
        int amount1 = 0;

        for (ICell cell : getAllFluidCells()) {
            if (remaining <= 0) break;
            request.setAmount(remaining);

            int extracted;
            try (var measurement = displayStatistics.before(cell, request.getFluid())) {
                extracted = cell.removeFluid(request);
            }
            remaining -= extracted;
            amount1 += extracted;
        }

        return amount1;
    }

    public ItemStack insertIntoHandler(
            Export export,
            ResourceHandler<ItemResource> handler,
            ItemStack stack,
            boolean simulate,
            int needSlot) {
        if (stack.isEmpty()) return stack;
        int index = export.getIndexFromSlot(needSlot);
        if (index < -1 || index >= handler.size()) return stack;
        ItemResource resource = ItemResource.of(stack);
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted =
                    index == -1
                            ? handler.insert(resource, stack.getCount(), transaction)
                            : handler.insert(index, resource, stack.getCount(), transaction);
            if (!simulate) transaction.commit();
            return stack.copyWithCount(stack.getCount() - inserted);
        }
    }

    public boolean checkItemFilter(
            Import imp, ItemStack stack, List<ItemStack> filters, boolean isBlackList, int slot) {
        if (filters == null || filters.isEmpty()) {
            return isBlackList;
        }
        TypeComponent component = imp.getComponent();
        for (int i = 0; i < filters.size(); i++) {
            ItemStack filter = filters.get(i);
            int index = imp.getIndexFromSlot(i);
            if ((index == -1 || index == slot)
                    && !filter.isEmpty()
                    && filter.getItem() == stack.getItem()) {
                if (component == TypeComponent.IGNORE
                        || ((filter.getComponents() == null && stack.getComponents() == null)
                                || ModUtils.compareNbt(
                                        filter.getComponents(), stack.getComponents(), true))) {
                    return !isBlackList;
                }
            }
        }

        return isBlackList;
    }

    public boolean checkFluidFilter(
            Import imp, FluidStack stack, List<FluidStack> filters, boolean isBlackList, int slot) {
        if (filters == null || filters.isEmpty()) {
            return !isBlackList;
        }
        TypeComponent component = imp.getComponent();
        for (int i = 0; i < filters.size(); i++) {
            FluidStack filter = filters.get(i);
            int index = imp.getIndexFromSlot(i);
            if ((index == -1 || index == slot)
                    && !filter.isEmpty()
                    && filter.getFluid() == stack.getFluid()) {
                if (component == TypeComponent.IGNORE
                        || (filter.getComponentsPatch().isEmpty()
                                || ModUtils.compareNbt(
                                        filter.getComponents(), stack.getComponents(), true))) {
                    return !isBlackList;
                }
            }
        }

        return isBlackList;
    }

    public int canAdd(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }

        ItemStack remaining = stack.copy();
        int inserted = 0;

        for (ICell cell : getAllItemCells()) {
            if (remaining.isEmpty()) {
                break;
            }

            int accepted = cell.canAddStack(remaining);
            if (accepted > 0) {
                accepted = Math.min(accepted, remaining.getCount());
                inserted += accepted;
                remaining.shrink(accepted);
            }
        }

        return inserted;
    }

    public int canAdd(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return 0;

        FluidStack copy = stack.copy();
        int inserted = 0;

        for (ICell cell : getAllFluidCells()) {
            if (copy.isEmpty()) break;
            int accepted = cell.canAddStack(copy);
            if (accepted > 0) {
                inserted += accepted;
                copy.shrink(accepted);
            }
        }
        return inserted;
    }

    public int canRemove(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }

        ItemStack remaining = stack.copy();
        int removable = 0;

        for (ICell cell : getAllItemCells()) {
            if (remaining.isEmpty()) {
                break;
            }

            List<StorageStack> availableStacks = cell.getStorageStackFromItem(remaining);
            for (StorageStack stored : availableStacks) {
                int reserved =
                        Math.max(0, cell.getStacksForCraft().getOrDefault(stored.getSlot(), 0));
                reserved = Math.min(reserved, stored.getCount());
                int available = Math.max(0, stored.getCount() - reserved);
                int take = Math.min(available, remaining.getCount());

                if (take > 0) {
                    removable += take;
                    remaining.shrink(take);
                }
                if (remaining.isEmpty()) {
                    break;
                }
            }
        }

        return removable;
    }

    public @Nullable ItemStack exchangeMonitorFluid(
            ItemStack containers,
            FluidStack request,
            boolean deposit,
            Predicate<ItemStack> acceptsResult) {
        if (containers.isEmpty() || request.isEmpty()) return null;
        FluidContainerAccess access = FluidContainerAccess.of(containers);
        if (access == null) return null;

        int count = containers.getCount();
        FluidResource resource = FluidResource.of(request);
        SameStack key = new SameStack(request);
        List<ICell> cells = getAllFluidCells();
        int limit =
                deposit
                        ? planDeposits(key, cells, request.getAmount()).stream()
                                .mapToInt(ItemStackCell.ImportSlot::amount)
                                .sum()
                        : canRemoveMonitor(request);
        int limitPerContainer = limit / count;
        if (limitPerContainer <= 0) return null;

        try (Transaction transaction = Transaction.openRoot()) {
            int perContainer =
                    deposit
                            ? access.drain(resource::equals, limitPerContainer, transaction)
                                    .getAmount()
                            : access.fluids().insert(resource, limitPerContainer, transaction);
            if (perContainer <= 0) return null;

            ItemStack result = access.result();
            if (!result.isEmpty() && count > result.getMaxStackSize()) return null;
            result = result.copyWithCount(count);
            if (!acceptsResult.test(result)) return null;

            int total = perContainer * count;
            if (deposit) {
                var slots = planDeposits(key, cells, total);
                for (var slot : slots) slot.insert(0, transaction);
                if (slots.stream().mapToInt(ItemStackCell.ImportSlot::amount).sum() != total)
                    return null;
            } else {
                int extracted = 0;
                for (ICell cell : cells) {
                    if (!(cell instanceof ItemStackCell itemCell)) continue;
                    extracted +=
                            itemCell.extractForTransfer(resource, total - extracted, transaction);
                    if (extracted == total) break;
                }
                if (extracted != total) return null;
            }

            transaction.commit();
            displayStatistics.transfer(resource, deposit ? total : -total);
            canUpdate = true;
            return result;
        }
    }

    public int depositMonitorItems(
            ItemStack request, ResourceHandler<ItemResource> source, int slot) {
        if (request.isEmpty() || slot < 0 || slot >= source.size()) return 0;
        ItemResource resource = ItemResource.of(request);
        if (!resource.equals(source.getResource(slot))) return 0;

        return StorageImportTransfer.pull(
                source,
                slot,
                resource,
                request.getCount(),
                (offered, transaction) -> {
                    var deposits = planDeposits(new SameStack(request), getAllItemCells(), offered);
                    int accepted =
                            deposits.stream().mapToInt(ItemStackCell.ImportSlot::amount).sum();
                    if (accepted == 0) return null;
                    for (var deposit : deposits) deposit.insert(0, transaction);
                    return new StorageImportTransfer.Deposit(
                            accepted,
                            () -> {
                                displayStatistics.transfer(resource, accepted);
                                canUpdate = true;
                            });
                });
    }

    public int withdrawMonitorItems(ItemStack request, ResourceHandler<ItemResource> destination) {
        int offered = canRemoveMonitor(request);
        if (offered <= 0) return 0;
        ItemResource resource = ItemResource.of(request);
        return transferFromStorage(
                destination,
                resource,
                offered,
                getAllItemCells(),
                (cell, amount, transaction) ->
                        cell.extractForTransfer(resource, amount, transaction));
    }

    @FunctionalInterface
    private interface CellExtraction {
        int extract(ItemStackCell cell, int amount, Transaction transaction);
    }

    private <T extends Resource> int transferFromStorage(
            ResourceHandler<T> destination,
            T resource,
            int offered,
            List<ICell> cells,
            CellExtraction extraction) {
        try (Transaction transaction = Transaction.openRoot()) {
            int accepted;
            try (Transaction simulation = Transaction.open(transaction)) {
                accepted =
                        ResourceHandlerUtil.insertStacking(
                                destination, resource, offered, simulation);
            }
            if (accepted == 0) return 0;

            int extracted = 0;
            for (ICell cell : cells) {
                if (cell instanceof ItemStackCell itemCell) {
                    extracted += extraction.extract(itemCell, accepted - extracted, transaction);
                    if (extracted == accepted) break;
                }
            }
            if (extracted == 0
                    || ResourceHandlerUtil.insertStacking(
                                    destination, resource, extracted, transaction)
                            != extracted) {
                return 0;
            }

            transaction.commit();
            displayStatistics.transfer(resource, -extracted);
            canUpdate = true;
            return extracted;
        }
    }

    public int canRemoveMonitor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;

        long removable = 0;
        for (ICell cell : getAllItemCells()) {
            for (StorageStack entry : cell.getStorageStackFromItem(stack)) {
                removable += entry.getCount();
            }
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Map<SameStack, Integer> reservations = stacksMapCount.get(id.toString());
        int reserved =
                reservations == null ? 0 : reservations.getOrDefault(new SameStack(stack), 0);
        return Math.clamp(removable - reserved, 0, stack.getCount());
    }

    public int canRemoveMonitor(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return 0;

        long removable = 0;
        for (ICell cell : getAllFluidCells()) {
            List<StorageStack> availableStacks = cell.getStorageStackFromFluid(stack);
            for (StorageStack s : availableStacks) {
                if (ModUtils.compareNbt(s.getTag(), stack.getComponents(), true)) {
                    int take = s.getCount();
                    removable += take;
                }
            }
        }
        Identifier resourceLocation = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        Map<SameStack, Integer> reservations = stacksMapCount.get(resourceLocation.toString());
        int reserved =
                reservations == null ? 0 : reservations.getOrDefault(new SameStack(stack), 0);
        return Math.clamp(removable - reserved, 0, stack.getAmount());
    }

    public int canRemoveExport(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;

        long removable = 0;

        for (ICell cell : getAllItemCells()) {

            List<StorageStack> availableStacks = cell.getStorageStackFromItem(stack);
            for (StorageStack s : availableStacks) {
                int take = s.getCount();
                int toCraft =
                        Math.max(
                                0,
                                Math.min(
                                        take,
                                        cell.getStacksForCraft().getOrDefault(s.getSlot(), 0)));
                removable += Math.max(0, take - toCraft);
            }
        }

        return (int) Math.min(Integer.MAX_VALUE, removable);
    }

    public int canRemove(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return 0;

        FluidStack copy = stack.copy();
        int removable = 0;

        for (ICell cell : getAllFluidCells()) {
            if (copy.isEmpty()) break;
            List<StorageStack> availableStacks = cell.getStorageStackFromFluid(copy);
            for (StorageStack s : availableStacks) {
                int reserved = cell.getStacksForCraft().getOrDefault(s.getSlot(), 0);
                int take = Math.min(s.getCount() - reserved, copy.getAmount());
                if (take > 0) {
                    removable += take;
                    copy.shrink(take);
                }
                if (copy.isEmpty()) break;
            }
        }

        return removable;
    }

    public int canRemoveExport(FluidStack stack) {
        if (stack == null || stack.isEmpty()) return 0;

        long removable = 0;

        for (ICell cell : getAllFluidCells()) {
            List<StorageStack> availableStacks = cell.getStorageStackFromFluid(stack);
            for (StorageStack s : availableStacks) {
                int take = Math.max(0, s.getCount());
                int toCraft =
                        Math.max(
                                0,
                                Math.min(
                                        take,
                                        cell.getStacksForCraft().getOrDefault(s.getSlot(), 0)));
                removable += Math.max(0, take - toCraft);
            }
        }

        return (int) Math.min(Integer.MAX_VALUE, removable);
    }

    public int removeStackWithIgnoring(Item request, DataComponentMap tag, int amount) {
        if (request == null || request == Items.AIR) {
            return 0;
        }

        int remaining = amount;
        int amount1 = 0;
        for (ICell cell : getAllItemCells()) {
            if (remaining <= 0) break;
            int extracted;
            try (var measurement = displayStatistics.before(cell, request)) {
                extracted = cell.removeStackWithIgnoringAmount(request, tag, remaining);
            }

            amount1 += extracted;
            remaining -= extracted;
        }

        return amount1;
    }

    public int removeStackWithIgnoringCrafting(Item request, DataComponentMap tag, int amount) {
        if (request == null || request == Items.AIR) {
            return 0;
        }

        int remaining = amount;
        int amount1 = 0;
        for (ICell cell : getAllItemCells()) {
            if (remaining <= 0) break;
            int extracted;
            try (var measurement = displayStatistics.before(cell, request)) {
                extracted = cell.removeStackWithIgnoringAmountCrafting(request, tag, remaining);
            }

            amount1 += extracted;
            remaining -= extracted;
        }

        return amount1;
    }

    public void removeStack(ItemStack request) {
        if (request == null || request.isEmpty()) {
            return;
        }

        int remaining = request.getCount();
        Item item = request.getItem();
        DataComponentMap tag = request.getComponents();
        for (ICell cell : getAllItemCells()) {
            if (remaining <= 0) break;
            int extracted;
            try (var measurement = displayStatistics.before(cell, item)) {
                extracted = cell.removeStack(item, tag, remaining);
            }
            remaining -= extracted;
        }
    }

    public void removeStackCrafting(ItemStack request) {
        if (request == null || request.isEmpty()) {
            return;
        }

        int remaining = request.getCount();
        Item item = request.getItem();
        DataComponentMap tag = request.getComponents();
        for (ICell cell : getAllItemCells()) {
            if (remaining <= 0) break;
            int extracted;
            try (var measurement = displayStatistics.before(cell, item)) {
                extracted = cell.removeStackCrafting(item, tag, remaining);
            }
            remaining -= extracted;
        }
    }

    public void removeFluidStack(FluidStack request) {
        if (request == null || request.isEmpty()) {
            return;
        }

        int remaining = request.getAmount();
        Fluid item = request.getFluid();
        DataComponentMap tag = request.getComponents();
        for (ICell cell : getAllFluidCells()) {
            if (remaining <= 0) break;
            int extracted;
            try (var measurement = displayStatistics.before(cell, item)) {
                extracted = cell.removeFluid(item, tag, remaining);
            }
            remaining -= extracted;
        }
    }

    public void removeFluidStackCrafting(FluidStack request) {
        if (request == null || request.isEmpty()) {
            return;
        }

        int remaining = request.getAmount();
        Fluid item = request.getFluid();
        DataComponentMap tag = request.getComponents();
        for (ICell cell : getAllFluidCells()) {
            if (remaining <= 0) break;
            int extracted;
            try (var measurement = displayStatistics.before(cell, item)) {
                extracted = cell.removeFluidCrafting(item, tag, remaining);
            }
            remaining -= extracted;
        }
    }

    public void reBuild(List<Path> paths, Level level) {
        this.consumeEnergy = 0;
        onUnload(level);
        if (paths != null) {
            List<BlockPos> poses = new ArrayList<>();
            paths.forEach(
                    path -> {
                        ISink sink = path.getSink();
                        BlockEntity blockEntity = level.getBlockEntity(sink.getPos());
                        if (blockEntity instanceof ElectricStorage storage) {
                            poses.add(sink.getPos());
                            addElement(storage);
                        }
                    });
            new PacketUpdateNetworkSystem(level, poses, this.controller.getPos(), false);
        }
    }

    public void reBuild(Level level, List<BlockPos> paths) {

        this.consumeEnergy = 0;
        this.indexProcessor = 0;
        onUnload(level);
        paths.forEach(
                path -> {
                    BlockEntity blockEntity = level.getBlockEntity(path);
                    if (blockEntity instanceof ElectricStorage storage) addElement(storage);
                });
        new PacketUpdateNetworkSystem(level, paths, this.controller.getPos(), false);
    }

    public void onUnload(Level level) {
        List<BlockPos> posList =
                new ArrayList<>(
                        (storageDeviceCells.size()
                                + preCrafts.size()
                                + interfaces.size()
                                + this.processors.size()));
        storageDeviceCells.forEach(
                interf -> {
                    interf.setStorageNetwork(null);
                    posList.add(interf.getPos());
                });

        this.processorsIds.clear();
        this.indexProcessor = 0;
        this.storageDeviceCells.clear();
        preCrafts.forEach(
                interf -> {
                    interf.setStorageNetwork(null);
                    posList.add(interf.getPos());
                });
        this.preCrafts.clear();
        this.consumeEnergy = 0;
        interfaces.forEach(
                interf -> {
                    interf.setStorageNetwork(null);
                    posList.add(interf.getPos());
                });
        this.interfaces.clear();
        this.processors.forEach(
                interf -> {
                    interf.setStorageNetwork(null);
                    posList.add(interf.getPos());
                    interf.setId(-1);
                });
        this.processors.clear();
        this.monitors.forEach(
                interf -> {
                    interf.setStorageNetwork(null);
                    posList.add(interf.getPos());
                });
        this.monitors.clear();
        this.displayMonitors.clear();
        this.displayStatistics.clear();
        this.imports.clear();
        this.exports.clear();
        this.consumeEnergy = 0;
        this.patternStackInterfaceMap.clear();
        if (!posList.isEmpty()
                && level != null
                && !level.isClientSide()
                && !WorldData.isStoppingOrUnloading(level)
                && level.getServer() != null
                && level.getServer().isRunning()) {
            new PacketUpdateNetworkSystem(level, posList, this.controller.getPos(), true);
        }
    }

    public List<SameStack> getFluids() {
        return fluids == null ? Collections.emptyList() : fluids;
    }

    public void setFluids(List<SameStack> stacks) {
        this.fluids = stacks;
    }

    public List<SameStack> getStacks() {
        return stacks == null ? Collections.emptyList() : stacks;
    }

    public List<SameStack> getFluidsCanCreate() {
        return fluidsCanCreate == null ? Collections.emptyList() : fluidsCanCreate;
    }

    public List<SameStack> getStacksCanCreate() {
        return stacksCanCreate == null ? Collections.emptyList() : stacksCanCreate;
    }

    public void setItems(List<SameStack> stacks) {
        this.stacks = stacks;
    }

    public void setFluidsCreate(List<SameStack> stacks) {
        this.fluidsCanCreate = stacks;
    }

    public void setItemsCreate(List<SameStack> stacks) {
        this.stacksCanCreate = stacks;
    }

    public boolean hasFreeEnergy() {
        return controller.getPower() > 0;
    }

    public void removeAutoCraft(AutoCraftSystem system) {
        if (system == null) return;
        Map<String, Map<SameStack, Integer>> fluidList = system.getReservedFluidSlots();
        Map<String, Map<SameStack, Integer>> itemSlots = system.getReservedItemSlots();
        if (!fluidList.isEmpty()) {
            for (ICell cell : getAllFluidCells()) {
                Iterator<Map.Entry<String, Map<SameStack, Integer>>> outerIt =
                        fluidList.entrySet().iterator();

                while (outerIt.hasNext()) {
                    Map.Entry<String, Map<SameStack, Integer>> outer = outerIt.next();
                    Map<SameStack, Integer> inner = outer.getValue();

                    Iterator<Map.Entry<SameStack, Integer>> innerIt = inner.entrySet().iterator();

                    while (innerIt.hasNext()) {
                        Map.Entry<SameStack, Integer> innerEntry = innerIt.next();

                        int remove =
                                cell.removeFluidFromListCraft(
                                        innerEntry.getKey(), innerEntry.getValue());
                        innerEntry.setValue(remove);
                        if (innerEntry.getValue() <= 0) {
                            innerIt.remove();
                        }
                    }

                    if (inner.isEmpty()) {
                        outerIt.remove();
                    }
                }
            }
        }
        if (!itemSlots.isEmpty()) {
            for (ICell cell : getAllItemCells()) {
                Iterator<Map.Entry<String, Map<SameStack, Integer>>> outerIt =
                        itemSlots.entrySet().iterator();

                while (outerIt.hasNext()) {
                    Map.Entry<String, Map<SameStack, Integer>> outer = outerIt.next();
                    Map<SameStack, Integer> inner = outer.getValue();

                    Iterator<Map.Entry<SameStack, Integer>> innerIt = inner.entrySet().iterator();

                    while (innerIt.hasNext()) {
                        Map.Entry<SameStack, Integer> innerEntry = innerIt.next();

                        int remove =
                                cell.removeItemFromListCraft(
                                        innerEntry.getKey(), innerEntry.getValue());
                        innerEntry.setValue(remove);
                        if (innerEntry.getValue() <= 0) {
                            innerIt.remove();
                        }
                    }

                    if (inner.isEmpty()) {
                        outerIt.remove();
                    }
                }
            }
        }
        refreshCraftReservations();
        canUpdate = true;
        if (!fluidList.isEmpty() || !itemSlots.isEmpty()) {
            IUCore.LOGGER.warn(
                    "Storage autocraft {}: some reservations were not present in connected cells",
                    system.getIndex());
        }
    }

    public long repairOrphanedReservations() {
        for (Processor processor : processors) {
            if (!processor.getAutoCrafts().isEmpty()) return -1;
        }
        long released = 0;
        for (ICell cell : getAll()) {
            Map<Integer, Integer> reserved = cell.getStacksForCraft();
            if (reserved.isEmpty()) continue;
            for (int amount : reserved.values()) released += Math.max(0, amount);
            reserved.clear();
            cell.setUpdate(true);
        }
        refreshCraftReservations();
        canUpdate = true;
        return released;
    }

    public double getConsumeEnergy() {
        return consumeEnergy;
    }
}
