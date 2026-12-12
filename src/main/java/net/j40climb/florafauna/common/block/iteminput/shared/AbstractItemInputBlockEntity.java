package net.j40climb.florafauna.common.block.iteminput.shared;

import net.j40climb.florafauna.Config;
import net.j40climb.florafauna.common.block.iteminput.storageanchor.StorageAnchorBlockEntity;
import net.j40climb.florafauna.common.block.iteminput.storageanchor.StorageDestination;
import net.j40climb.florafauna.common.block.vacuum.AbstractVacuumBlockEntity;
import net.j40climb.florafauna.common.block.vacuum.VacuumState;
import net.j40climb.florafauna.internal.toolkit.inventory.StackTransfer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Abstract base class for item input block entities.
 * Extends AbstractVacuumBlockEntity and adds transfer-to-storage functionality.
 *
 * Item Lifecycle: FREE -> BUFFERED -> STORED
 */
public abstract class AbstractItemInputBlockEntity extends AbstractVacuumBlockEntity {
    private static final String KEY_PAIRED_ANCHOR = "paired_anchor";
    private static final String KEY_BACKOFF_TICKS = "backoff_ticks";

    // Position of paired StorageAnchor (null if not paired)
    @Nullable
    protected BlockPos pairedAnchorPos;
    @Nullable private UUID pairedAnchorId;

    // Tick cooldowns for transfer
    private int transferCooldown = 0;

    // Exponential backoff for blocked state
    private int backoffTicks = 0;
    private int currentBackoff = 0;

    protected AbstractItemInputBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState, Config.maxBufferedStacks);
    }

    // ==================== TRANSFER PHASE ====================

    /**
     * Implements the processing phase: transfers buffered items to paired storage.
     */
    @Override
    protected void tickProcessing(Level level, BlockPos pos, BlockState state) {
        tickTransfer(level, pos, state);
    }

    /**
     * Transfers buffered items to paired storage using the Transaction API.
     */
    protected void tickTransfer(Level level, BlockPos pos, BlockState state) {
        // Handle backoff
        if (backoffTicks > 0) {
            backoffTicks--;
            return;
        }

        transferCooldown--;
        if (transferCooldown > 0) {
            return;
        }
        transferCooldown = Config.transferIntervalTicks;

        // Update state based on buffer
        VacuumState currentState = getCurrentState(state);
        if (buffer.isEmpty()) {
            if (currentState != VacuumState.NORMAL) {
                updateBlockState(level, pos, state, VacuumState.NORMAL);
            }
            return;
        }

        // Get storage anchor
        StorageAnchorBlockEntity anchor = getPairedAnchor(level);
        if (anchor == null) {
            if (currentState != VacuumState.BLOCKED) {
                updateBlockState(level, pos, state, VacuumState.BLOCKED);
            }
            applyBackoff();
            return;
        }

        // Get destinations
        List<StorageDestination> destinations = anchor.getAvailableDestinations();
        if (destinations.isEmpty()) {
            if (currentState != VacuumState.BLOCKED) {
                updateBlockState(level, pos, state, VacuumState.BLOCKED);
            }
            applyBackoff();
            return;
        }

        // Try to transfer items
        boolean transferredAny = false;
        int stacksTransferred = 0;
        int itemsTransferred = 0;

        while (stacksTransferred < Config.maxStacksPerTransferTick &&
               itemsTransferred < Config.maxItemsPerTransferTick &&
               !buffer.isEmpty()) {

            int firstSlot = buffer.getFirstNonEmptySlot();
            if (firstSlot < 0) break;

            ItemStack toTransfer = buffer.getStack(firstSlot);
            if (toTransfer.isEmpty()) break;

            int budget = Config.maxItemsPerTransferTick - itemsTransferred;
            int transferred = transferToDestinations(level, anchor, toTransfer, destinations, budget);
            if (isRemoved()) return;
            if (transferred > 0) {
                if (toTransfer.isEmpty()) {
                    buffer.setStack(firstSlot, ItemStack.EMPTY);
                }
                transferredAny = true;
                itemsTransferred += transferred;
                stacksTransferred++;
                setChanged();
            } else {
                break; // Couldn't transfer, destinations may be full
            }
        }

        // Update state
        if (transferredAny) {
            currentBackoff = 0; // Reset backoff on success
            if (currentState != VacuumState.WORKING) {
                updateBlockState(level, pos, state, VacuumState.WORKING);
            }
        } else if (!buffer.isEmpty()) {
            if (currentState != VacuumState.BLOCKED) {
                updateBlockState(level, pos, state, VacuumState.BLOCKED);
            }
            applyBackoff();
        }
    }

    /**
     * Transfers items to available destinations using NeoForge Transfer API.
     * Uses Transaction.openRoot() for atomic operations.
     *
     * @param level The level
     * @param stack The stack to transfer
     * @param destinations Available storage destinations
     * @return Number of items transferred
     */
    private int transferToDestinations(Level level, StorageAnchorBlockEntity anchor, ItemStack stack, List<StorageDestination> destinations, int budget) {
        int totalTransferred = 0;
        int remaining = Math.min(stack.getCount(), budget);

        for (StorageDestination dest : destinations) {
            if (remaining <= 0 || isRemoved() || level.getBlockEntity(worldPosition) != this
                    || getPairedAnchor(level) != anchor) break;
            if (!level.hasChunkAt(dest.pos())) continue;

            var handler = dest.getResourceHandler(level, null);
            if (handler == null) continue;

            int offered = remaining;
            int inserted = StackTransfer.move(offered,
                    () -> net.j40climb.florafauna.platform.StorageTransfer.insert(handler, stack.copy(), offered, false),
                    accepted -> {
                        stack.shrink(accepted);
                        setChanged();
                    });
            totalTransferred += inserted;
            remaining -= inserted;
        }

        return totalTransferred;
    }

    /**
     * Gets the paired StorageAnchor block entity.
     */
    @Nullable
    protected StorageAnchorBlockEntity getPairedAnchor(Level level) {
        if (pairedAnchorPos == null || !level.hasChunkAt(pairedAnchorPos)) {
            return null;
        }

        BlockEntity be = level.getBlockEntity(pairedAnchorPos);
        if (be instanceof StorageAnchorBlockEntity anchor && !anchor.isRemoved()
                && anchor.hasInput(worldPosition)
                && (pairedAnchorId == null || pairedAnchorId.equals(anchor.anchorId()))) {
            if (pairedAnchorId == null) {
                // Bind an old coordinate-only link only when both endpoints agree.
                pairedAnchorId = anchor.anchorId();
                anchor.setChanged();
                setChanged();
            }
            return anchor;
        }

        // Anchor was removed, clear the pairing
        pairedAnchorPos = null;
        pairedAnchorId = null;
        setChanged();
        return null;
    }

    /**
     * Pairs this item input with a StorageAnchor.
     */
    public void pairWithAnchor(BlockPos anchorPos) {
        // Unpair from old anchor first
        if (pairedAnchorPos != null && level != null) {
            StorageAnchorBlockEntity oldAnchor = getPairedAnchor(level);
            if (oldAnchor != null) {
                oldAnchor.unpairItemInput(worldPosition);
            }
        }

        this.pairedAnchorPos = null;
        pairedAnchorId = null;

        // Register with new anchor
        if (level != null && anchorPos != null && level.hasChunkAt(anchorPos)) {
            BlockEntity be = level.getBlockEntity(anchorPos);
            if (be instanceof StorageAnchorBlockEntity anchor) {
                pairedAnchorId = anchor.anchorId();
                pairedAnchorPos = anchorPos.immutable();
                anchor.pairItemInput(worldPosition);
            }
        }

        setChanged();
    }

    /**
     * Unpairs this item input from its StorageAnchor.
     */
    public void unpairAnchor() {
        if (pairedAnchorPos != null && level != null) {
            StorageAnchorBlockEntity anchor = getPairedAnchor(level);
            if (anchor != null) {
                anchor.unpairItemInput(worldPosition);
            }
        }
        pairedAnchorPos = null;
        pairedAnchorId = null;
        setChanged();
    }

    /**
     * Applies exponential backoff when blocked.
     */
    private void applyBackoff() {
        if (currentBackoff == 0) {
            currentBackoff = Config.blockedRetryBaseTicks;
        } else {
            currentBackoff = Math.min(currentBackoff * 2, Config.blockedRetryMaxTicks);
        }
        backoffTicks = currentBackoff;
    }

    // ==================== BLOCK REMOVAL ====================

    @Override
    public void onRemoved() {
        super.onRemoved();
        unpairAnchor();
    }

    // ==================== SERIALIZATION ====================

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);

        if (pairedAnchorPos != null) {
            output.store(KEY_PAIRED_ANCHOR, BlockPos.CODEC, pairedAnchorPos);
            if (pairedAnchorId != null) output.store("paired_anchor_id", UUIDUtil.CODEC, pairedAnchorId);
        }

        output.putInt(KEY_BACKOFF_TICKS, currentBackoff);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);

        pairedAnchorId = input.read("paired_anchor_id", UUIDUtil.CODEC).orElse(null);
        pairedAnchorPos = input.read(KEY_PAIRED_ANCHOR, BlockPos.CODEC).orElse(null);
        currentBackoff = input.getIntOr(KEY_BACKOFF_TICKS, 0);
    }

    // ==================== ACCESSORS ====================

    @Nullable
    public BlockPos getPairedAnchorPos() {
        return pairedAnchorPos;
    }

    public boolean isPaired() {
        return pairedAnchorPos != null;
    }
}
