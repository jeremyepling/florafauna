package net.j40climb.florafauna.platform.transfer.transaction;

import java.util.LinkedHashMap;

/** Journals modifications to FloraFauna-owned slots. External inventories use IItemHandler simulation. */
public final class Transaction implements TransactionContext, AutoCloseable {
    record Change(Runnable revert, Runnable notifyCommit) {}

    private final Transaction parent;
    private final LinkedHashMap<SnapshotJournal<?>, Change> changes = new LinkedHashMap<>();
    private boolean open = true;

    private Transaction(Transaction parent) {
        this.parent = parent;
    }

    public static Transaction openRoot() { return new Transaction(null); }
    public static Transaction open(TransactionContext parent) { return new Transaction(parent.transaction()); }
    public Transaction transaction() { return this; }

    void record(SnapshotJournal<?> journal) {
        if (!open) throw new IllegalStateException("Transaction is closed");
        changes.computeIfAbsent(journal, SnapshotJournal::capture);
    }

    public void commit() {
        if (!open) throw new IllegalStateException("Transaction is closed");
        open = false;
        if (parent == null) {
            changes.values().forEach(change -> change.notifyCommit().run());
        } else {
            changes.forEach(parent.changes::putIfAbsent);
        }
    }

    @Override
    public void close() {
        if (open) {
            open = false;
            changes.reversed().values().forEach(change -> change.revert().run());
        }
    }
}
