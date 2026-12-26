package com.denfop.api.storage;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

final class StorageImportTransfer {

    private StorageImportTransfer() {}

    static <R extends Resource> int pull(ResourceHandler<R> source, int slot, R resource, int limit,
                                         Destination destination) {
        if (resource.isEmpty() || limit <= 0) return 0;
        try (Transaction transaction = Transaction.openRoot()) {
            int available;
            try (Transaction probe = Transaction.open(transaction)) {
                available = source.extract(slot, resource, limit, probe);
            }
            if (available <= 0) return 0;
            Deposit deposit = destination.stage(available, transaction);
            if (deposit == null) return 0;
            if (deposit.amount() <= 0 || deposit.amount() > available) {
                throw new IllegalStateException("Storage deposit exceeds the available source resource");
            }
            afterCommit(transaction, deposit.completed());
            if (source.extract(slot, resource, deposit.amount(), transaction) != deposit.amount()) return 0;
            transaction.commit();
            return deposit.amount();
        }
    }

    static void afterCommit(TransactionContext transaction, Runnable action) {
        new SnapshotJournal<Boolean>() {
            @Override protected Boolean createSnapshot() { return true; }
            @Override protected void revertToSnapshot(Boolean snapshot) {}
            @Override protected void onRootCommit(Boolean snapshot) { action.run(); }
        }.updateSnapshots(transaction);
    }

    @FunctionalInterface
    interface Destination {
        @Nullable Deposit stage(int offered, TransactionContext transaction);
    }

    record Deposit(int amount, Runnable completed) {}
}
