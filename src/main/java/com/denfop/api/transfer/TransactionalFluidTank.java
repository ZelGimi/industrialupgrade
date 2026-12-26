package com.denfop.api.transfer;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;


public final class TransactionalFluidTank extends SnapshotJournal<FluidStack> {

    private final Supplier<FluidStack> getFluid;
    private final Consumer<FluidStack> setFluid;
    private final IntSupplier getCapacity;
    private final Predicate<FluidStack> acceptsFluid;
    private final Predicate<Direction> canFill;
    private final Predicate<Direction> canDrain;
    private final BiConsumer<FluidStack, FluidStack> onChanged;

    public TransactionalFluidTank(Supplier<FluidStack> getFluid, Consumer<FluidStack> setFluid,
                                  IntSupplier getCapacity, Predicate<FluidStack> acceptsFluid,
                                  Predicate<Direction> canFill, Predicate<Direction> canDrain,
                                  BiConsumer<FluidStack, FluidStack> onChanged) {
        this.getFluid = getFluid;
        this.setFluid = setFluid;
        this.getCapacity = getCapacity;
        this.acceptsFluid = acceptsFluid;
        this.canFill = canFill;
        this.canDrain = canDrain;
        this.onChanged = onChanged;
    }

    public ResourceHandler<FluidResource> forSide(Direction side) {
        return new SideView(() -> canFill.test(side), () -> canDrain.test(side));
    }

    public ResourceHandler<FluidResource> forInternalAccess() {
        return new SideView(() -> true, () -> true);
    }

    @Override
    protected FluidStack createSnapshot() {

        return getFluid.get().copy();
    }

    @Override
    protected void revertToSnapshot(FluidStack snapshot) {
        setFluid.accept(snapshot);
    }

    @Override
    protected void onRootCommit(FluidStack original) {
        FluidStack current = getFluid.get();
        if (!FluidStack.matches(original, current)) {
            onChanged.accept(original, current);
        }
    }

    private final class SideView implements ResourceHandler<FluidResource> {
        private final BooleanSupplier inputAllowed;
        private final BooleanSupplier outputAllowed;

        private SideView(BooleanSupplier inputAllowed, BooleanSupplier outputAllowed) {
            this.inputAllowed = inputAllowed;
            this.outputAllowed = outputAllowed;
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidResource getResource(int index) {
            Objects.checkIndex(index, size());
            return FluidResource.of(getFluid.get());
        }

        @Override
        public long getAmountAsLong(int index) {
            Objects.checkIndex(index, size());
            return getFluid.get().getAmount();
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            Objects.checkIndex(index, size());
            return resource.isEmpty() || isValid(index, resource) ? getCapacity.getAsInt() : 0;
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            Objects.checkIndex(index, size());
            return this.inputAllowed.getAsBoolean() && acceptsFluid.test(resource.toStack(1));
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            if (!isValid(index, resource)) return 0;

            FluidStack current = getFluid.get();
            if (!current.isEmpty() && !resource.matches(current)) return 0;

            int inserted = Math.min(amount, getCapacity.getAsInt() - current.getAmount());
            if (inserted > 0) {
                updateSnapshots(transaction);
                setFluid.accept(resource.toStack(current.getAmount() + inserted));
            }
            return Math.max(0, inserted);
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            Objects.checkIndex(index, size());
            TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            FluidStack current = getFluid.get();
            if (!this.outputAllowed.getAsBoolean() || !resource.matches(current)) return 0;

            int extracted = Math.min(amount, current.getAmount());
            if (extracted > 0) {
                updateSnapshots(transaction);
                int remaining = current.getAmount() - extracted;
                setFluid.accept(remaining == 0 ? FluidStack.EMPTY : resource.toStack(remaining));
            }
            return extracted;
        }
    }
}
