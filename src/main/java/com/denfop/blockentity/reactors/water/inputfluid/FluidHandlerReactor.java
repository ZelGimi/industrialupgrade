package com.denfop.blockentity.reactors.water.inputfluid;

import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.List;


public final class FluidHandlerReactor extends CombinedResourceHandler<FluidResource> {

    public FluidHandlerReactor(List<ResourceHandler<FluidResource>> buffers) {
        super(buffers);
    }

    @Override
    public int insert(FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        for (int offset = 1; offset <= size(); offset++) {
            int accepted = insert(offset % size(), resource, amount, transaction);
            if (accepted > 0) {
                return accepted;
            }
        }
        return 0;
    }

    @Override
    public int extract(FluidResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        for (int offset = 1; offset <= size(); offset++) {
            int extracted = extract(offset % size(), resource, amount, transaction);
            if (extracted > 0) {
                return extracted;
            }
        }
        return 0;
    }
}
