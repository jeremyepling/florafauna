package net.j40climb.florafauna.common.block.mininganchor.pod;

import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.j40climb.florafauna.common.block.vacuum.InventoryDrops;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tier 1 (Feral) Storage Pod block entity.
 * Spills all items when broken - basic organic storage.
 * Capacity: 9 slots (576 items)
 */
public class Tier1PodBlockEntity extends AbstractStoragePodBlockEntity {

    public static final int SLOT_COUNT = 9;

    public Tier1PodBlockEntity(BlockPos pos, BlockState state) {
        super(FloraFaunaRegistry.TIER1_POD_BE.get(), pos, state, SLOT_COUNT);
    }

    @Override
    protected void releaseContents(ServerLevel server) {
        // Spill all items into the world
        while (!podBuffer.isEmpty()) {
            ItemStack stack = podBuffer.poll();
            if (!stack.isEmpty()) {
                InventoryDrops.release(server, worldPosition, stack);
            }
        }
    }
}
