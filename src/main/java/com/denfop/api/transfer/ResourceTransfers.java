package com.denfop.api.transfer;

import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class ResourceTransfers {
    private ResourceTransfers() {}

    public static <T extends Resource> int moveSlot(ResourceHandler<T> source, int sourceSlot,
                                                    ResourceHandler<T> destination, int destinationSlot,
                                                    T resource, int limit, TransactionContext parent) {
        if (resource.isEmpty() || limit <= 0 || sourceSlot >= source.size() || destinationSlot >= destination.size()
                || (source == destination && sourceSlot == destinationSlot)) {
            return 0;
        }

        int available;
        try (Transaction probe = Transaction.open(parent)) {
            available = source.extract(sourceSlot, resource, limit, probe);
        }
        if (available <= 0) {
            return 0;
        }

        try (Transaction transfer = Transaction.open(parent)) {
            int inserted = destination.insert(destinationSlot, resource, available, transfer);
            if (inserted <= 0 || source.extract(sourceSlot, resource, inserted, transfer) != inserted) {
                return 0;
            }
            transfer.commit();
            return inserted;
        }
    }
}
