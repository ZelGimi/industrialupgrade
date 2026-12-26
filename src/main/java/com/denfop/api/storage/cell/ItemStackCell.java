package com.denfop.api.storage.cell;

import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.storage.StorageStack;
import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.api.transfer.TransactionalFluidTank;
import com.denfop.api.transfer.TransactionalItemSlot;
import com.denfop.componets.Fluids;
import com.denfop.containermenu.ContainerMenuAgriculturalAnalyzer;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.datacomponent.StorageCellData;
import com.denfop.inventory.Inventory;
import com.denfop.items.ItemStackInventory;
import com.denfop.utils.ModUtils;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;

public class ItemStackCell extends ItemStackInventory implements ICell {

    public final int inventorySize;
    public final ItemStack itemStack1;
    protected final FluidStack[] inventory_fluid;
    private final CellInfo cellInfo;
    private final int maxCapacity;
    private final boolean isFluid;
    private final Deque<Integer> freeSlots = new ArrayDeque<>();
    private final Set<Integer> dirtyContentSlots = new HashSet<>();
    private final StorageCellJournal transfers = new StorageCellJournal();
    private final Map<Integer, TransactionalItemSlot> transferSlots = new HashMap<>();
    private final Map<Integer, ResourceHandler<FluidResource>> fluidTransferSlots = new HashMap<>();
    public Map<String, List<StorageStack>> storageMap = new HashMap<>();
    public Map<Integer, Integer> stacksForCraft = new HashMap<>();
    boolean save = false;
    private int storage;
    private StorageCellData storageCellData;

    public ItemStackCell(ItemStack stack, CellInfo cellInfo) {
        super(null, stack, cellInfo.typeCell() == TypeCell.FLUID ? 100 : 300);

        this.inventorySize = cellInfo.typeCell() == TypeCell.FLUID ? 100 : 300;

        this.inventory = makeMutableInventory(this.inventory, this.inventorySize);

        this.inventory_fluid = new FluidStack[this.inventorySize];
        Arrays.fill(this.inventory_fluid, FluidStack.EMPTY);

        this.itemStack1 = stack;
        this.cellInfo = cellInfo;
        this.maxCapacity = cellInfo.capacity();
        this.isFluid = cellInfo.typeCell() == TypeCell.FLUID;

        this.storageCellData = containerStack.get(DataComponentsInit.STORAGE_CELL);
        if (this.storageCellData == null) {
            this.storageCellData = StorageCellData.createEmpty(this.inventorySize);
            this.containerStack.set(DataComponentsInit.STORAGE_CELL, this.storageCellData);
        } else {
            this.storageCellData = this.storageCellData.normalize(this.inventorySize);
            this.containerStack.set(DataComponentsInit.STORAGE_CELL, this.storageCellData);
        }

        loadForStacks(this.storageCellData);
        loadContentFromComponents();
        normalizeCraftReservations();
        rebuildFreeSlots();
    }

    private static DataComponentPatch toPatch(@Nullable DataComponentMap map) {
        if (map == null || map.isEmpty()) {
            return DataComponentPatch.EMPTY;
        }

        if (map instanceof PatchedDataComponentMap patched) {
            return patched.asPatch();
        }

        PatchedDataComponentMap patched = new PatchedDataComponentMap(DataComponentMap.EMPTY);
        patched.setAll(map);
        return patched.asPatch();
    }

    private static boolean equalComponents(@Nullable DataComponentMap first, @Nullable DataComponentMap second) {
        if ((first == null || first.isEmpty()) && (second == null || second.isEmpty())) {
            return true;
        }
        if (first == null || second == null) {
            return false;
        }
        return ModUtils.compareNbt(first, second, true);
    }

    private static boolean strictEqualComponents(@Nullable DataComponentMap first, @Nullable DataComponentMap second) {
        if ((first == null || first.isEmpty()) && (second == null || second.isEmpty())) {
            return true;
        }
        if (first == null || second == null) {
            return false;
        }
        return ModUtils.compareNbt(first, second, false);
    }

    private static ItemStack buildItemStack(Item item, int count, @Nullable DataComponentMap components) {
        if (item == Items.AIR || count <= 0) {
            return ItemStack.EMPTY;
        }
        if (components == null || components.isEmpty()) {
            return new ItemStack(item, count);
        }
        return new ItemStack(BuiltInRegistries.ITEM.wrapAsHolder(item), count, toPatch(components));
    }

    private static FluidStack buildFluidStack(Fluid fluid, int amount, @Nullable DataComponentMap components) {
        if (fluid == Fluids.EMPTY || amount <= 0) {
            return FluidStack.EMPTY;
        }
        if (components == null || components.isEmpty()) {
            return new FluidStack(fluid, amount);
        }
        return new FluidStack(BuiltInRegistries.FLUID.wrapAsHolder(fluid), amount, toPatch(components));
    }

    private static List<ItemStack> makeMutableInventory(List<ItemStack> source, int size) {
        List<ItemStack> result = new ArrayList<>(size);

        if (source != null) {
            int limit = Math.min(source.size(), size);
            for (int i = 0; i < limit; i++) {
                ItemStack stack = source.get(i);
                result.add(stack == null ? ItemStack.EMPTY : stack.copy());
            }
        }

        while (result.size() < size) {
            result.add(ItemStack.EMPTY);
        }

        return result;
    }

    private void markSlotDirty(int slot) {
        if (slot < 0 || slot >= this.inventorySize) {
            return;
        }
        this.dirtyContentSlots.add(slot);
        this.save = true;
    }

    private void loadForStacks(StorageCellData data) {
        this.stacksForCraft.clear();
        List<Integer> craft = data.stacksForCraft();

        for (int i = 0; i < Math.min(craft.size(), this.inventorySize); i++) {
            int value = craft.get(i);
            if (value > 0) {
                this.stacksForCraft.put(i, value);
            }
        }
    }

    private void normalizeCraftReservations() {
        Iterator<Map.Entry<Integer, Integer>> iterator = this.stacksForCraft.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, Integer> entry = iterator.next();
            int slot = entry.getKey();
            int reserved = entry.getValue() == null ? 0 : entry.getValue();

            if (slot < 0 || slot >= this.inventorySize || reserved <= 0) {
                iterator.remove();
                this.save = true;
                continue;
            }

            int physicalAmount;
            if (this.isFluid) {
                FluidStack fluid = this.inventory_fluid[slot];
                physicalAmount = fluid == null || fluid.isEmpty() ? 0 : fluid.getAmount();
            } else {
                ItemStack item = this.inventory.get(slot);
                physicalAmount = ModUtils.isEmpty(item) ? 0 : item.getCount();
            }

            int normalized = Math.min(reserved, physicalAmount);
            if (normalized <= 0) {
                iterator.remove();
                this.save = true;
            } else if (normalized != reserved) {
                entry.setValue(normalized);
                this.save = true;
            }
        }
    }

    private void loadContentFromComponents() {
        this.storageMap.clear();
        this.storage = 0;

        if (this.isFluid) {
            List<FluidStack> fluids = this.storageCellData.fluids();
            for (int slot = 0; slot < this.inventorySize; slot++) {
                FluidStack stack = slot < fluids.size() ? fluids.get(slot) : FluidStack.EMPTY;
                if (stack == null || stack.isEmpty()) {
                    this.inventory_fluid[slot] = FluidStack.EMPTY;
                    continue;
                }

                FluidStack copy = stack.copy();
                this.inventory_fluid[slot] = copy;
                this.storage += copy.getAmount();

                Identifier rl = BuiltInRegistries.FLUID.getKey(copy.getFluid());
                List<StorageStack> list = this.storageMap.computeIfAbsent(rl.toString(), k -> new ArrayList<>());
                list.add(new StorageStack(copy.getComponents(), copy.getAmount(), slot));
            }
        } else {
            for (int slot = 0; slot < Math.min(this.inventory.size(), this.inventorySize); slot++) {
                ItemStack stack = this.inventory.get(slot);
                if (ModUtils.isEmpty(stack)) {
                    continue;
                }

                this.storage += stack.getCount();

                Identifier rl = BuiltInRegistries.ITEM.getKey(stack.getItem());
                List<StorageStack> list = this.storageMap.computeIfAbsent(rl.toString(), k -> new ArrayList<>());
                list.add(new StorageStack(stack.getComponents(), stack.getCount(), slot));
            }
        }
    }

    private void rebuildFreeSlots() {
        this.freeSlots.clear();

        if (this.isFluid) {
            for (int i = 0; i < this.inventorySize; i++) {
                if (this.inventory_fluid[i] == null || this.inventory_fluid[i].isEmpty()) {
                    this.freeSlots.add(i);
                }
            }
        } else {
            for (int i = 0; i < Math.min(this.inventory.size(), this.inventorySize); i++) {
                if (ModUtils.isEmpty(this.inventory.get(i))) {
                    this.freeSlots.add(i);
                }
            }
        }
    }

    @Override
    public Map<String, List<StorageStack>> getStorageStack() {
        return this.storageMap;
    }

    @Override
    public ItemStack[] getStacks() {
        return this.inventory.toArray(new ItemStack[0]);
    }

    @Override
    public FluidStack[] getFluids() {
        return this.inventory_fluid;
    }

    @Override
    public CellInfo getCellInfo() {
        return this.cellInfo;
    }

    public int size() {
        return this.inventorySize;
    }

    public int canAddStack(ItemStack stack) {
        if (stack == null) {
            throw new NullPointerException("null ItemStack");
        }
        if (stack.isEmpty()) {
            return 0;
        }

        int request = stack.getCount();


        if (this.storage >= this.maxCapacity) {
            return 0;
        }

        int allowedByCapacity = Math.min(request, this.maxCapacity - this.storage);
        Identifier rl = BuiltInRegistries.ITEM.getKey(stack.getItem());
        List<StorageStack> list = storageMap.get(rl.toString());
        if (list != null) {
            int canInsert;
            for (StorageStack storageStack : list) {
                if (ModUtils.compareNbt(storageStack.getTag(), stack.getComponents(), true)) {
                    canInsert = getInventoryStackLimit() - storageStack.getCount();
                    canInsert = Math.min(canInsert, allowedByCapacity);
                    return canInsert;
                }
            }
            if (this.freeSlots.isEmpty())
                return 0;
            return allowedByCapacity;
        } else {
            if (this.freeSlots.isEmpty())
                return 0;
            return allowedByCapacity;
        }
    }

    @Override
    public int canAddStack(Item item, DataComponentMap tag, int amount) {
        if (item == null) {
            throw new NullPointerException("null ItemStack");
        }
        if (item == Items.AIR) {
            return 0;
        }

        int request = amount;


        if (this.storage >= this.maxCapacity) {
            return 0;
        }

        int allowedByCapacity = Math.min(request, this.maxCapacity - this.storage);
        Identifier rl = BuiltInRegistries.ITEM.getKey(item);
        List<StorageStack> list = storageMap.get(rl.toString());
        if (list != null) {
            int canInsert = 0;
            for (StorageStack storageStack : list) {
                if (equalComponents(storageStack.getTag(), tag)) {
                    canInsert = getInventoryStackLimit() - storageStack.getCount();
                    canInsert = Math.min(canInsert, allowedByCapacity);
                    return canInsert;
                }
            }
            if (this.freeSlots.isEmpty())
                return 0;
            return allowedByCapacity;
        } else {
            if (this.freeSlots.isEmpty())
                return 0;
            return allowedByCapacity;
        }
    }

    @Override
    public int canAddStack(Item item, DataComponentMap tag, int amount, StorageStack storageStack) {
        if (item == null) {
            throw new NullPointerException("null Item");
        }
        if (item == Items.AIR || amount <= 0) {
            return 0;
        }

        if (this.storage >= this.maxCapacity) {
            return 0;
        }

        int allowedByCapacity = Math.min(amount, this.maxCapacity - this.storage);


        int canInsert = 0;
        if (equalComponents(storageStack.getTag(), tag)) {
            canInsert = getInventoryStackLimit() - storageStack.getCount();
            canInsert = Math.min(canInsert, allowedByCapacity);
            return canInsert;
        }
        return canInsert;

    }

    @Override
    public int canAddStack(Fluid fluid, DataComponentMap tag, int amount, StorageStack storageStack) {
        if (fluid == null) {
            throw new NullPointerException("null Fluid");
        }
        if (fluid == Fluids.EMPTY || amount <= 0) {
            return 0;
        }

        if (this.storage >= this.maxCapacity) {
            return 0;
        }

        int allowedByCapacity = Math.min(amount, this.maxCapacity - this.storage);


        int canInsert = 0;
        if (equalComponents(storageStack.getTag(), tag)) {
            canInsert = getInventoryStackLimit() - storageStack.getCount();
            canInsert = Math.min(canInsert, allowedByCapacity);
            return canInsert;
        }

        return Math.min(amount, this.maxCapacity - this.storage);
    }

    @Override
    public int canAddStack(FluidStack stack) {
        if (stack == null) {
            throw new NullPointerException("null FluidStack");
        }
        if (stack.isEmpty()) {
            return 0;
        }

        if (this.storage >= this.maxCapacity) {
            return 0;
        }
        int allowedByCapacity = Math.min(stack.getAmount(), this.maxCapacity - this.storage);


        Identifier rl = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        List<StorageStack> list = storageMap.get(rl.toString());
        if (list != null) {
            int canInsert = 0;
            for (StorageStack storageStack : list) {
                if (equalComponents(storageStack.getTag(), stack.getComponents())) {
                    canInsert = getInventoryStackLimit() - storageStack.getCount();
                    canInsert = Math.min(canInsert, allowedByCapacity);
                    return canInsert;
                }
            }
            if (this.freeSlots.isEmpty())
                return 0;
            return allowedByCapacity;
        } else {
            if (this.freeSlots.isEmpty())
                return 0;
            return allowedByCapacity;
        }
    }

    @Override
    public int canAddStack(Fluid fluid, DataComponentMap tag, int amount) {
        if (fluid == null) {
            throw new NullPointerException("null Fluid");
        }
        if (fluid == Fluids.EMPTY || amount <= 0) {
            return 0;
        }

        if (this.storage >= this.maxCapacity) {
            return 0;
        }
        int allowedByCapacity = Math.min(amount, this.maxCapacity - this.storage);


        Identifier rl = BuiltInRegistries.FLUID.getKey(fluid);
        List<StorageStack> list = storageMap.get(rl.toString());
        if (list != null) {
            int canInsert = 0;
            for (StorageStack storageStack : list) {
                if (equalComponents(storageStack.getTag(), tag)) {
                    canInsert = getInventoryStackLimit() - storageStack.getCount();
                    canInsert = Math.min(canInsert, allowedByCapacity);
                    return canInsert;
                }
            }
            if (this.freeSlots.isEmpty())
                return 0;
            return allowedByCapacity;
        } else {
            if (this.freeSlots.isEmpty())
                return 0;
            return allowedByCapacity;
        }
    }

    @Override
    public void setUpdate(boolean update) {
        this.save = update;
    }

    @Override
    public List<StorageStack> getStorageStackFromItem(ItemStack stack) {
        Identifier rl = BuiltInRegistries.ITEM.getKey(stack.getItem());
        List<StorageStack> result = new LinkedList<>();
        List<StorageStack> storage = this.storageMap.get(rl.toString());

        if (storage != null) {
            for (StorageStack entry : storage) {
                if (strictEqualComponents(stack.getComponents(), entry.getTag())) {
                    result.add(entry);
                }
            }
        }

        return result;
    }

    @Override
    public List<StorageStack> getStorageStackFromFluid(FluidStack stack) {
        Identifier rl = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        List<StorageStack> result = new LinkedList<>();
        List<StorageStack> storage = this.storageMap.get(rl.toString());

        if (storage != null) {
            for (StorageStack entry : storage) {
                if (strictEqualComponents(stack.getComponents(), entry.getTag())) {
                    result.add(entry);
                }
            }
        }

        return result;
    }

    @Override
    public boolean needUpdate() {
        return this.save;
    }

    public void add(int count, int slot) {
        ItemStack current = this.get(slot);
        current.grow(count);
        markSlotDirty(slot);
    }

    @Override
    public int add(ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return -1;
        }

        Identifier rl = BuiltInRegistries.ITEM.getKey(stack.getItem());
        List<StorageStack> list = this.storageMap.get(rl.toString());

        if (list != null) {
            for (StorageStack entry : list) {
                if (equalComponents(entry.getTag(), stack.getComponents())) {
                    if (!simulate) {
                        this.add(stack.getCount(), entry.getSlot());
                    }
                    return entry.getSlot();
                }
            }
        }

        if (this.freeSlots.isEmpty()) {
            return -1;
        }

        int slot = this.freeSlots.peekFirst();
        if (!simulate) {
            this.setItem(slot, stack.copy());
        }
        return slot;
    }

    public int add(Item item, DataComponentMap tag, int count, boolean simulate) {
        if (item == Items.AIR || count <= 0) {
            return -1;
        }

        Identifier rl = BuiltInRegistries.ITEM.getKey(item);
        List<StorageStack> list = this.storageMap.get(rl.toString());

        if (list != null) {
            for (StorageStack entry : list) {
                if (equalComponents(entry.getTag(), tag)) {
                    if (!simulate) {
                        this.add(count, entry.getSlot());
                    }
                    return entry.getSlot();
                }
            }
        }

        if (this.freeSlots.isEmpty()) {
            return -1;
        }

        int slot = this.freeSlots.peekFirst();
        if (!simulate) {
            this.setItem(slot, buildItemStack(item, count, tag));
        }
        return slot;
    }

    @Override
    public ItemStack addStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int toInsert = Math.min(stack.getCount(), Math.max(0, this.maxCapacity - this.storage));
        if (toInsert <= 0) {
            return stack.copy();
        }

        Identifier rl = BuiltInRegistries.ITEM.getKey(stack.getItem());
        List<StorageStack> list = this.storageMap.computeIfAbsent(rl.toString(), k -> new ArrayList<>());

        for (StorageStack entry : list) {
            if (equalComponents(entry.getTag(), stack.getComponents())) {
                entry.addCount(toInsert);
                this.add(toInsert, entry.getSlot());
                this.storage += toInsert;

                if (toInsert == stack.getCount()) {
                    return ItemStack.EMPTY;
                }
                return buildItemStack(stack.getItem(), stack.getCount() - toInsert, stack.getComponents());
            }
        }

        int slotId = this.add(buildItemStack(stack.getItem(), toInsert, stack.getComponents()), false);
        if (slotId < 0) {
            return stack.copy();
        }

        list.add(new StorageStack(stack.getComponents(), toInsert, slotId));
        this.storage += toInsert;

        if (toInsert == stack.getCount()) {
            return ItemStack.EMPTY;
        }

        return buildItemStack(stack.getItem(), stack.getCount() - toInsert, stack.getComponents());
    }

    @Override
    public void addStack(Item item, DataComponentMap tag, int amount) {
        if (item == Items.AIR || amount <= 0) {
            return;
        }

        int toInsert = Math.min(amount, Math.max(0, this.maxCapacity - this.storage));
        if (toInsert <= 0) {
            return;
        }

        Identifier rl = BuiltInRegistries.ITEM.getKey(item);
        List<StorageStack> list = this.storageMap.computeIfAbsent(rl.toString(), k -> new ArrayList<>());

        for (StorageStack entry : list) {
            if (equalComponents(entry.getTag(), tag)) {
                entry.addCount(toInsert);
                this.add(toInsert, entry.getSlot());
                this.storage += toInsert;
                return;
            }
        }

        int slotId = this.add(item, tag, toInsert, false);
        if (slotId < 0) {
            return;
        }

        list.add(new StorageStack(tag, toInsert, slotId));
        this.storage += toInsert;
    }

    @Override
    public void addStack(Item item, DataComponentMap tag, int amount, StorageStack stack1) {
        if (item == Items.AIR || amount <= 0) {
            return;
        }

        int toInsert = Math.min(amount, Math.max(0, this.maxCapacity - this.storage));
        if (toInsert <= 0) {
            return;
        }

        if (equalComponents(stack1.getTag(), tag)) {
            stack1.addCount(toInsert);
            this.add(toInsert, stack1.getSlot());
            this.storage += toInsert;
            return;
        }

        this.addStack(item, tag, toInsert);
    }

    @Override
    public void addStackCrafting(Item item, DataComponentMap tag, int amount) {
        if (item == Items.AIR || amount <= 0) {
            return;
        }

        int toInsert = Math.min(amount, Math.max(0, this.maxCapacity - this.storage));
        if (toInsert <= 0) {
            return;
        }

        Identifier rl = BuiltInRegistries.ITEM.getKey(item);
        List<StorageStack> list = this.storageMap.computeIfAbsent(rl.toString(), k -> new ArrayList<>());

        for (StorageStack entry : list) {
            if (equalComponents(entry.getTag(), tag)) {
                entry.addCount(toInsert);
                this.add(toInsert, entry.getSlot());
                this.stacksForCraft.merge(entry.getSlot(), toInsert, Integer::sum);
                this.storage += toInsert;
                this.save = true;
                return;
            }
        }

        int slotId = this.add(item, tag, toInsert, false);
        if (slotId < 0) {
            return;
        }

        list.add(new StorageStack(tag, toInsert, slotId));
        this.stacksForCraft.put(slotId, toInsert);
        this.storage += toInsert;
        this.save = true;
    }

    @Override
    public FluidStack addFluid(FluidStack stack) {
        if (stack.isEmpty()) {
            return FluidStack.EMPTY;
        }

        int toInsert = Math.min(stack.getAmount(), Math.max(0, this.maxCapacity - this.storage));
        if (toInsert <= 0) {
            return stack.copy();
        }

        Identifier rl = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        List<StorageStack> list = this.storageMap.computeIfAbsent(rl.toString(), k -> new ArrayList<>());

        for (StorageStack entry : list) {
            if (equalComponents(entry.getTag(), stack.getComponents())) {
                entry.addCount(toInsert);
                this.addFluidDirect(entry.getSlot(), toInsert);
                this.storage += toInsert;

                if (toInsert == stack.getAmount()) {
                    return FluidStack.EMPTY;
                }
                return buildFluidStack(stack.getFluid(), stack.getAmount() - toInsert, stack.getComponents());
            }
        }

        int slotId = addFluidDirect(stack.getFluid(), stack.getComponents(), toInsert, false);
        if (slotId < 0) {
            return stack.copy();
        }

        list.add(new StorageStack(stack.getComponents(), toInsert, slotId));
        this.storage += toInsert;

        if (toInsert == stack.getAmount()) {
            return FluidStack.EMPTY;
        }

        return buildFluidStack(stack.getFluid(), stack.getAmount() - toInsert, stack.getComponents());
    }

    @Override
    public void addFluid(Fluid fluid, DataComponentMap tag, int amount) {
        if (fluid == Fluids.EMPTY || amount <= 0) {
            return;
        }

        int toInsert = Math.min(amount, Math.max(0, this.maxCapacity - this.storage));
        if (toInsert <= 0) {
            return;
        }

        Identifier rl = BuiltInRegistries.FLUID.getKey(fluid);
        List<StorageStack> list = this.storageMap.computeIfAbsent(rl.toString(), k -> new ArrayList<>());

        for (StorageStack entry : list) {
            if (equalComponents(entry.getTag(), tag)) {
                entry.addCount(toInsert);
                this.addFluidDirect(entry.getSlot(), toInsert);
                this.storage += toInsert;
                return;
            }
        }

        int slotId = addFluidDirect(fluid, tag, toInsert, false);
        if (slotId < 0) {
            return;
        }

        list.add(new StorageStack(tag, toInsert, slotId));
        this.storage += toInsert;
    }

    @Override
    public void addFluid(Fluid fluid, DataComponentMap tag, int amount, StorageStack stored) {
        if (fluid == Fluids.EMPTY || amount <= 0) {
            return;
        }

        int toInsert = Math.min(amount, Math.max(0, this.maxCapacity - this.storage));
        if (toInsert <= 0) {
            return;
        }

        if (equalComponents(stored.getTag(), tag)) {
            stored.addCount(toInsert);
            this.addFluidDirect(stored.getSlot(), toInsert);
            this.storage += toInsert;
            return;
        }

        this.addFluid(fluid, tag, toInsert);
    }

    @Override
    public void addFluidCrafting(Fluid fluid, DataComponentMap tag, int amount) {
        if (fluid == Fluids.EMPTY || amount <= 0) {
            return;
        }

        int toInsert = Math.min(amount, Math.max(0, this.maxCapacity - this.storage));
        if (toInsert <= 0) {
            return;
        }

        Identifier rl = BuiltInRegistries.FLUID.getKey(fluid);
        List<StorageStack> list = this.storageMap.computeIfAbsent(rl.toString(), k -> new ArrayList<>());

        for (StorageStack entry : list) {
            if (equalComponents(entry.getTag(), tag)) {
                entry.addCount(toInsert);
                this.addFluidDirect(entry.getSlot(), toInsert);
                this.stacksForCraft.merge(entry.getSlot(), toInsert, Integer::sum);
                this.storage += toInsert;
                this.save = true;
                return;
            }
        }

        int slotId = addFluidDirect(fluid, tag, toInsert, false);
        if (slotId < 0) {
            return;
        }

        list.add(new StorageStack(tag, toInsert, slotId));
        this.stacksForCraft.put(slotId, toInsert);
        this.storage += toInsert;
        this.save = true;
    }

    @Override
    public int removeFluid(FluidStack request) {
        if (request == null || request.isEmpty()) {
            return 0;
        }
        return removeFluid(request.getFluid(), request.getComponents(), request.getAmount());
    }

    @Override
    public int removeFluid(Fluid item, DataComponentMap tag, int remainingAmount) {
        if (item == null || item == Fluids.EMPTY || remainingAmount <= 0) {
            return 0;
        }

        Identifier rl = BuiltInRegistries.FLUID.getKey(item);
        List<StorageStack> list = this.storageMap.get(rl.toString());
        if (list == null || list.isEmpty()) {
            return 0;
        }

        int remaining = remainingAmount;
        int extracted = 0;

        for (Iterator<StorageStack> iterator = list.iterator(); iterator.hasNext() && remaining > 0; ) {
            StorageStack entry = iterator.next();
            if (!equalComponents(entry.getTag(), tag)) {
                continue;
            }

            int physical = Math.max(0, entry.getCount());
            int reserved = Math.max(0, this.stacksForCraft.getOrDefault(entry.getSlot(), 0));
            reserved = Math.min(reserved, physical);
            int available = physical - reserved;
            int toExtract = Math.min(available, remaining);
            if (toExtract <= 0) {
                continue;
            }

            entry.addCount(-toExtract);
            this.storage = Math.max(0, this.storage - toExtract);
            this.removeFluid(entry.getSlot(), toExtract);
            this.save = true;

            remaining -= toExtract;
            extracted += toExtract;

            if (entry.getCount() <= 0) {
                this.stacksForCraft.remove(entry.getSlot());
                iterator.remove();
            }
        }

        if (list.isEmpty()) {
            this.storageMap.remove(rl.toString());
        }

        return extracted;
    }

    @Override
    public int removeFluidCrafting(Fluid item, DataComponentMap tag, int remainingAmount) {
        if (item == null || item == Fluids.EMPTY || remainingAmount <= 0) {
            return 0;
        }

        Identifier rl = BuiltInRegistries.FLUID.getKey(item);
        List<StorageStack> list = this.storageMap.get(rl.toString());
        if (list == null || list.isEmpty()) {
            return 0;
        }

        int remaining = remainingAmount;
        int extracted = 0;

        for (Iterator<StorageStack> iterator = list.iterator(); iterator.hasNext() && remaining > 0; ) {
            StorageStack entry = iterator.next();
            if (!equalComponents(entry.getTag(), tag)) {
                continue;
            }

            int physical = Math.max(0, entry.getCount());
            int reserved = Math.max(0, this.stacksForCraft.getOrDefault(entry.getSlot(), 0));
            int toExtract = Math.min(Math.min(physical, reserved), remaining);
            if (toExtract <= 0) {
                continue;
            }

            int leftReserved = reserved - toExtract;
            if (leftReserved <= 0) {
                this.stacksForCraft.remove(entry.getSlot());
            } else {
                this.stacksForCraft.put(entry.getSlot(), leftReserved);
            }

            entry.addCount(-toExtract);
            this.storage = Math.max(0, this.storage - toExtract);
            this.removeFluid(entry.getSlot(), toExtract);
            this.save = true;

            remaining -= toExtract;
            extracted += toExtract;

            if (entry.getCount() <= 0) {
                this.stacksForCraft.remove(entry.getSlot());
                iterator.remove();
            }
        }

        if (list.isEmpty()) {
            this.storageMap.remove(rl.toString());
        }

        return extracted;
    }

    private FluidStack removeFluid(int index, int amount) {
        if (index < 0 || index >= this.inventory_fluid.length || amount <= 0) {
            return FluidStack.EMPTY;
        }

        FluidStack stack = this.inventory_fluid[index];
        if (stack == null || stack.isEmpty()) {
            this.stacksForCraft.remove(index);
            return FluidStack.EMPTY;
        }

        int toRemove = Math.min(amount, stack.getAmount());
        FluidStack result = stack.copy();
        result.setAmount(toRemove);

        if (toRemove >= stack.getAmount()) {
            this.inventory_fluid[index] = FluidStack.EMPTY;
            this.stacksForCraft.remove(index);
            if (!this.freeSlots.contains(index)) {
                this.freeSlots.add(index);
            }
        } else {
            FluidStack left = stack.copy();
            left.shrink(toRemove);
            this.inventory_fluid[index] = left;

            int reserved = this.stacksForCraft.getOrDefault(index, 0);
            if (reserved > left.getAmount()) {
                if (left.getAmount() <= 0) {
                    this.stacksForCraft.remove(index);
                } else {
                    this.stacksForCraft.put(index, left.getAmount());
                }
            }
        }

        markSlotDirty(index);
        return result;
    }

    @Override
    public int canAddFluid(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }

        int free = this.maxCapacity - this.storage;
        if (free <= 0) {
            return 0;
        }

        return Math.min(stack.getAmount(), free);
    }

    @Override
    public int addFluidDirect(FluidStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return -1;
        }

        Identifier rl = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        List<StorageStack> list = this.storageMap.get(rl.toString());

        if (list != null) {
            for (StorageStack entry : list) {
                if (equalComponents(entry.getTag(), stack.getComponents())) {
                    if (!simulate) {
                        this.addFluidDirect(entry.getSlot(), stack.getAmount());
                    }
                    return entry.getSlot();
                }
            }
        }

        if (this.freeSlots.isEmpty()) {
            return -1;
        }

        int slot = this.freeSlots.peekFirst();
        if (!simulate) {
            this.setFluid(slot, stack.copy());
        }

        return slot;
    }

    public int addFluidDirect(Fluid fluid, DataComponentMap tag, int amount, boolean simulate) {
        if (fluid == Fluids.EMPTY || amount <= 0) {
            return -1;
        }

        Identifier rl = BuiltInRegistries.FLUID.getKey(fluid);
        List<StorageStack> list = this.storageMap.get(rl.toString());

        if (list != null) {
            for (StorageStack entry : list) {
                if (equalComponents(entry.getTag(), tag)) {
                    if (!simulate) {
                        this.addFluidDirect(entry.getSlot(), amount);
                    }
                    return entry.getSlot();
                }
            }
        }

        if (this.freeSlots.isEmpty()) {
            return -1;
        }

        int slot = this.freeSlots.peekFirst();
        if (!simulate) {
            this.setFluid(slot, buildFluidStack(fluid, amount, tag));
        }

        return slot;
    }

    public void addFluidDirect(int slot, int amount) {
        FluidStack current = this.getFluid(slot);
        current.grow(amount);
        markSlotDirty(slot);
    }

    private void setFluid(int slot, FluidStack stack) {
        if (slot < 0 || slot >= this.inventorySize) {
            return;
        }

        FluidStack previous = this.inventory_fluid[slot];
        boolean incomingEmpty = stack == null || stack.isEmpty();
        boolean sameStoredFluid = !incomingEmpty
                && previous != null
                && !previous.isEmpty()
                && previous.getFluid() == stack.getFluid()
                && equalComponents(previous.getComponents(), stack.getComponents());

        if (incomingEmpty) {
            this.inventory_fluid[slot] = FluidStack.EMPTY;
            this.stacksForCraft.remove(slot);
            if (!this.freeSlots.contains(slot)) {
                this.freeSlots.add(slot);
            }
        } else {
            this.inventory_fluid[slot] = stack;
            this.freeSlots.remove(slot);
            if (!sameStoredFluid) {
                this.stacksForCraft.remove(slot);
            } else {
                int reserved = this.stacksForCraft.getOrDefault(slot, 0);
                int normalized = Math.max(0, Math.min(reserved, stack.getAmount()));
                if (normalized == 0) {
                    this.stacksForCraft.remove(slot);
                } else if (normalized != reserved) {
                    this.stacksForCraft.put(slot, normalized);
                }
            }
        }

        markSlotDirty(slot);
    }

    @Override
    public int removeItemFromListCraft(SameStack key, Integer value) {
        Identifier rl = BuiltInRegistries.ITEM.getKey(key.getStack().getItem());
        List<StorageStack> list = this.storageMap.get(rl.toString());
        if (list == null || list.isEmpty()) {
            return value;
        }

        for (StorageStack entry : list) {
            if (value == 0) {
                break;
            }

            if (equalComponents(entry.getTag(), key.getStack().getComponents())) {
                int reserved = this.stacksForCraft.getOrDefault(entry.getSlot(), 0);
                int remove = Math.min(reserved, value);

                if (remove > 0) {
                    value -= remove;
                    int left = reserved - remove;

                    if (left > 0) {
                        this.stacksForCraft.put(entry.getSlot(), left);
                    } else {
                        this.stacksForCraft.remove(entry.getSlot());
                    }
                    this.save = true;
                }
            }
        }

        return value;
    }

    @Override
    public int removeFluidFromListCraft(SameStack key, Integer value) {
        Identifier rl = BuiltInRegistries.FLUID.getKey(key.getFluidStack().getFluid());
        List<StorageStack> list = this.storageMap.get(rl.toString());
        if (list == null || list.isEmpty()) {
            return value;
        }

        for (StorageStack entry : list) {
            if (value == 0) {
                break;
            }

            if (equalComponents(entry.getTag(), key.getFluidStack().getComponents())) {
                int reserved = this.stacksForCraft.getOrDefault(entry.getSlot(), 0);
                int remove = Math.min(reserved, value);

                if (remove > 0) {
                    value -= remove;
                    int left = reserved - remove;

                    if (left > 0) {
                        this.stacksForCraft.put(entry.getSlot(), left);
                    } else {
                        this.stacksForCraft.remove(entry.getSlot());
                    }
                    this.save = true;
                }
            }
        }

        return value;
    }

    @Nullable
    public ImportSlot planImport(SameStack resource, int offered) {
        if (offered <= 0 || resource.isEmpty() || resource.isFluid() != isFluid) return null;
        int amount = Math.min(offered, maxCapacity - storage);
        if (amount <= 0) return null;

        String id = resource.getKey();
        ItemResource item = isFluid ? ItemResource.EMPTY : ItemResource.of(resource.getStack());
        FluidResource fluid = isFluid ? FluidResource.of(resource.getFluidStack()) : FluidResource.EMPTY;
        List<StorageStack> entries = storageMap.get(id);
        if (entries != null) {
            for (int index = 0; index < entries.size(); index++) {
                int slot = entries.get(index).getSlot();
                if (isFluid ? fluid.matches(inventory_fluid[slot]) : item.matches(inventory.get(slot))) {
                    return new ImportSlot(id, slot, index, amount, item, fluid);
                }
            }
        }
        Integer free = freeSlots.peekFirst();
        return free == null ? null : new ImportSlot(id, free, -1, amount, item, fluid);
    }


    public final class ImportSlot {
        private final String id;
        private final int slot;
        private final int index;
        private final int amount;
        private final ItemResource item;
        private final FluidResource fluid;

        private ImportSlot(String id, int slot, int index, int amount, ItemResource item, FluidResource fluid) {
            this.id = id;
            this.slot = slot;
            this.index = index;
            this.amount = amount;
            this.item = item;
            this.fluid = fluid;
        }

        public int amount() {
            return amount;
        }

        public void insert(int reserved, TransactionContext transaction) {
            int previous = isFluid ? inventory_fluid[slot].getAmount() : inventory.get(slot).getCount();
            int total = previous + amount;
            ItemStack nextItem = isFluid ? ItemStack.EMPTY : item.toStack(total);
            FluidStack nextFluid = isFluid ? fluid.toStack(total) : FluidStack.EMPTY;
            changeContents(id, slot, index, nextItem, nextFluid, amount, reserved, transaction);
        }
    }

    public int extractReservedForCraft(SameStack resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || resource.isFluid() != isFluid || amount <= 0) return 0;
        String id = resource.getKey();
        List<StorageStack> entries = storageMap.get(id);
        if (entries == null) return 0;
        DataComponentMap components = isFluid ? resource.getFluidStack().getComponents() : resource.getTag();
        int left = amount;
        for (int index = 0; index < entries.size() && left > 0;) {
            StorageStack entry = entries.get(index);
            int slot = entry.getSlot();
            int physical = isFluid ? inventory_fluid[slot].getAmount() : inventory.get(slot).getCount();
            int taken = equalComponents(entry.getTag(), components)
                    ? Math.min(left, Math.min(physical, stacksForCraft.getOrDefault(slot, 0))) : 0;
            if (taken <= 0) {
                index++;
                continue;
            }
            int remaining = physical - taken;
            ItemStack nextItem = isFluid || remaining == 0 ? ItemStack.EMPTY : inventory.get(slot).copyWithCount(remaining);
            FluidStack nextFluid = !isFluid || remaining == 0 ? FluidStack.EMPTY : inventory_fluid[slot].copyWithAmount(remaining);
            changeContents(id, slot, index, nextItem, nextFluid, -taken, -taken, transaction);
            left -= taken;
            if (remaining > 0) index++;
        }
        return amount - left;
    }

    private void changeContents(String id, int slot, int index, ItemStack nextItem, FluidStack nextFluid,
                                int delta, int reservedDelta, TransactionContext transaction) {
        List<StorageStack> entries = storageMap.get(id);
        StorageStack previousEntry = index < 0 ? null : entries.get(index);
        ItemStack oldItem = inventory.get(slot);
        FluidStack oldFluid = inventory_fluid[slot];
        Integer oldReserved = stacksForCraft.get(slot);
        boolean wasDirty = dirtyContentSlots.contains(slot);
        boolean neededSave = save;
        int total = isFluid ? nextFluid.getAmount() : nextItem.getCount();

        transfers.record(transaction, () -> {
            inventory.set(slot, oldItem);
            inventory_fluid[slot] = oldFluid;
            if (oldReserved == null) stacksForCraft.remove(slot);
            else stacksForCraft.put(slot, oldReserved);
            if (!wasDirty) dirtyContentSlots.remove(slot);
            save = neededSave;
            storage -= delta;
            if (previousEntry == null) {
                storageMap.get(id).removeLast();
                if (entries == null) storageMap.remove(id);
                freeSlots.addFirst(slot);
            } else if (total == 0) {
                storageMap.put(id, entries);
                entries.add(index, previousEntry);
                freeSlots.removeLast();
            } else {
                previousEntry.addCount(-delta);
            }
        });

        inventory.set(slot, nextItem);
        inventory_fluid[slot] = nextFluid;
        int reserved = Math.max(0, Math.min(total, (oldReserved == null ? 0 : oldReserved) + reservedDelta));
        if (reserved == 0) stacksForCraft.remove(slot);
        else stacksForCraft.put(slot, reserved);
        storage += delta;
        markSlotDirty(slot);

        if (previousEntry == null) {
            DataComponentMap tag = isFluid ? nextFluid.getComponents() : nextItem.getComponents();
            storageMap.computeIfAbsent(id, ignored -> new ArrayList<>()).add(new StorageStack(tag, total, slot));
            freeSlots.removeFirst();
        } else if (total == 0) {
            entries.remove(index);
            if (entries.isEmpty()) storageMap.remove(id);
            freeSlots.addLast(slot);
        } else {
            previousEntry.addCount(delta);
        }
    }

    public int extractForTransfer(ItemResource resource, int amount, TransactionContext transaction) {
        if (isFluid || resource.isEmpty() || amount <= 0) return 0;
        String id = BuiltInRegistries.ITEM.getKey(resource.getItem()).toString();
        List<StorageStack> entries = this.storageMap.get(id);
        if (entries == null) return 0;

        int extracted = 0;
        for (StorageStack entry : entries) {
            int slot = entry.getSlot();
            ItemStack current = this.inventory.get(slot);
            if (!resource.matches(current)) continue;

            int reserved = Math.max(0, this.stacksForCraft.getOrDefault(slot, 0));
            int take = Math.min(amount - extracted, current.getCount() - reserved);
            if (take <= 0) continue;

            TransactionalItemSlot handler = transferSlots.computeIfAbsent(slot, index -> new TransactionalItemSlot(
                    () -> this.inventory.get(index),
                    stack -> this.inventory.set(index, stack),
                    (original, remaining) -> finishTransferExtraction(BuiltInRegistries.ITEM.getKey(original.getItem()).toString(),
                            index, original.getCount(), remaining.getCount()),
                    this::getInventoryStackLimit));
            extracted += handler.extract(0, resource, take, transaction);
            if (extracted >= amount) break;
        }
        return extracted;
    }

    public int extractForTransfer(FluidResource resource, int amount, TransactionContext transaction) {
        if (!isFluid || resource.isEmpty() || amount <= 0) return 0;
        String id = BuiltInRegistries.FLUID.getKey(resource.getFluid()).toString();
        List<StorageStack> entries = this.storageMap.get(id);
        if (entries == null) return 0;

        int extracted = 0;
        for (StorageStack entry : entries) {
            int slot = entry.getSlot();
            FluidStack current = this.inventory_fluid[slot];
            if (!resource.matches(current)) continue;

            int reserved = Math.max(0, this.stacksForCraft.getOrDefault(slot, 0));
            int take = Math.min(amount - extracted, current.getAmount() - reserved);
            if (take <= 0) continue;

            ResourceHandler<FluidResource> handler = fluidTransferSlots.computeIfAbsent(slot, index ->
                    new TransactionalFluidTank(() -> this.inventory_fluid[index],
                            stack -> this.inventory_fluid[index] = stack,
                            () -> maxCapacity, stack -> false, side -> false, side -> true,
                            (original, remaining) -> finishTransferExtraction(
                                    BuiltInRegistries.FLUID.getKey(original.getFluid()).toString(),
                                    index, original.getAmount(), remaining.getAmount()))
                            .forSide(null));
            extracted += handler.extract(0, resource, take, transaction);
            if (extracted >= amount) break;
        }
        return extracted;
    }

    private void finishTransferExtraction(String id, int slot, int previousAmount, int remainingAmount) {
        int extracted = previousAmount - remainingAmount;
        List<StorageStack> entries = this.storageMap.get(id);
        if (entries != null) {
            for (Iterator<StorageStack> iterator = entries.iterator(); iterator.hasNext(); ) {
                StorageStack entry = iterator.next();
                if (entry.getSlot() != slot) continue;
                if (remainingAmount == 0) {
                    iterator.remove();
                } else {
                    entry.removeCount(extracted);
                }
                break;
            }
            if (entries.isEmpty()) this.storageMap.remove(id);
        }

        if (remainingAmount == 0) {
            this.stacksForCraft.remove(slot);
            if (!this.freeSlots.contains(slot)) this.freeSlots.add(slot);
        }
        this.storage = Math.max(0, this.storage - extracted);
        markSlotDirty(slot);
    }

    @Override
    public ItemStack removeStackWithIgnoring(Item request, DataComponentMap tag, int amount) {
        int extracted = this.removeStackWithIgnoringAmount(request, tag, amount);
        if (extracted <= 0) {
            return ItemStack.EMPTY;
        }
        return buildItemStack(request, extracted, tag);
    }

    @Override
    public int removeStackWithIgnoringAmount(Item request, DataComponentMap tag, int amount) {
        if (request == null || request == Items.AIR || amount <= 0) {
            return 0;
        }

        Identifier rl = BuiltInRegistries.ITEM.getKey(request);
        List<StorageStack> list = this.storageMap.get(rl.toString());
        if (list == null || list.isEmpty()) {
            return 0;
        }

        int remaining = amount;
        int extracted = 0;

        for (Iterator<StorageStack> iterator = list.iterator(); iterator.hasNext() && remaining > 0; ) {
            StorageStack entry = iterator.next();
            if (!strictEqualComponents(entry.getTag(), tag)) {
                continue;
            }

            int physical = Math.max(0, entry.getCount());
            int reserved = Math.max(0, this.stacksForCraft.getOrDefault(entry.getSlot(), 0));
            reserved = Math.min(reserved, physical);
            int available = physical - reserved;
            int toExtract = Math.min(available, remaining);
            if (toExtract <= 0) {
                continue;
            }

            entry.addCount(-toExtract);
            this.storage = Math.max(0, this.storage - toExtract);
            this.removeItem(entry.getSlot(), toExtract);
            this.save = true;

            remaining -= toExtract;
            extracted += toExtract;

            if (entry.getCount() <= 0) {
                this.stacksForCraft.remove(entry.getSlot());
                iterator.remove();
            }
        }

        if (list.isEmpty()) {
            this.storageMap.remove(rl.toString());
        }

        return extracted;
    }

    @Override
    public int removeStackWithIgnoringAmountCrafting(Item request, DataComponentMap tag, int amount) {
        if (request == null || request == Items.AIR || amount <= 0) {
            return 0;
        }

        Identifier rl = BuiltInRegistries.ITEM.getKey(request);
        List<StorageStack> list = this.storageMap.get(rl.toString());
        if (list == null || list.isEmpty()) {
            return 0;
        }

        int remaining = amount;
        int extracted = 0;

        for (Iterator<StorageStack> iterator = list.iterator(); iterator.hasNext() && remaining > 0; ) {
            StorageStack entry = iterator.next();
            if (!equalComponents(entry.getTag(), tag)) {
                continue;
            }

            int physical = Math.max(0, entry.getCount());
            int reserved = Math.max(0, this.stacksForCraft.getOrDefault(entry.getSlot(), 0));
            int toExtract = Math.min(Math.min(physical, reserved), remaining);
            if (toExtract <= 0) {
                continue;
            }

            int leftReserved = reserved - toExtract;
            if (leftReserved <= 0) {
                this.stacksForCraft.remove(entry.getSlot());
            } else {
                this.stacksForCraft.put(entry.getSlot(), leftReserved);
            }

            entry.addCount(-toExtract);
            this.storage = Math.max(0, this.storage - toExtract);
            this.removeItem(entry.getSlot(), toExtract);
            this.save = true;

            remaining -= toExtract;
            extracted += toExtract;

            if (entry.getCount() <= 0) {
                this.stacksForCraft.remove(entry.getSlot());
                iterator.remove();
            }
        }

        if (list.isEmpty()) {
            this.storageMap.remove(rl.toString());
        }

        return extracted;
    }

    @Override
    public int removeStack(Item item, DataComponentMap requestTag, int toRemove) {
        if (item == null || item == Items.AIR || toRemove <= 0) {
            return 0;
        }

        Identifier rl = BuiltInRegistries.ITEM.getKey(item);
        List<StorageStack> list = this.storageMap.get(rl.toString());
        if (list == null || list.isEmpty()) {
            return 0;
        }

        int remaining = toRemove;
        int extracted = 0;

        for (Iterator<StorageStack> iterator = list.iterator(); iterator.hasNext() && remaining > 0; ) {
            StorageStack entry = iterator.next();
            if (!equalComponents(entry.getTag(), requestTag)) {
                continue;
            }

            int physical = Math.max(0, entry.getCount());
            int reserved = Math.max(0, this.stacksForCraft.getOrDefault(entry.getSlot(), 0));
            reserved = Math.min(reserved, physical);
            int available = physical - reserved;
            int toExtract = Math.min(available, remaining);
            if (toExtract <= 0) {
                continue;
            }

            entry.addCount(-toExtract);
            this.storage = Math.max(0, this.storage - toExtract);
            this.removeItem(entry.getSlot(), toExtract);
            this.save = true;

            remaining -= toExtract;
            extracted += toExtract;

            if (entry.getCount() <= 0) {
                this.stacksForCraft.remove(entry.getSlot());
                iterator.remove();
            }
        }

        if (list.isEmpty()) {
            this.storageMap.remove(rl.toString());
        }

        return extracted;
    }

    @Override
    public int removeStackCrafting(Item item, DataComponentMap requestTag, int toRemove) {
        return removeStackWithIgnoringAmountCrafting(item, requestTag, toRemove);
    }

    @Override
    public ItemStack removeStack(ItemStack request) {
        if (request.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int extracted = this.removeStack(request.getItem(), request.getComponents(), request.getCount());
        if (extracted <= 0) {
            return ItemStack.EMPTY;
        }

        return buildItemStack(request.getItem(), extracted, request.getComponents());
    }

    @Override
    public ItemStack removeItem(ItemStack request) {
        if (request.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int extracted = this.removeStackWithIgnoringAmount(request.getItem(), request.getComponents(), request.getCount());
        if (extracted <= 0) {
            return ItemStack.EMPTY;
        }

        return buildItemStack(request.getItem(), extracted, request.getComponents());
    }

    @Override
    public ItemStack removeItem(int index, int amount) {
        if (index < 0 || index >= this.inventory.size() || amount <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = this.inventory.get(index);
        if (ModUtils.isEmpty(stack)) {
            this.stacksForCraft.remove(index);
            return ItemStack.EMPTY;
        }

        int toRemove = Math.min(amount, stack.getCount());
        ItemStack result = stack.copy();
        result.setCount(toRemove);

        if (toRemove >= stack.getCount()) {
            this.inventory.set(index, ItemStack.EMPTY);
            this.stacksForCraft.remove(index);
            if (!this.freeSlots.contains(index)) {
                this.freeSlots.add(index);
            }
        } else {
            ItemStack left = stack.copy();
            left.shrink(toRemove);
            this.inventory.set(index, left);

            int reserved = this.stacksForCraft.getOrDefault(index, 0);
            if (reserved > left.getCount()) {
                if (left.getCount() <= 0) {
                    this.stacksForCraft.remove(index);
                } else {
                    this.stacksForCraft.put(index, left.getCount());
                }
            }
        }

        markSlotDirty(index);
        return result;
    }

    @Override
    public int getStorage() {
        return this.storage;
    }

    public int getItemsForCraft(Item stack, DataComponentMap tag) {
        Identifier rl = BuiltInRegistries.ITEM.getKey(stack);
        List<StorageStack> list = this.storageMap.get(rl.toString());
        if (list == null) {
            return 0;
        }

        int amount = 0;
        for (StorageStack entry : list) {
            if (equalComponents(entry.getTag(), tag)) {
                amount += this.stacksForCraft.getOrDefault(entry.getSlot(), 0);
            }
        }
        return amount;
    }

    @Override
    public int getItemsForCraft(DataComponentMap tag, List<StorageStack> list) {
        int amount = 0;
        for (StorageStack entry : list) {
            if (equalComponents(entry.getTag(), tag)) {
                amount += this.stacksForCraft.getOrDefault(entry.getSlot(), 0);
            }
        }
        return amount;
    }

    @Override
    public Map<Integer, Integer> getStacksForCraft() {
        return this.stacksForCraft;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= this.inventorySize) {
            return;
        }

        ItemStack previous = this.inventory.get(slot);
        boolean incomingEmpty = stack == null || ModUtils.isEmpty(stack);
        boolean sameStoredStack = !incomingEmpty
                && !ModUtils.isEmpty(previous)
                && previous.is(stack.getItem())
                && equalComponents(previous.getComponents(), stack.getComponents());

        if (incomingEmpty) {
            this.inventory.set(slot, ItemStack.EMPTY);
            this.stacksForCraft.remove(slot);
            if (!this.freeSlots.contains(slot)) {
                this.freeSlots.add(slot);
            }
        } else {
            ItemStack value = stack;
            if (ModUtils.getSize(value) > this.getInventoryStackLimit()) {
                value = ModUtils.setSize(value, this.getInventoryStackLimit());
            }
            this.inventory.set(slot, value);
            this.freeSlots.remove(slot);

            if (!sameStoredStack) {
                this.stacksForCraft.remove(slot);
            } else {
                int reserved = this.stacksForCraft.getOrDefault(slot, 0);
                int normalized = Math.max(0, Math.min(reserved, value.getCount()));
                if (normalized == 0) {
                    this.stacksForCraft.remove(slot);
                } else if (normalized != reserved) {
                    this.stacksForCraft.put(slot, normalized);
                }
            }
        }

        markSlotDirty(slot);
    }

    @Override
    public void save() {

        if (this.cleared) {
            return;
        }

        this.inventory = makeMutableInventory(this.inventory, this.inventorySize);
        this.containerItem = this.containerItem.updateItems(containerStack, this.inventory);

        List<FluidStack> fluids = new ArrayList<>(this.inventorySize);
        for (int i = 0; i < this.inventorySize; i++) {
            FluidStack fluid = this.inventory_fluid[i];
            fluids.add(fluid == null ? FluidStack.EMPTY : fluid.copy());
        }

        List<Integer> craft = new ArrayList<>(this.inventorySize);
        for (int i = 0; i < this.inventorySize; i++) {
            craft.add(this.stacksForCraft.getOrDefault(i, 0));
        }

        this.storageCellData = this.storageCellData.updateAll(this.containerStack, this.storage, fluids, craft);

        this.dirtyContentSlots.clear();
        this.save = false;
    }

    public ItemStack get(int index) {
        return this.inventory.get(index);
    }

    public FluidStack getFluid(int index) {
        return this.inventory_fluid[index];
    }

    @Override
    public boolean isItemValidForSlot(int i, ItemStack itemstack) {
        return true;
    }

    public ContainerMenuAgriculturalAnalyzer getGuiContainer(Player player) {
        return null;
    }

    public CustomWorldContainer.MenuScreen getGui(Player player, ContainerMenuBase<?> isAdmin) {
        return null;
    }

    @Override
    public void addInventorySlot(final Inventory var1) {
    }

    @Nonnull
    public String getName() {
        return "toolbox";
    }

    @Override
    public int getInventoryStackLimit() {
        return Integer.MAX_VALUE;
    }
}
