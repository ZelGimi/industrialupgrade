package com.denfop.api.transfer;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;


public final class FluidContainerAccess {
    private final ItemStacksResourceHandler stack = new ItemStacksResourceHandler(1);
    private final ResourceHandler<FluidResource> fluids;

    private FluidContainerAccess(ItemResource item) {
        this.stack.set(0, item, 1);
        this.fluids = ItemAccess.forHandlerIndexStrict(this.stack, 0).getCapability(Capabilities.Fluid.ITEM);
    }

    public static @Nullable FluidContainerAccess of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        FluidContainerAccess access = new FluidContainerAccess(ItemResource.of(stack));
        return access.fluids == null ? null : access;
    }

    public static FluidStack contents(ItemStack stack, int slot) {
        FluidContainerAccess access = of(stack);
        if (access == null || slot < 0 || slot >= access.fluids.size()) {
            return FluidStack.EMPTY;
        }
        return access.fluids.getResource(slot).toStack(access.fluids.getAmountAsInt(slot));
    }

    public static int previewFill(ItemStack stack, FluidStack fluid) {
        FluidContainerAccess access = of(stack);
        if (access == null || fluid.isEmpty()) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            return access.fluids.insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
        }
    }


    public static ItemStack filledCopy(ItemStack stack, FluidStack fluid) {
        FluidContainerAccess access = of(stack);
        if (access == null || fluid.isEmpty()) {
            return stack.copy();
        }
        try (Transaction transaction = Transaction.openRoot()) {
            if (access.fluids.insert(FluidResource.of(fluid), fluid.getAmount(), transaction) > 0) {
                transaction.commit();
            }
        }
        return access.result();
    }

    public static FluidStack previewDrain(ItemStack stack, int limit) {
        FluidContainerAccess access = of(stack);
        if (access == null || limit <= 0) {
            return FluidStack.EMPTY;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            return access.drain(resource -> true, limit, transaction);
        }
    }


    public static boolean tryDrainInPlace(ItemStack stack, int amount) {
        if (stack.isEmpty() || amount <= 0) {
            return false;
        }
        ResourceHandler<FluidResource> fluids = ItemAccess.forStack(stack).oneByOne()
                .getCapability(Capabilities.Fluid.ITEM);
        if (fluids == null) {
            return false;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            if (drain(fluids, resource -> true, amount, transaction).getAmount() != amount) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }

    public ResourceHandler<FluidResource> fluids() {
        return this.fluids;
    }

    public ItemStack result() {
        return this.stack.getResource(0).toStack(this.stack.getAmountAsInt(0));
    }

    public FluidStack drain(Predicate<FluidResource> filter, int limit, TransactionContext transaction) {
        return drain(this.fluids, filter, limit, transaction);
    }

    private static FluidStack drain(ResourceHandler<FluidResource> fluids, Predicate<FluidResource> filter,
                                    int limit, TransactionContext transaction) {
        for (int slot = 0; slot < fluids.size(); slot++) {
            FluidResource resource = fluids.getResource(slot);
            if (!resource.isEmpty() && filter.test(resource)) {
                int extracted = fluids.extract(slot, resource, limit, transaction);
                if (extracted > 0) {
                    return resource.toStack(extracted);
                }
            }
        }
        return FluidStack.EMPTY;
    }
}
