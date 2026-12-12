package net.j40climb.florafauna.common.block.vacuum;

import net.j40climb.florafauna.Config;
import net.j40climb.florafauna.common.block.iteminput.rootiteminput.networking.ItemInputAnimationPayload;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
//? if neoforge {
import net.neoforged.neoforge.network.PacketDistributor;
//?} else {
/*import net.j40climb.florafauna.platform.network.PacketDistributor;
*///?}
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Abstract base class for vacuum-type block entities that collect nearby items.
 * Handles the collection and absorption phases of item processing.
 *
 * Server storage is immediate. Only the cosmetic trail is delayed.
 *
 * Subclasses can override behavior or add additional processing phases.
 */
public abstract class AbstractVacuumBlockEntity extends BlockEntity {
    public static final EnumProperty<VacuumState> STATE = EnumProperty.create("state", VacuumState.class);

    // Buffer for collected items
    protected final ItemBuffer buffer;

    // Tick cooldowns
    private int collectCooldown = 0;

    protected AbstractVacuumBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState, int bufferCapacity) {
        super(type, pos, blockState);
        this.buffer = new ItemBuffer(bufferCapacity);
    }

    protected AbstractVacuumBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        this(type, pos, blockState, Config.maxBufferedStacks);
    }

    /**
     * Main tick handler called by the block's ticker.
     * Subclasses can override to add additional phases.
     */
    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) {
            return;
        }

        if (processing || removed || isRemoved()) return;
        processing = true;
        try {
            tickCollection(level, pos);
            if (!removed && !isRemoved()) tickProcessing(level, pos, getBlockState());
        } finally {
            processing = false;
            if (removed) drain();
        }
    }

    private boolean processing;
    private boolean removed;

    /**
     * Called after collection and absorption. Subclasses implement their specific processing.
     * For ItemInput, this is transfer to StorageAnchor.
     * For MiningAnchor, this is overflow to pods.
     */
    protected abstract void tickProcessing(Level level, BlockPos pos, BlockState state);

    // ==================== COLLECTION PHASE ====================

    /**
     * Returns the collection radius for this vacuum block.
     * Override to customize per block type.
     */
    protected int getCollectRadius() {
        return Config.collectRadius;
    }

    /**
     * Returns the collection interval in ticks.
     * Override to customize per block type.
     */
    protected int getCollectInterval() {
        return Config.collectIntervalTicks;
    }

    /**
     * Returns the maximum entities to claim per collection cycle.
     */
    protected int getMaxEntitiesPerCollect() {
        return Config.maxItemEntitiesPerCollect;
    }

    /**
     * Returns the maximum items to claim per collection cycle.
     */
    protected int getMaxItemsPerCollect() {
        return Config.maxItemsPerCollect;
    }

    /**
     * Returns the animation duration for claimed items in ticks.
     */
    protected int getAnimationDuration() {
        return Config.animationDurationTicks;
    }

    /**
     * Returns whether this vacuum block should only collect block drops.
     * Override in subclasses to enable block-drop-only mode.
     *
     * @return true to only collect items that came from block breaking
     */
    protected boolean collectBlockDropsOnly() {
        return false; // Default: collect all items
    }

    /**
     * Determines if an item entity should be collected.
     * Subclasses can override to add additional filtering logic.
     *
     * @param itemEntity The item entity to check
     * @return true if this item should be collected
     */
    protected boolean shouldCollectItem(ItemEntity itemEntity) {
        // If block drops only mode is enabled, filter by BlockDropData
        if (collectBlockDropsOnly()) {
            BlockDropData dropData = net.j40climb.florafauna.platform.AttachmentAccess.get(itemEntity, FloraFaunaRegistry.BLOCK_DROP_DATA);
            if (!dropData.isBlockDrop()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Scans for nearby item entities and claims them.
     */
    protected void tickCollection(Level level, BlockPos pos) {
        collectCooldown--;
        if (collectCooldown > 0) {
            return;
        }
        collectCooldown = getCollectInterval();

        // Don't collect if buffer is full
        if (buffer.isFull()) {
            return;
        }

        int radius = getCollectRadius();
        AABB scanArea = new AABB(
                pos.getX() - radius, pos.getY() - radius, pos.getZ() - radius,
                pos.getX() + radius + 1, pos.getY() + radius + 1, pos.getZ() + radius + 1
        );

        List<ItemEntity> nearbyItems = level.getEntitiesOfClass(ItemEntity.class, scanArea);

        int entities = 0;
        int remaining = getMaxItemsPerCollect();
        for (ItemEntity item : nearbyItems) {
            if (entities >= getMaxEntitiesPerCollect() || remaining <= 0 || removed || isRemoved()) break;
            if (!item.isAlive() || !(level instanceof ServerLevel server)) continue;
            BlockDropEvents.releaseLegacyClaim(item, server);
            ItemStack stack = item.getItem();
            if (!shouldCollectItem(item) || !buffer.canAccept(stack)) continue;

            entities++;
            int offered = Math.min(stack.getCount(), remaining);
            // Detach the source before pod placement can notify neighbours. A second collector
            // or pickup callback must never see an offer already being inserted.
            ItemStack transfer = stack.copyWithCount(offered);
            int unoffered = stack.getCount() - offered;
            item.setItem(ItemStack.EMPTY);
            int accepted;
            try {
                storeItems(transfer);
            } finally {
                accepted = offered - transfer.getCount();
                int left = unoffered + transfer.getCount();
                if (item.isAlive() && item.getItem().isEmpty()) {
                    if (left == 0) item.discard();
                    else item.setItem(stack.copyWithCount(left));
                } else if (left > 0) {
                    InventoryDrops.release(server, pos, stack.copyWithCount(left));
                }
            }
            if (accepted == 0) continue;
            remaining -= accepted;

            var trail = new ItemInputAnimationPayload(item.getId(), worldPosition, getAnimationDuration(),
                    item.getX(), item.getY(), item.getZ());
            PacketDistributor.sendToPlayersTrackingChunk(server, level.getChunk(worldPosition).getPos(), trail);
        }
    }

    /**
     * Consumes accepted items in place. The collector returns any remainder to the world.
     */
    protected void storeItems(ItemStack offered) {
        int added = buffer.add(offered);
        if (added > 0) {
            setChanged();
        }
    }

    // ==================== STATE MANAGEMENT ====================

    /**
     * Updates the block state's VacuumState property.
     */
    protected void updateBlockState(Level level, BlockPos pos, BlockState state, VacuumState newState) {
        if (!removed && !isRemoved() && state.hasProperty(STATE)) {
            level.setBlock(pos, state.setValue(STATE, newState), Block.UPDATE_ALL);
        }
    }

    /**
     * Gets the current vacuum state from the block state.
     */
    protected VacuumState getCurrentState(BlockState state) {
        return state.hasProperty(STATE) ? state.getValue(STATE) : VacuumState.NORMAL;
    }

    // ==================== BLOCK REMOVAL ====================

    //? if >1.21.1 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        onRemoved();
        super.preRemoveSideEffects(pos, state);
    }
    //?}

    public void onRemoved() {
        removed = true;
        // A destination callback can remove this input before reporting acceptance.
        if (!processing) drain();
    }

    private void drain() {
        if (level instanceof ServerLevel server) {
            while (!buffer.isEmpty()) InventoryDrops.release(server, worldPosition, buffer.poll());
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        buffer.serialize(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        buffer.deserialize(input);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return new CompoundTag();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ==================== ACCESSORS ====================

    public ItemBuffer getBuffer() {
        return buffer;
    }
}
