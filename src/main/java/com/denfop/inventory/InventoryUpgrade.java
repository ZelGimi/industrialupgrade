package com.denfop.inventory;

import com.denfop.IUItem;
import com.denfop.api.upgrades.IUpgradableBlock;
import com.denfop.api.upgrades.IUpgradeItem;
import com.denfop.api.widget.EnumTypeSlot;
import com.denfop.api.widget.ITypeSlot;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.componets.AbstractComponent;
import com.denfop.componets.Fluids;
import com.denfop.componets.Redstone;
import com.denfop.datacomponent.ContainerAdditionalItem;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.items.ItemStackUpgradeModules;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class InventoryUpgrade extends Inventory implements ITypeSlot {

    private final BlockEntityInventory tile;
    private final Direction[] enumFacings = Direction.values();
    private final Fluids fluids;
    public boolean isUpdate = false;
    public int extraProcessTime;
    public double processTimeMultiplier;
    public double extraEnergyDemand;
    public double energyDemandMultiplier;
    public double extraEnergyStorage;

    public double operationsPerTick;
    public double operationLength;
    public double energyConsume;
    public double energyStorageMultiplier;
    public int extraTier;
    public int tick = 0;
    public boolean update = false;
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

        fluids = base.getComp(Fluids.class);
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
        int rawDir = stack.getOrDefault(DataComponentsInit.DIRECTION, (byte) 0);
        return rawDir >= 1 && rawDir <= 6 ? Direction.values()[rawDir - 1] : null;
    }

    @Override
    public EnumTypeSlot getTypeSlot(int slotid) {


        return EnumTypeSlot.UPGRADE;

    }

    public boolean canPlaceItem(final int index, ItemStack stack) {
        Item rawItem = stack.getItem();
        if (!(rawItem instanceof IUpgradeItem)) {
            return false;
        } else {
            IUpgradeItem item = (IUpgradeItem) rawItem;
            return item.isSuitableFor(stack, ((IUpgradableBlock) this.base).getAllPossibleUpgradableProperties());
        }
    }

    public boolean add(List<ItemStack> stacks) {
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
        boolean can = true;
        for (ItemStack stack : stacks) {
            can = can && this.canAdd(stack);
        }
        return can;
    }

    public boolean canAdd(ItemStack stack) {
        if (stack == null) {
            throw new NullPointerException("null ItemStack");
        } else {
            return this.add(Collections.singletonList(stack), true);
        }
    }

    public void setChanged() {
        this.resetRates();

        for (int i = 0; i < this.size(); ++i) {
            ItemStack stack = this.get(i);
            if (!ModUtils.isEmpty(stack)) {
                IUpgradeItem upgrade = (IUpgradeItem) stack.getItem();
                int size = ModUtils.getSize(stack);
                if (upgrade.getProcessTimeMultiplier(stack) < 1) {
                    this.extraProcessTime += size;
                } else {
                    extraProcessTime = 0;
                }
                this.processTimeMultiplier *= Math.pow(upgrade.getProcessTimeMultiplier(stack), size);
                if (upgrade.getProcessTimeMultiplier(stack) < 1) {
                    this.extraEnergyDemand += size;
                } else {
                    extraEnergyDemand = 0;
                }
                this.energyDemandMultiplier *= Math.pow(upgrade.getEnergyDemandMultiplier(stack), size) * operationsPerTick;
                this.extraEnergyStorage += upgrade.getExtraEnergyStorage(stack) * size;
                this.energyStorageMultiplier *= Math.pow(1, size);
                this.extraTier += upgrade.getExtraTier(stack) * size;
            }

        }

        for (final AbstractComponent component : ((BlockEntityInventory) this.base).getComps()) {
            if (component instanceof Redstone) {
                Redstone rs = (Redstone) component;
                rs.update();
            }
        }
        if (this.tile.getWorld() instanceof ServerLevel) {
            for (int i = 0; i < this.size(); ++i) {
                ItemStack stack = this.get(i);
                if (stack.is(IUItem.ejectorUpgrade.getItem())) {
                    this.facings[i] = getDirection(stack);
                    List<ItemStack> stacks = stack.getOrDefault(DataComponentsInit.CONTAINER_ADDITIONAL, ContainerAdditionalItem.EMPTY).listItem();
                    stacks = stacks.stream()
                            .filter(stack1 -> !stack1.isEmpty())
                            .collect(Collectors.toList());
                    this.whiteList.set(i, stacks);
                } else if (stack.is(IUItem.fluidEjectorUpgrade.getItem())) {
                    this.facings[i] = getDirection(stack);
                    List<Fluid> fluidFilters = new ArrayList<>();
                    for (ItemStack filter : stack.getOrDefault(DataComponentsInit.CONTAINER_ADDITIONAL, ContainerAdditionalItem.EMPTY).listItem()) {
                        FluidStack fluid = ItemStackUpgradeModules.readFluidFilter(filter);
                        if (!fluid.isEmpty()) fluidFilters.add(fluid.getFluid());
                    }
                    this.whiteList1.set(i, fluidFilters);
                } else if (stack.is(IUItem.pullingUpgrade.getItem())) {
                    this.facings[i] = getDirection(stack);
                    List<ItemStack> stacks = stack.getOrDefault(DataComponentsInit.CONTAINER_ADDITIONAL, ContainerAdditionalItem.EMPTY).listItem();
                    stacks = stacks.stream()
                            .filter(stack1 -> !stack1.isEmpty())
                            .collect(Collectors.toList());
                    this.whiteList.set(i, stacks);
                } else if (stack.is(IUItem.fluidpullingUpgrade.getItem())) {
                    this.facings[i] = getDirection(stack);
                    List<Fluid> fluidFilters = new ArrayList<>();
                    for (ItemStack filter : stack.getOrDefault(DataComponentsInit.CONTAINER_ADDITIONAL, ContainerAdditionalItem.EMPTY).listItem()) {
                        FluidStack fluid = ItemStackUpgradeModules.readFluidFilter(filter);
                        if (!fluid.isEmpty()) fluidFilters.add(fluid.getFluid());
                    }
                    this.whiteList1.set(i, fluidFilters);
                }
            }
        }
    }

    private void resetRates() {
        this.extraProcessTime = 0;
        this.processTimeMultiplier = 1.0D;
        this.extraEnergyDemand = 0;
        this.energyDemandMultiplier = 1.0D;
        this.extraEnergyStorage = 0;
        this.energyStorageMultiplier = 1.0D;
        this.extraTier = 0;
        this.facings = new Direction[this.size()];
    }

    public int getOperationsPerTick1(int defaultOperationLength) {
        if (this.isUpdate) {
            this.operationsPerTick = defaultOperationLength == 0 ? 64 :
                    this.getOpsPerTick(this.getStackOpLen(defaultOperationLength));

        }
        return (int) this.operationsPerTick;
    }

    public int getOperationLength1(int defaultOperationLength) {
        if (this.isUpdate) {
            if (defaultOperationLength == 0) {
                this.operationLength = 1;
            } else {
                double stackOpLen = this.getStackOpLen(defaultOperationLength);
                int opsPerTick = this.getOpsPerTick(stackOpLen);
                this.operationLength = Math.max(1, (int) Math.round(stackOpLen * (double) opsPerTick / 64.0D));
            }
        }
        return (int) this.operationLength;
    }

    public int getOperationsPerTick(int defaultOperationLength) {
        this.operationsPerTick = defaultOperationLength == 0 ? 64 :
                this.getOpsPerTick(this.getStackOpLen(defaultOperationLength));

        return (int) this.operationsPerTick;
    }

    public int getOperationLength(int defaultOperationLength) {
        if (defaultOperationLength == 0) {
            this.operationLength = 1;
        } else {
            double stackOpLen = this.getStackOpLen(defaultOperationLength);
            int opsPerTick = this.getOpsPerTick(stackOpLen);
            this.operationLength = Math.max(1, (int) Math.round(stackOpLen * (double) opsPerTick / 64.0D));
        }

        return (int) this.operationLength;
    }

    private double getStackOpLen(int defaultOperationLength) {
        return ((double) defaultOperationLength + (double) this.extraProcessTime) * 64.0D * this.processTimeMultiplier;
    }

    private int getOpsPerTick(double stackOpLen) {
        return (int) Math.min(Math.ceil(64.0D / stackOpLen), 2.147483647E9D);
    }

    public double getEnergyDemand(int defaultEnergyDemand) {
        return applyModifier(defaultEnergyDemand, this.extraEnergyDemand, this.energyDemandMultiplier);
    }

    public double getEnergyDemand(double defaultEnergyDemand) {
        this.energyConsume = applyModifier(defaultEnergyDemand, this.extraEnergyDemand, this.energyDemandMultiplier);

        return this.energyConsume;
    }

    public double getEnergyDemand1(double defaultEnergyDemand) {
        if (this.isUpdate) {
            this.energyConsume = applyModifier(defaultEnergyDemand, this.extraEnergyDemand, this.energyDemandMultiplier);
        }
        return this.energyConsume;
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
        boolean ret = false;
        this.tick++;
        if (this.tick % 20 == 0) {
            this.tick = 0;
        }
        boolean update = false;
        for (int i = 0; i < this.size(); ++i) {
            ItemStack stack = this.get(i);
            if (!ModUtils.isEmpty(stack) && stack.getItem() instanceof IUpgradeItem) {
                update = true;
                if (this.tick % 2 == 0 && stack.is(IUItem.ejectorUpgrade.getItem())) {
                    this.transferItems(i, false);
                } else if (this.tick % 2 == 0 && stack.is(IUItem.fluidEjectorUpgrade.getItem())) {
                    this.transferFluid(i, false);
                } else if (this.tick % 2 == 0 && stack.is(IUItem.pullingUpgrade.getItem())) {
                    this.transferItems(i, true);
                } else if (this.tick % 2 == 0 && stack.is(IUItem.fluidpullingUpgrade.getItem())) {
                    this.transferFluid(i, true);
                }
                ret = true;
            }
        }
        if (this.update != update) {
            this.update = update;
            return true;
        }
        return ret;
    }

    private void transferFluid(int slot, boolean pull) {
        if (this.fluids == null || !(this.tile.getLevel() instanceof ServerLevel level)) return;

        Direction configured = this.facings[slot];
        List<Fluid> filter = this.whiteList1.get(slot);
        for (Direction side : enumFacings) {
            if (configured != null && configured != side) continue;
            BlockPos neighbor = this.tile.getBlockPos().relative(side);


            if (!level.hasChunkAt(neighbor)) continue;
            ResourceHandler<FluidResource> remote = level.getCapability(
                    Capabilities.Fluid.BLOCK, neighbor, side.getOpposite());
            if (remote == null) continue;

            ResourceHandler<FluidResource> local = this.fluids.getFluidTransferHandler(side);
            ResourceHandlerUtil.move(pull ? remote : local, pull ? local : remote,
                    resource -> filter.isEmpty() || filter.contains(resource.getFluid()),
                    Integer.MAX_VALUE, null);
        }
    }

    private void transferItems(int slot, boolean pull) {
        if (!(this.tile.getLevel() instanceof ServerLevel level)) return;

        Direction configured = this.facings[slot];
        List<ItemStack> filter = this.whiteList.get(slot);
        Predicate<ItemResource> allowed = resource ->
                filter.isEmpty() || filter.stream().anyMatch(stack -> resource.is(stack.getItem()));

        for (Direction side : enumFacings) {
            if (configured != null && configured != side) continue;
            BlockPos neighbor = this.tile.getBlockPos().relative(side);
            if (!level.hasChunkAt(neighbor)) continue;
            ResourceHandler<ItemResource> remote = level.getCapability(
                    Capabilities.Item.BLOCK, neighbor, side.getOpposite());
            if (remote == null) continue;

            ResourceHandler<ItemResource> local = this.tile.getItemTransferHandler(side, !pull);
            if (pull && !(level.getBlockEntity(neighbor) instanceof BlockEntityInventory)) {


                try (Transaction transaction = Transaction.openRoot()) {
                    for (int index = 0; index < remote.size(); index++) {
                        ResourceHandlerUtil.move(RangedResourceHandler.ofSingleIndex(remote, index), local,
                                allowed, 64, transaction);
                    }
                    transaction.commit();
                }
            } else {
                ResourceHandlerUtil.move(pull ? remote : local, pull ? local : remote,
                        allowed, Integer.MAX_VALUE, null);
            }
        }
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
