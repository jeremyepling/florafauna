package net.j40climb.florafauna.platform;

import net.j40climb.florafauna.common.block.mininganchor.pod.PodItemHandler;
import net.j40climb.florafauna.platform.transfer.item.ItemResource;
import net.j40climb.florafauna.platform.transfer.transaction.Transaction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

public record PodCapability(PodItemHandler storage) implements IItemHandler {
    @Override public int getSlots() { return storage.size(); }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return storage.getResource(slot).toStack(storage.getAmountAsInt(slot));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        try (Transaction tx = Transaction.openRoot()) {
            int moved = storage.insert(slot, ItemResource.of(stack), stack.getCount(), tx);
            if (!simulate) tx.commit();
            return stack.copyWithCount(stack.getCount() - moved);
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        var resource = storage.getResource(slot);
        if (resource.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        try (Transaction tx = Transaction.openRoot()) {
            int moved = storage.extract(slot, resource, amount, tx);
            if (!simulate) tx.commit();
            return resource.toStack(moved);
        }
    }

    @Override public int getSlotLimit(int slot) { return (int) storage.getCapacityAsLong(slot, ItemResource.EMPTY); }
    @Override public boolean isItemValid(int slot, ItemStack stack) { return storage.isValid(slot, ItemResource.of(stack)); }
}
