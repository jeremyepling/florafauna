package net.j40climb.florafauna.platform.transfer.transaction;

public abstract class SnapshotJournal<T> {
    protected abstract T createSnapshot();
    protected abstract void revertToSnapshot(T snapshot);
    protected void onRootCommit(T originalState) {}

    public final void updateSnapshots(TransactionContext context) {
        context.transaction().record(this);
    }

    final Transaction.Change capture() {
        T original = createSnapshot();
        return new Transaction.Change(() -> revertToSnapshot(original), () -> onRootCommit(original));
    }
}
