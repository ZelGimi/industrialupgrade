package com.denfop.api.transfer;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.Objects;


public class MachineFluidTank {

    protected FluidStack fluid = FluidStack.EMPTY;
    private int capacity;
    private final TransactionalFluidTank transfer = new TransactionalFluidTank(
            this::getFluid, this::setFluid, this::getCapacity, this::isFluidValid,
            this::canFill, this::canDrain, (previous, current) -> onContentsChanged());
    private final ResourceHandler<FluidResource> menuHandler = this.transfer.forInternalAccess();

    public MachineFluidTank(int capacity) {
        this.capacity = capacity;
    }

    public int getCapacity() {
        return this.capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public FluidStack getFluid() {
        return this.fluid;
    }


    public void setFluid(FluidStack stack) {
        this.fluid = Objects.requireNonNull(stack);
    }

    public int getFluidAmount() {
        return this.fluid.getAmount();
    }

    public boolean isEmpty() {
        return this.fluid.isEmpty();
    }

    public int getSpace() {
        return Math.max(0, this.capacity - getFluidAmount());
    }

    public boolean isFluidValid(FluidStack stack) {
        return true;
    }

    protected boolean canFill(Direction side) {
        return true;
    }

    protected boolean canDrain(Direction side) {
        return true;
    }

    protected void onContentsChanged() {
    }

    public ResourceHandler<FluidResource> getMenuTransferHandler() {
        return this.menuHandler;
    }

    public ResourceHandler<FluidResource> getSidedTransferHandler(Direction side) {
        return this.transfer.forSide(side);
    }

    public int simulateInsert(FluidStack stack) {
        return insert(stack, false);
    }

    public int insert(FluidStack stack) {
        return insert(stack, true);
    }

    private int insert(FluidStack stack, boolean commit) {
        if (stack.isEmpty()) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = this.menuHandler.insert(0, FluidResource.of(stack), stack.getAmount(), transaction);
            if (commit && inserted > 0) {
                transaction.commit();
            }
            return inserted;
        }
    }

    public FluidStack simulateExtract(FluidStack stack) {
        return extract(FluidResource.of(stack), stack.getAmount(), false);
    }

    public FluidStack simulateExtract(int amount) {
        return extract(this.menuHandler.getResource(0), amount, false);
    }

    public FluidStack extract(FluidStack stack) {
        return extract(FluidResource.of(stack), stack.getAmount(), true);
    }

    public FluidStack extract(int amount) {
        return extract(this.menuHandler.getResource(0), amount, true);
    }

    private FluidStack extract(FluidResource resource, int amount, boolean commit) {
        if (resource.isEmpty() || amount <= 0) {
            return FluidStack.EMPTY;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = this.menuHandler.extract(0, resource, amount, transaction);
            if (commit && extracted > 0) {
                transaction.commit();
            }
            return extracted > 0 ? resource.toStack(extracted) : FluidStack.EMPTY;
        }
    }
}
