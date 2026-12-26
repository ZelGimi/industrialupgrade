package com.denfop.api.transfer;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStackResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;


public final class TransactionalItemSlot extends ItemStackResourceHandler {
    private final Supplier<ItemStack> getter;
    private final Consumer<ItemStack> setter;
    private final BiConsumer<ItemStack, ItemStack> onCommittedChange;
    private final IntSupplier capacity;

    public TransactionalItemSlot(Supplier<ItemStack> getter, Consumer<ItemStack> setter,
                                 BiConsumer<ItemStack, ItemStack> onCommittedChange, IntSupplier capacity) {
        this.getter = getter;
        this.setter = setter;
        this.onCommittedChange = onCommittedChange;
        this.capacity = capacity;
    }

    @Override
    protected ItemStack getStack() {
        return getter.get();
    }

    @Override
    protected void setStack(ItemStack stack) {
        setter.accept(stack.isEmpty() ? ItemStack.EMPTY : stack);
    }

    @Override
    protected int getCapacity(ItemResource resource) {
        int limit = capacity.getAsInt();
        return resource.isEmpty() ? limit : Math.min(limit, resource.getMaxStackSize());
    }

    @Override
    protected void onRootCommit(ItemStack original) {
        ItemStack current = getStack();
        if (!ItemStack.matches(original, current)) {
            onCommittedChange.accept(original, current);
        }
    }

    public ResourceHandler<ItemResource> view(Predicate<ItemResource> canInsert,
                                              Predicate<ItemResource> canExtract,
                                              Consumer<TransactionContext> onTransfer) {
        return new DelegatingResourceHandler<>(this) {
            @Override
            public boolean isValid(int index, ItemResource resource) {
                return super.isValid(index, resource) && canInsert.test(resource);
            }

            @Override
            public long getCapacityAsLong(int index, ItemResource resource) {
                return resource.isEmpty() || isValid(index, resource) ? super.getCapacityAsLong(index, resource) : 0;
            }

            @Override
            public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
                TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
                if (!isValid(index, resource)) return 0;
                int inserted = super.insert(index, resource, amount, transaction);
                if (inserted > 0) onTransfer.accept(transaction);
                return inserted;
            }

            @Override
            public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
                TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
                convertIndex(index);
                if (!canExtract.test(resource)) return 0;
                int extracted = super.extract(index, resource, amount, transaction);
                if (extracted > 0) onTransfer.accept(transaction);
                return extracted;
            }

            @Override
            public int insert(ItemResource resource, int amount, TransactionContext transaction) {
                return insert(0, resource, amount, transaction);
            }

            @Override
            public int extract(ItemResource resource, int amount, TransactionContext transaction) {
                return extract(0, resource, amount, transaction);
            }
        };
    }
}
