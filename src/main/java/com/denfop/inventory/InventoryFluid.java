package com.denfop.inventory;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.transfer.FluidContainerAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.apache.commons.lang3.mutable.MutableObject;
import org.jspecify.annotations.Nullable;

public class InventoryFluid extends Inventory {

    private TypeFluidSlot typeFluidSlot;

    public InventoryFluid(CustomWorldContainer base1, int count) {
        this(base1, TypeItemSlot.INPUT, count, TypeFluidSlot.INPUT);
    }

    public InventoryFluid(
            CustomWorldContainer base1,
            TypeItemSlot typeItemSlot1,
            int count,
            TypeFluidSlot typeFluidSlot1
    ) {
        super(base1, typeItemSlot1, count);
        this.typeFluidSlot = typeFluidSlot1;
    }

    public void setTypeFluidSlot(final TypeFluidSlot typeFluidSlot) {
        this.typeFluidSlot = typeFluidSlot;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        FluidContainerAccess container = FluidContainerAccess.of(stack);
        if (container == null) {
            return false;
        }
        try (Transaction preview = Transaction.openRoot()) {
            if (canDrainContainer()
                    && !container.drain(resource -> acceptsLiquid(resource.getFluid()), Integer.MAX_VALUE, preview).isEmpty()) {
                return true;
            }
            return canFillContainer() && container.fluids().size() > 0
                    && container.fluids().getResource(0).isEmpty();
        }
    }

    @Nullable
    public FluidStack drain(Fluid fluid, int maxAmount, MutableObject<ItemStack> output, boolean simulate) {
        output.setValue(null);
        if (!canDrainContainer() || maxAmount <= 0 || fluid != Fluids.EMPTY && !acceptsLiquid(fluid)) {
            return null;
        }
        FluidContainerAccess container = FluidContainerAccess.of(this.get(0));
        if (container == null) {
            return null;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            FluidStack extracted = container.drain(resource -> fluid == Fluids.EMPTY
                    ? acceptsLiquid(resource.getFluid()) : resource.getFluid() == fluid, maxAmount, transaction);
            if (extracted.isEmpty() || !simulate && !consumeContainer(transaction)) {
                return null;
            }
            output.setValue(container.result());
            if (!simulate) {
                transaction.commit();
            }
            return extracted;
        }
    }

    public int fill(FluidStack fluid, MutableObject<ItemStack> output, boolean simulate) {
        output.setValue(null);
        if (!canFillContainer() || fluid.isEmpty()) {
            return 0;
        }
        FluidContainerAccess container = FluidContainerAccess.of(this.get(0));
        if (container == null) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = container.fluids().insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
            if (inserted == 0 || !simulate && !consumeContainer(transaction)) {
                return 0;
            }
            output.setValue(container.result());
            if (!simulate) {
                transaction.commit();
            }
            return inserted;
        }
    }

    private boolean canDrainContainer() {
        return this.typeFluidSlot == TypeFluidSlot.INPUT || this.typeFluidSlot == TypeFluidSlot.INPUT_OUTPUT;
    }

    private boolean canFillContainer() {
        return this.typeFluidSlot == TypeFluidSlot.OUTPUT || this.typeFluidSlot == TypeFluidSlot.INPUT_OUTPUT;
    }

    private boolean consumeContainer(Transaction transaction) {
        return getTransferSlot(0).extract(0, ItemResource.of(this.get(0)), 1, transaction) == 1;
    }

    private boolean transferTank(MachineFluidTank tank, MutableObject<ItemStack> output,
                                         @Nullable InventoryOutput outputSlot, boolean intoTank, boolean simulate) {
        output.setValue(null);
        if (!(intoTank ? canDrainContainer() : canFillContainer())) {
            return false;
        }
        FluidContainerAccess container = FluidContainerAccess.of(this.get(0));
        if (container == null) {
            return false;
        }

        ResourceHandler<FluidResource> tankHandler = tank.getMenuTransferHandler();
        try (Transaction transaction = Transaction.openRoot()) {
            boolean transferred = intoTank
                    ? ResourceHandlerUtil.moveFirst(container.fluids(), tankHandler,
                            resource -> acceptsLiquid(resource.getFluid()), Integer.MAX_VALUE, transaction) != null
                    : ResourceHandlerUtil.moveFirst(tankHandler, container.fluids(),
                            resource -> true, Integer.MAX_VALUE, transaction) != null;
            if (!transferred || !consumeContainer(transaction)) {
                return false;
            }
            ItemStack remainder = container.result();
            if (outputSlot != null && !remainder.isEmpty() && !storeContainer(outputSlot, remainder, transaction)) {
                return false;
            }
            output.setValue(remainder);
            if (!simulate) {
                transaction.commit();
            }
            return true;
        }
    }

    private static boolean storeContainer(InventoryOutput outputSlot, ItemStack remainder, Transaction transaction) {
        ItemResource resource = ItemResource.of(remainder);
        int firstEmpty = -1;
        for (int i = 0; i < outputSlot.size(); i++) {
            ItemStack stack = outputSlot.get(i);
            if (stack.isEmpty()) {
                if (firstEmpty < 0) firstEmpty = i;
            } else if (resource.matches(stack)) {
                var slot = outputSlot.getTransferSlot(i);
                if (remainder.getCount() <= slot.getCapacityAsInt(0, resource) - stack.getCount()) {
                    return slot.insert(0, resource, remainder.getCount(), transaction) == remainder.getCount();
                }
            }
        }
        return firstEmpty >= 0 && outputSlot.getTransferSlot(firstEmpty)
                .insert(0, resource, remainder.getCount(), transaction) == remainder.getCount();
    }

    public boolean transferToTank(MachineFluidTank tank, MutableObject<ItemStack> output, boolean simulate) {
        return transferTank(tank, output, null, true, simulate);
    }

    public boolean transferFromTank(MachineFluidTank tank, MutableObject<ItemStack> output, boolean simulate) {
        return transferTank(tank, output, null, false, simulate);
    }

    public boolean processIntoTank(MachineFluidTank tank, InventoryOutput outputSlot) {
        return transferTank(tank, new MutableObject<>(), outputSlot, true, false);
    }

    public boolean processFromTank(MachineFluidTank tank, InventoryOutput outputSlot) {
        return transferTank(tank, new MutableObject<>(), outputSlot, false, false);
    }

    protected boolean acceptsLiquid(Fluid fluid) {
        return true;
    }

    protected Iterable<Fluid> getPossibleFluids() {
        return null;
    }

    public enum TypeFluidSlot {
        INPUT,
        OUTPUT,
        INPUT_OUTPUT


    }

}
