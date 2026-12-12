package net.j40climb.florafauna.common.block.mininganchor.pod;

import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.j40climb.florafauna.common.block.vacuum.InventoryDrops;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Tier 2 (Hardened) Storage Pod block entity.
 * Keeps items when broken (like shulker boxes) - drops as item with contents.
 * Capacity: 27 slots (1728 items) - same as shulker box
 */
public class Tier2PodBlockEntity extends AbstractStoragePodBlockEntity {

    public static final int SLOT_COUNT = 27;

    public Tier2PodBlockEntity(BlockPos pos, BlockState state) {
        super(FloraFaunaRegistry.TIER2_POD_BE.get(), pos, state, SLOT_COUNT);
    }

    @Override
    protected void releaseContents(ServerLevel server) {
        // Drop as item with contents preserved (like shulker box)
        ItemStack podItem = new ItemStack(FloraFaunaRegistry.TIER2_POD.get());

        // Store contents in item
        if (!podBuffer.isEmpty()) {
            List<ItemStack> contents = new ArrayList<>();
            while (!podBuffer.isEmpty()) {
                ItemStack stack = podBuffer.poll();
                if (!stack.isEmpty()) {
                    contents.add(stack);
                }
            }
            podItem.set(FloraFaunaRegistry.POD_CONTENTS.get(), PodContents.of(contents));
        }

        // Drop the item
        InventoryDrops.release(server, worldPosition, podItem);
    }

    /**
     * Loads contents from an item stack (called when placed from item with contents).
     */
    public void loadFromItem(ItemStack itemStack) {
        PodContents contents = itemStack.get(FloraFaunaRegistry.POD_CONTENTS.get());
        if (contents != null && !contents.isEmpty()) {
            for (ItemStack stack : contents.items()) {
                ItemStack remainder = stack.copy();
                podBuffer.add(remainder);
                if (!remainder.isEmpty() && level instanceof ServerLevel server) {
                    InventoryDrops.release(server, worldPosition, remainder);
                }
            }
            setChanged();
        }
    }
}
