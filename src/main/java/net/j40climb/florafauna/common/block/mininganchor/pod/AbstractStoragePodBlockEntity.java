package net.j40climb.florafauna.common.block.mininganchor.pod;

import net.j40climb.florafauna.common.block.mininganchor.AbstractMiningAnchorBlockEntity;
import net.j40climb.florafauna.common.block.vacuum.ItemBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Abstract base class for storage pods that attach to Mining Anchors.
 * Pods provide additional storage capacity for the anchor system.
 * Each pod tier defines its own slot count (capacity).
 */
public abstract class AbstractStoragePodBlockEntity extends BlockEntity {

    protected static final String TAG_PARENT_ANCHOR = "ParentAnchor";

    protected final ItemBuffer podBuffer;
    protected final int slotCount;
    private final PodItemHandler itemHandler;
    @Nullable
    protected BlockPos parentAnchorPos;
    private UUID anchorId;
    private boolean drained;

    public boolean belongsTo(BlockPos pos, UUID id) {
        return !drained && pos.equals(parentAnchorPos) && (anchorId == null || anchorId.equals(id));
    }

    public void attach(BlockPos pos, UUID id) {
        parentAnchorPos = pos.immutable();
        anchorId = id;
        setChanged();
    }

    public boolean isDetached() {
        return drained || isRemoved();
    }

    /**
     * Creates a pod with the specified slot count.
     * @param type The block entity type
     * @param pos The block position
     * @param state The block state
     * @param slotCount Number of inventory slots (capacity = slotCount * 64)
     */
    public AbstractStoragePodBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slotCount) {
        super(type, pos, state);
        this.slotCount = slotCount;
        this.podBuffer = new ItemBuffer(slotCount);
        this.itemHandler = new PodItemHandler(this);
    }

    /**
     * Returns the number of slots in this pod.
     */
    public int getSlotCount() {
        return slotCount;
    }

    /**
     * Returns the maximum capacity of this pod in items.
     * Each slot can hold up to 64 items.
     */
    public int getCapacity() {
        return slotCount * 64;
    }

    /**
     * Returns the number of items currently stored.
     */
    public int getStoredCount() {
        return podBuffer.getItemCount();
    }

    /**
     * Returns whether the pod is full (reached max item capacity or all slots full).
     */
    public boolean isFull() {
        return podBuffer.isFull() || podBuffer.getItemCount() >= getCapacity();
    }

    /**
     * Returns whether the pod is empty.
     */
    public boolean isEmpty() {
        return podBuffer.isEmpty();
    }

    /**
     * Attempts to add items to this pod.
     * @param stack The items to add
     * @return The number of items that were added
     */
    public int addItems(ItemStack stack) {
        int added = podBuffer.add(stack);
        if (added > 0) {
            setChanged();
        }
        return added;
    }

    /**
     * Sets the parent anchor position.
     */
    public void setParentAnchor(@Nullable BlockPos anchorPos) {
        this.parentAnchorPos = anchorPos;
        setChanged();
    }

    /**
     * Gets the parent anchor position.
     */
    @Nullable
    public BlockPos getParentAnchorPos() {
        return parentAnchorPos;
    }

    /**
     * Gets the pod's buffer for direct access.
     */
    public ItemBuffer getBuffer() {
        return podBuffer;
    }

    /**
     * Gets the item handler for capability registration.
     */
    public PodItemHandler getItemHandler() {
        return itemHandler;
    }

    protected abstract void releaseContents(ServerLevel server);

    //? if >1.21.1 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        onRemoved();
        super.preRemoveSideEffects(pos, state);
    }
    //?}

    public void onRemoved() {
        if (drained || !(level instanceof ServerLevel server)) return;
        drained = true;
        if (parentAnchorPos != null && server.hasChunkAt(parentAnchorPos)
                && server.getBlockEntity(parentAnchorPos) instanceof AbstractMiningAnchorBlockEntity anchor
                && (anchorId == null || anchorId.equals(anchor.anchorId()))) {
            anchor.onPodRemoved(worldPosition);
        }
        releaseContents(server);
    }

    /**
     * Marks the pod as changed and notifies clients.
     * Call this after modifying the buffer contents.
     */
    public void markChangedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        podBuffer.serialize(output);
        if (anchorId != null) output.store("anchor_id", UUIDUtil.CODEC, anchorId);
        if (parentAnchorPos != null) {
            output.store(TAG_PARENT_ANCHOR, BlockPos.CODEC, parentAnchorPos);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        podBuffer.deserialize(input);
        anchorId = input.read("anchor_id", UUIDUtil.CODEC).orElse(null);
        Optional<BlockPos> anchorPos = input.read(TAG_PARENT_ANCHOR, BlockPos.CODEC);
        parentAnchorPos = anchorPos.orElse(null);
    }

    // ==================== CLIENT SYNC ====================

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return new CompoundTag();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
