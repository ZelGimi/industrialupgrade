package com.denfop.api.storage.cell;

import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.List;


final class StorageCellJournal extends SnapshotJournal<Integer> {
    private final List<Runnable> undo = new ArrayList<>();

    void record(TransactionContext transaction, Runnable rollback) {
        updateSnapshots(transaction);
        undo.add(rollback);
    }

    @Override
    protected Integer createSnapshot() {
        return undo.size();
    }

    @Override
    protected void revertToSnapshot(Integer snapshot) {
        while (undo.size() > snapshot) undo.removeLast().run();
    }

    @Override
    protected void onRootCommit(Integer snapshot) {
        undo.clear();
    }
}
