package com.denfop.inventory;

import com.denfop.IUItem;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.upgrades.IUpgradableBlock;
import com.denfop.api.upgrades.IUpgradeItem;
import com.denfop.api.widget.EnumTypeSlot;
import com.denfop.api.widget.ITypeSlot;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blockentity.base.FakePlayerSpawner;
import com.denfop.componets.AbstractComponent;
import com.denfop.componets.Fluids;
import com.denfop.componets.Redstone;
import com.denfop.items.IItemStackInventory;
import com.denfop.items.ItemStackUpgradeModules;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.stream.Collectors;

public class InventoryUpgrade extends Inventory implements ITypeSlot {
    private final BlockEntityInventory tile;
    private final Direction[] enumFacings = Direction.values();
    public boolean isUpdate = false;
    public int extraProcessTime;
    public double processTimeMultiplier;
    public double extraEnergyDemand;
    public double energyDemandMultiplier;
    public double extraEnergyStorage;

    public double operationsPerTick = 1;
    public double operationLength = 1;
    public double energyConsume;
    public double energyStorageMultiplier;
    public int extraTier;
    public int tick = 0;
    public boolean update = false;
    FakePlayerSpawner player;
    private Direction[] facings;
    private List<List<ItemStack>> whiteList;
    private List<List<Fluid>> whiteList1;

    public InventoryUpgrade(
            BlockEntityInventory base,
            int count
    ) {
        super(base, TypeItemSlot.INPUT, count);
        this.resetRates();
        this.facings = new Direction[count];
        this.whiteList = new ArrayList<>(Collections.nCopies(count, Collections.emptyList()));
        this.whiteList1 = new ArrayList<>(Collections.nCopies(count, Collections.emptyList()));

        this.tile = base;
    }

    private static int applyModifier(int base, int extra) {
        double ret = (double) Math.round(((double) base + (double) extra));
        return ret > 2.147483647E9D ? 2147483647 : (int) ret;
    }

    private static double applyModifier(double base, double extra, double multiplier) {
        return (double) Math.round((base + extra) * multiplier);
    }

    public static Direction getDirection(ItemStack stack) {
        int rawDir = ModUtils.nbt(stack).getByte("dir");
        return rawDir >= 1 && rawDir <= 6 ? Direction.values()[rawDir - 1] : null;
    }

    @Override
    public EnumTypeSlot getTypeSlot(int slotid) {
        return EnumTypeSlot.UPGRADE;
    }

    public boolean canPlaceItem(final int index, ItemStack stack) {
        return stack != null && !stack.isEmpty() && index >= 0 && index < size()
                && this.base instanceof IUpgradableBlock block
                && stack.getItem() instanceof IUpgradeItem item
                && item.isSuitableFor(stack, block.getAllPossibleUpgradableProperties());
    }

    public boolean addAll(List<ItemStack> stacks) {
        return this.add(stacks, false);
    }

    public boolean add(ItemStack stack) {
        if (stack == null) {
            throw new NullPointerException("null ItemStack");
        } else {
            return this.add(Collections.singletonList(stack), false);
        }
    }

    public boolean canAdd(List<ItemStack> stacks) {
        return this.add(stacks, true);
    }

    public boolean canAdd(ItemStack stack) {
        if (stack == null) {
            throw new NullPointerException("null ItemStack");
        } else {
            return this.add(Collections.singletonList(stack), true);
        }
    }

    @Override
    public boolean add(List<ItemStack> stacks, boolean simulate) {
        if (stacks == null)
            return false;
        List<ItemStack> planned = new ArrayList<>();
        for (int i = 0; i < size(); i++)
            planned.add(get(i).copy());
        for (ItemStack incoming : stacks) {
            if (incoming == null || incoming.isEmpty())
                continue;
            int remaining = incoming.getCount();
            for (int i = 0; i < size() && remaining > 0; i++) {
                if (!canPlaceItem(i, incoming))
                    continue;
                ItemStack current = planned.get(i);
                if (!current.isEmpty() && !ItemStack.isSameItemSameTags(current, incoming))
                    continue;
                int accepted = Math.min(remaining, Math.max(0, Math.min(getStackSizeLimit(), incoming.getMaxStackSize())
                        - current.getCount()));
                if (accepted == 0)
                    continue;
                ItemStack result = incoming.copy();
                result.setCount(current.getCount() + accepted);
                planned.set(i, result);
                remaining -= accepted;
            }
            if (remaining > 0)
                return false;
        }
        if (!simulate) {
            for (int i = 0; i < size(); i++)
                contents.set(i, planned.get(i));
            setChanged();
        }
        return true;
    }

    public void setChanged() {
        this.resetRates();

        Map<Double, Integer> processFactors = new TreeMap<>();
        Map<Double, Integer> energyFactors = new TreeMap<>();

        for (int i = 0; i < this.size(); ++i) {
            ItemStack stack = this.get(i);
            if (canPlaceItem(i, stack) && stack.getItem() instanceof IUpgradeItem upgrade) {
                int size = ModUtils.getSize(stack);
                if (upgrade.getProcessTimeMultiplier(stack) < 1) {
                    this.extraProcessTime += size;
                }
                processFactors.merge(upgrade.getProcessTimeMultiplier(stack), size, Integer::sum);
                if (upgrade.getProcessTimeMultiplier(stack) < 1) {
                    this.extraEnergyDemand += size;
                }
                energyFactors.merge(upgrade.getEnergyDemandMultiplier(stack), size, Integer::sum);
                this.extraEnergyStorage += upgrade.getExtraEnergyStorage(stack) * size;
                this.energyStorageMultiplier *= Math.pow(1, size);
                this.extraTier += upgrade.getExtraTier(stack) * size;
            }
        }

        for (var entry : processFactors.entrySet())
            this.processTimeMultiplier *= Math.pow(entry.getKey(), entry.getValue());
        for (var entry : energyFactors.entrySet())
            this.energyDemandMultiplier *= Math.pow(entry.getKey(), entry.getValue());

        for (final AbstractComponent component : ((BlockEntityInventory) this.base).getComps()) {
            if (component instanceof Redstone) {
                Redstone rs = (Redstone) component;
                rs.update();
            }
        }
        if (this.tile.getWorld() instanceof ServerLevel) {
            if (player == null)
                this.player = FakePlayerSpawner.playerSpawner == null ? new FakePlayerSpawner(tile.getWorld())
                        : FakePlayerSpawner.playerSpawner;
            for (int i = 0; i < this.size(); ++i) {
                ItemStack stack = this.get(i);
                if (!canPlaceItem(i, stack))
                    continue;
                if (stack.is(IUItem.ejectorUpgrade.getItem())) {
                    this.facings[i] = getDirection(stack);
                    IItemStackInventory inventory = (IItemStackInventory) stack.getItem();
                    List<ItemStack> stacks =
                            Arrays.asList(((ItemStackUpgradeModules)(inventory.getInventory(player, stack))).getInventory());
                    stacks = stacks.stream()
                            .filter(stack1 -> !stack1.isEmpty())
                            .collect(Collectors.toList());
                    this.whiteList.set(i, stacks);
                } else if (stack.is(IUItem.fluidEjectorUpgrade.getItem())) {
                    this.facings[i] = getDirection(stack);
                    IItemStackInventory inventory = (IItemStackInventory) stack.getItem();
                    List<FluidStack> fluidStacks = ((ItemStackUpgradeModules) inventory.getInventory(player,
                            stack)).fluidStackList;
                    List<Fluid> fluidStacks1 = new ArrayList<>();

                    for (FluidStack stacks : fluidStacks) {
                        if (stacks != null && !stacks.isEmpty()) {
                            fluidStacks1.add(stacks.getFluid());
                        }
                    }
                    this.whiteList1.set(i, fluidStacks1);
                } else if (stack.is(IUItem.pullingUpgrade.getItem())) {
                    this.facings[i] = getDirection(stack);
                    IItemStackInventory inventory = (IItemStackInventory) stack.getItem();
                    List<ItemStack> stacks =
                            Arrays.asList(((ItemStackUpgradeModules)(inventory.getInventory(player, stack))).getInventory());
                    stacks = stacks.stream()
                            .filter(stack1 -> !stack1.isEmpty())
                            .collect(Collectors.toList());
                    this.whiteList.set(i, stacks);
                } else if (stack.is(IUItem.fluidpullingUpgrade.getItem())) {
                    this.facings[i] = getDirection(stack);
                    IItemStackInventory inventory = (IItemStackInventory) stack.getItem();
                    List<FluidStack> fluidStacks = ((ItemStackUpgradeModules) inventory.getInventory(player,
                            stack)).fluidStackList;
                    List<Fluid> fluidStacks1 = new ArrayList<>();

                    for (FluidStack stacks : fluidStacks) {
                        if (stacks != null && !stacks.isEmpty()) {
                            fluidStacks1.add(stacks.getFluid());
                        }
                    }
                    this.whiteList1.set(i, fluidStacks1);
                }
            }
        }
    }

    private void resetRates() {
        this.operationsPerTick = 1;
        this.extraProcessTime = 0;
        this.processTimeMultiplier = 1.0D;
        this.extraEnergyDemand = 0;
        this.energyDemandMultiplier = 1.0D;
        this.extraEnergyStorage = 0;
        this.energyStorageMultiplier = 1.0D;
        this.extraTier = 0;
        this.facings = new Direction[this.size()];
        if (this.whiteList != null)
            Collections.fill(this.whiteList, Collections.emptyList());
        if (this.whiteList1 != null)
            Collections.fill(this.whiteList1, Collections.emptyList());
    }

    public int getOperationsPerTick1(int defaultOperationLength) {
        return getOperationsPerTick(defaultOperationLength);
    }

    public int getOperationLength1(int defaultOperationLength) {
        return getOperationLength(defaultOperationLength);
    }

    public int getOperationsPerTick(int defaultOperationLength) {
        this.operationsPerTick = defaultOperationLength == 0 ? 64 :
                this.getOpsPerTick(this.getStackOpLen(defaultOperationLength));

        return (int) this.operationsPerTick;
    }

    public int getOperationLength(int defaultOperationLength) {
        int ops = getOperationsPerTick(defaultOperationLength);
        this.operationLength = defaultOperationLength == 0 ? 1 : Math.max(1,(int) Math.min(Integer.MAX_VALUE,
                Math.round(getStackOpLen(defaultOperationLength) * ops / 64.0D)));
        return (int) this.operationLength;
    }

    private double getStackOpLen(int defaultOperationLength) {
        return ((double) defaultOperationLength + (double) this.extraProcessTime) * 64.0D * this.processTimeMultiplier;
    }

    private int getOpsPerTick(double stackOpLen) {
        return Math.max(1,(int) Math.min(Math.ceil(64.0D / stackOpLen), Integer.MAX_VALUE));
    }

    public double getEnergyDemand(int defaultEnergyDemand) {
        return applyModifier(defaultEnergyDemand, this.extraEnergyDemand, this.energyDemandMultiplier * Math.max(1,
                this.operationsPerTick));
    }

    public double getEnergyDemand(double defaultEnergyDemand) {
        this.energyConsume = applyModifier(defaultEnergyDemand, this.extraEnergyDemand, this.energyDemandMultiplier * Math
                .max(1, this.operationsPerTick));

        return this.energyConsume;
    }

    public double getEnergyDemand1(double defaultEnergyDemand) {
        return getEnergyDemand(defaultEnergyDemand);
    }

    public double getEnergyStorage(int defaultEnergyStorage) {
        return applyModifier(defaultEnergyStorage, this.extraEnergyStorage, this.energyStorageMultiplier);
    }

    public double getEnergyStorage(double defaultEnergyStorage) {
        return applyModifier(defaultEnergyStorage, this.extraEnergyStorage, this.energyStorageMultiplier);
    }

    public int getTier(int defaultTier) {
        return applyModifier(defaultTier, this.extraTier);
    }

    public boolean tickNoMark() {
        if (tile.getLevel() == null || tile.getLevel().isClientSide)
            return false;
        tick = (tick + 1) % 20;
        boolean active = false;
        for (int i = 0; i < size(); i++) {
            ItemStack stack = get(i);
            if (stack.isEmpty() || !canPlaceItem(i, stack))
                continue;
            active = true;
            if (tick % 2 != 0)
                continue;
            if (stack.is(IUItem.ejectorUpgrade.getItem()))
                tick(i);
            else if (stack.is(IUItem.pullingUpgrade.getItem()))
                tickPullIn(i);
            else if (stack.is(IUItem.fluidEjectorUpgrade.getItem()))
                tick_fluid(i);
            else if (stack.is(IUItem.fluidpullingUpgrade.getItem()))
                tickPullIn_fluid(i);
        }
        boolean changed = this.update != active;
        this.update = active;
        return active || changed;
    }

    private void tickPullIn_fluid(int i) {
        transferFluids(i, true);
    }

    public IItemHandler getItemHandler(@Nullable BlockEntity tile, Direction side) {
        if (tile == null) {
            return null;
        }

        IItemHandler handler = tile.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);

        if (handler == null) {
            if (side != null && tile instanceof WorldlyContainer) {
                handler = new SidedInvWrapper((WorldlyContainer) tile, side);
            } else if (tile instanceof Container) {
                handler = new InvWrapper((Container) tile);
            }
        }

        return handler;
    }

    public IFluidHandler getFluidHandler(@Nullable BlockEntity tile, Direction side) {
        if (tile == null) {
            return null;
        }

        return tile.getCapability(
                ForgeCapabilities.FLUID_HANDLER,
                side
        ).orElse(null);
    }

    public boolean canItemStacksStack(@Nonnull ItemStack a, @Nonnull ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && ItemStack.isSameItemSameTags(a, b);
    }

    private void tickPullIn(int i) {
        transferItems(i, true);
    }

    private void tick(final int i) {
        transferItems(i, false);
    }

    private void tick_fluid(final int i) {
        transferFluids(i, false);
    }

    @Nonnull
    public ItemStack insertItem1(HandlerInventory dest, @Nonnull ItemStack stack, boolean simulate, int slot) {
        if (dest == null || dest.getHandler() == null)
            return stack;
        ItemStack remaining = stack.copy();
        IItemHandler handler = dest.getHandler();
        for (int j = 0; j < Math.min(slot, handler.getSlots()) && !remaining.isEmpty(); j++)
            remaining = handler.insertItem(j, remaining, simulate);
        return remaining;
    }

    @Nonnull
    public ItemStack insertItem2(HandlerInventory dest1, int slot, @Nonnull ItemStack stack, boolean simulate) {
        if (dest1 == null || dest1.getHandler() == null || stack.isEmpty())
            return stack;
        return dest1.getHandler().insertItem(slot, stack.copy(), simulate);
    }

    private static boolean matches(List<ItemStack> filter, ItemStack stack) {
        return filter.isEmpty() || filter.stream().anyMatch(entry -> entry.getItem() == stack.getItem());
    }

    private static ItemStack count(ItemStack stack, int amount) {
        if (amount <= 0 || stack.isEmpty())
            return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        copy.setCount(amount);
        return copy;
    }

    private static ItemStack insertHandler(IItemHandler handler, ItemStack stack, boolean simulate) {
        ItemStack remaining = stack.copy();
        if (handler == null)
            return remaining;
        for (int j = 0; j < handler.getSlots() && !remaining.isEmpty(); j++) {
            remaining = handler.insertItem(j, remaining, simulate);
        }
        return remaining;
    }

    private static Inventory inventoryAt(BlockEntityInventory block, int index) {
        var location = block.locateInfoInvSlot(index);
        return location == null ? null : block.getInventories().get(location.getA());
    }

    private static ItemStack insertLocal(BlockEntityInventory block, Direction side, ItemStack stack, boolean simulate) {
        ItemStack remaining = stack.copy();
        int[] exposed = block.getSlotsForFace(side);
        for (int index : exposed) {
            if (remaining.isEmpty())
                break;
            Inventory inv = inventoryAt(block, index);
            if (inv == null || inv instanceof InventoryUpgrade || !inv.canInput()
                    || !block.canPlaceItemThroughFace(index, remaining, side))
                continue;
            int j = block.locateInfoInvSlot(index).getB();
            if (!inv.canPlaceItem(j, remaining))
                continue;
            ItemStack old = inv.get(j);
            if (!old.isEmpty() && !ItemStack.isSameItemSameTags(old, remaining))
                continue;
            int space = Math.max(0, Math.min(inv.getStackSizeLimit(), remaining.getMaxStackSize()) - old.getCount());
            int accepted = Math.min(space, remaining.getCount());
            if (accepted <= 0)
                continue;
            if (!simulate) {
                int before = old.getCount();
                inv.set(j, count(remaining, before + accepted));
                ItemStack after = inv.get(j);
                accepted = !after.isEmpty() && ItemStack.isSameItemSameTags(after, remaining)
                        ? Math.max(0, Math.min(accepted, after.getCount() - before)) : 0;
            }
            remaining.shrink(accepted);
        }
        if (!simulate && remaining.getCount() != stack.getCount())
            block.markUpgradeTransferChanged();
        return remaining;
    }

    private static void moveLocalOutput(BlockEntityInventory source, Direction sourceSide,
            BlockEntityInventory destination, Direction destSide,
            IItemHandler external, List<ItemStack> filter, boolean productionOnly) {
        boolean changed = false;
        for (int index : source.getSlotsForFace(sourceSide)) {
            Inventory inv = inventoryAt(source, index);
            if (inv == null || !inv.canOutput() || (productionOnly && !(inv instanceof InventoryOutput)))
                continue;
            int j = source.locateInfoInvSlot(index).getB();
            ItemStack offered = inv.get(j).copy();
            if (offered.isEmpty() || !matches(filter, offered) || !source.canTakeItemThroughFace(index, offered,
                    sourceSide))
                continue;
            ItemStack remainder = destination != null ? insertLocal(destination, destSide, offered, false)
                    : insertHandler(external, offered, false);
            int moved = Math.max(0, offered.getCount() - remainder.getCount());
            if (moved > 0) {
                inv.set(j, count(offered, offered.getCount() - moved));
                changed = true;
            }
        }
        if (changed)
            source.markUpgradeTransferChanged();
    }

    private void transferItems(int i, boolean pull) {
        List<ItemStack> filter = whiteList.get(i);
        Direction selected = facings[i];
        for (Direction side : enumFacings) {
            if (selected != null && selected != side)
                continue;
            BlockPos pos = tile.getBlockPos().relative(side);
            if (!tile.getLevel().hasChunkAt(pos))
                continue;
            BlockEntity neighbour = tile.getLevel().getBlockEntity(pos);
            if (neighbour == tile || (neighbour != null && neighbour.isRemoved()))
                continue;
            if (neighbour instanceof BlockEntityInventory internal) {
                if (pull)
                    moveLocalOutput(internal, side.getOpposite(), tile, side, null, filter, false);
                else
                    moveLocalOutput(tile, side, internal, side.getOpposite(), null, filter, true);
                continue;
            }
            IItemHandler handler = getItemHandler(neighbour, side.getOpposite());
            if (handler == null)
                continue;
            if (!pull) {
                moveLocalOutput(tile, side, null, side.getOpposite(), handler, filter, true);
                continue;
            }
            for (int j = 0; j < handler.getSlots(); j++) {
                ItemStack available = handler.extractItem(j, 64, true);
                if (available.isEmpty() || !matches(filter, available))
                    continue;
                int accepted = available.getCount() - insertLocal(tile, side, available, true).getCount();
                if (accepted <= 0)
                    continue;
                ItemStack extracted = handler.extractItem(j, accepted, false);
                if (extracted.isEmpty())
                    continue;
                ItemStack remaining = matches(filter, extracted) ? insertLocal(tile, side, extracted, false)
                        : extracted;
                if (!remaining.isEmpty()) {
                    remaining = handler.insertItem(j, remaining, false);
                    remaining = insertHandler(handler, remaining, false);

                    if (!remaining.isEmpty())
                        net.minecraft.world.Containers.dropItemStack(tile.getLevel(), pos.getX() + 0.5, pos.getY()
                                + 0.5, pos.getZ() + 0.5, remaining);
                }
            }
        }
    }

    private static boolean sameFluid(FluidStack a, FluidStack b) {
        return a.isFluidEqual(b);
    }

    private void transferFluids(int i, boolean pull) {
        Fluids fluids = tile.getComp(Fluids.class);
        if (fluids == null)
            return;
        Direction selected = facings[i];
        List<Fluid> filter = whiteList1.get(i);
        boolean changed = false;
        for (Direction side : enumFacings) {
            if (selected != null && selected != side)
                continue;
            BlockPos pos = tile.getBlockPos().relative(side);
            if (!tile.getLevel().hasChunkAt(pos))
                continue;
            BlockEntity neighbour = tile.getLevel().getBlockEntity(pos);
            if (neighbour == tile || (neighbour != null && neighbour.isRemoved()))
                continue;
            IFluidHandler handler = getFluidHandler(neighbour, side.getOpposite());
            if (handler == null)
                continue;
            for (Fluids.InternalFluidTank tank : fluids.getAllTanks()) {
                if (!pull) {
                    if (!tank.canDrain(side) || tank.getFluidAmount() <= 0)
                        continue;
                    FluidStack offered = tank.getFluid().copy();
                    if (!filter.isEmpty() && !filter.contains(offered.getFluid()))
                        continue;
                    int accepted = Math.min(offered.getAmount(), handler.fill(offered.copy(), IFluidHandler.FluidAction
                            .SIMULATE));
                    if (accepted <= 0)
                        continue;
                    offered.setAmount(accepted);
                    int moved = Math.min(accepted, handler.fill(offered.copy(), IFluidHandler.FluidAction.EXECUTE));
                    if (moved > 0) {
                        tank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
                        tank.modeFluid = 1;
                        changed = true;
                    }
                    continue;
                }
                if (!tank.canFill(side) || tank.getFluidAmount() >= tank.getCapacity())
                    continue;
                for (int j = 0; j < handler.getTanks(); j++) {
                    FluidStack available = handler.getFluidInTank(j).copy();
                    if (available.isEmpty() || (!filter.isEmpty() && !filter.contains(available.getFluid())))
                        continue;
                    FluidStack simulated = handler.drain(available.copy(), IFluidHandler.FluidAction.SIMULATE);
                    if (simulated.isEmpty() || !sameFluid(available, simulated))
                        continue;
                    int accepted = Math.min(simulated.getAmount(), tank.fill(simulated.copy(), IFluidHandler.FluidAction
                            .SIMULATE));
                    if (accepted <= 0)
                        continue;
                    simulated.setAmount(accepted);
                    FluidStack extracted = handler.drain(simulated.copy(), IFluidHandler.FluidAction.EXECUTE);
                    if (extracted.isEmpty())
                        continue;
                    int moved = sameFluid(extracted, simulated) ? tank.fill(extracted.copy(), IFluidHandler.FluidAction
                            .EXECUTE) : 0;
                    if (moved > 0) {
                        tank.modeFluid = 1;
                        changed = true;
                    }
                    if (moved < extracted.getAmount()) {
                        FluidStack refund = extracted.copy();
                        refund.setAmount(extracted.getAmount() - moved);
                        int restored = handler.fill(refund.copy(), IFluidHandler.FluidAction.EXECUTE);
                        if (restored < refund.getAmount())
                            com.denfop.IUCore.LOGGER.warn("Fluid upgrade: external handler refused refund of {} mB at {}",
                                    refund.getAmount() - restored, pos);
                    }
                }
            }
        }
        if (changed)
            tile.markUpgradeTransferChanged();
    }

    public double getEnergyStorage(int defaultEnergyStorage, int defaultOperationLength, int defaultEnergyDemand) {
        int opLen = this.getOperationLength(defaultOperationLength);
        double energyDemand = this.getEnergyDemand(defaultEnergyDemand);
        return applyModifier(
                defaultEnergyStorage,
                this.extraEnergyStorage + opLen * energyDemand,
                this.energyStorageMultiplier
        );
    }
}
