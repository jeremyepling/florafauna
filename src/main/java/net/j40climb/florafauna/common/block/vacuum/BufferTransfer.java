package net.j40climb.florafauna.common.block.vacuum;

import net.minecraft.world.item.ItemStack;
import net.j40climb.florafauna.internal.toolkit.inventory.StackTransfer;

/**
 * Utility for transferring items between IItemBuffer implementations.
 * Handles partial transfers and respects buffer capacities.
 */
public class BufferTransfer {

    /**
     * Result of a transfer operation.
     */
    public record TransferResult(int itemsTransferred, boolean sourceEmpty, boolean destinationFull) {
        public static final TransferResult NONE = new TransferResult(0, false, false);
    }

    /**
     * Transfers items from source to destination buffer.
     * Transfers one stack at a time, respecting destination capacity.
     *
     * @param source The buffer to take items from
     * @param destination The buffer to put items into
     * @param maxItems Maximum number of items to transfer (0 = unlimited)
     * @return Result containing transfer statistics
     */
    public static TransferResult transfer(IItemBuffer source, IItemBuffer destination, int maxItems) {
        if (source == destination || source.isEmpty() || destination.isFull()) {
            return new TransferResult(0, source.isEmpty(), destination.isFull());
        }

        int totalTransferred = 0;
        int remainingLimit = maxItems <= 0 ? Integer.MAX_VALUE : maxItems;

        while (remainingLimit > 0 && !source.isEmpty() && !destination.isFull()) {
            // Peek at the next stack
            ItemStack stack = source.peek();
            if (stack.isEmpty()) {
                break;
            }

            // Check if destination can accept this item type
            if (!destination.canAccept(stack)) {
                // Can't transfer this item type, stop
                break;
            }

            int offered = Math.min(stack.getCount(), remainingLimit);
            int added = StackTransfer.move(offered,
                    () -> destination.add(stack.copyWithCount(offered)), stack::shrink);
            totalTransferred += added;
            remainingLimit -= added;
            if (added < offered) break;

        }

        return new TransferResult(totalTransferred, source.isEmpty(), destination.isFull());
    }

    /**
     * Transfers all possible items from source to destination.
     *
     * @param source The buffer to take items from
     * @param destination The buffer to put items into
     * @return Result containing transfer statistics
     */
    public static TransferResult transferAll(IItemBuffer source, IItemBuffer destination) {
        return transfer(source, destination, 0);
    }

    /**
     * Transfers a single stack from source to destination.
     *
     * @param source The buffer to take items from
     * @param destination The buffer to put items into
     * @return Number of items transferred
     */
    public static int transferOneStack(IItemBuffer source, IItemBuffer destination) {
        if (source == destination || source.isEmpty() || destination.isFull()) {
            return 0;
        }

        ItemStack stack = source.peek();
        if (stack.isEmpty() || !destination.canAccept(stack)) {
            return 0;
        }

        return transfer(source, destination, stack.getCount()).itemsTransferred();
    }
}
