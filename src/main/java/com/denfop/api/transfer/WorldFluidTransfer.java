package com.denfop.api.transfer;

import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.function.BooleanSupplier;

public final class WorldFluidTransfer {
    private WorldFluidTransfer() {
    }

    public static boolean collectSource(ResourceHandler<FluidResource> tank, FluidResource resource,
                                        boolean simulate, BooleanSupplier removeSource) {
        try (Transaction transaction = Transaction.openRoot()) {
            int volume = FluidType.BUCKET_VOLUME;
            if (tank.insert(resource, volume, transaction) != volume) {
                return false;
            }
            if (simulate) {
                return true;
            }
            if (!removeSource.getAsBoolean()) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }
}
