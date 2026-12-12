package net.j40climb.florafauna.common.block.mininganchor;

import net.j40climb.florafauna.Config;
import net.j40climb.florafauna.common.block.mininganchor.pod.AbstractStoragePodBlockEntity;
import net.j40climb.florafauna.common.block.vacuum.AbstractVacuumBlockEntity;
import net.j40climb.florafauna.common.block.vacuum.VacuumState;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.common.symbiote.observation.ObservationCategory;
import net.j40climb.florafauna.common.symbiote.voice.SymbioteVoiceService;
import net.j40climb.florafauna.common.symbiote.voice.VoiceTier;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.j40climb.florafauna.setup.FloraFaunaTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Abstract base class for Mining Anchor block entities.
 * Extends AbstractVacuumBlockEntity with pod management and capacity tracking.
 *
 * Mining Anchors:
 * - Collect block drops from the world (collectBlockDropsOnly = true)
 * - Store ALL items in pods (anchor itself has no storage)
 * - Automatically spawn pods as needed up to max pods
 * - Track fill state for waypoint display and symbiote dialogue
 */
public abstract class AbstractMiningAnchorBlockEntity extends AbstractVacuumBlockEntity {
    private static final String KEY_POD_POSITIONS = "pod_positions";

    // Tracked pod positions
    protected final List<BlockPos> podPositions = new ArrayList<>();

    // Current fill state (for change detection)
    protected AnchorFillState currentFillState = AnchorFillState.NORMAL;

    /** Transient flag - true during teardown to prevent pods from spilling independently */
    private boolean isTearingDown = false;

    protected AbstractMiningAnchorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        // Anchor has minimal buffer - items go directly to pods
        super(type, pos, blockState, 1);
    }

    /**
     * Returns the configured maximum spawn radius for pods.
     */
    protected static int getConfigSpawnRadius() {
        return Config.miningAnchorPodSpawnRadius > 0 ? Config.miningAnchorPodSpawnRadius : 5;
    }

    // ==================== BLOCK DROP FILTERING ====================

    @Override
    protected boolean collectBlockDropsOnly() {
        return Config.miningAnchorBlockDropsOnly;
    }

    // ==================== ABSTRACT METHODS ====================

    /**
     * Returns the block to spawn as a pod.
     * Subclasses return their tier-specific pod block.
     */
    protected abstract Block getPodBlock();

    /**
     * Returns the maximum number of pods this anchor tier can spawn.
     * Subclasses return their tier-specific config value.
     */
    protected abstract int getMaxPods();

    /**
     * Returns the capacity of each pod this anchor spawns.
     * Subclasses return their tier-specific pod capacity.
     */
    protected abstract int getPodCapacity();

    private UUID anchorId = UUID.randomUUID();

    public UUID anchorId() {
        return anchorId;
    }

    @Override
    protected int getCollectRadius() {
        return Config.miningAnchorCollectRadius;
    }

    @Override
    protected int getCollectInterval() {
        return Config.miningAnchorCollectInterval;
    }

    private boolean owns(BlockEntity be) {
        return be instanceof AbstractStoragePodBlockEntity pod && pod.getBlockState().is(getPodBlock())
                && pod.belongsTo(worldPosition, anchorId);
    }

    // ==================== CAPACITY CALCULATION ====================

    /**
     * Returns the total potential capacity across all possible pods.
     * Based on max pods Ã— pod capacity, not just existing pods.
     */
    public int getMaxCapacity() {
        return getMaxPods() * getPodCapacity();
    }

    /**
     * Returns the total number of stored items (sum of all pods).
     * The anchor itself stores nothing - all items are in pods.
     */
    public int getStoredCount() {
        int count = 0;
        if (level != null) {
            for (BlockPos podPos : podPositions) {
                if (!level.hasChunkAt(podPos)) continue;
                BlockEntity be = level.getBlockEntity(podPos);
                if (be instanceof AbstractStoragePodBlockEntity pod && owns(pod)) {
                    count += pod.getStoredCount();
                }
            }
        }
        return count;
    }

    /**
     * Returns the current fill state based on stored vs max capacity.
     */
    public AnchorFillState getFillState() {
        if (level != null && podPositions.size() >= getMaxPods()
                && podPositions.stream().allMatch(pos -> level.hasChunkAt(pos) && level.getBlockEntity(pos)
                        instanceof AbstractStoragePodBlockEntity pod && owns(pod) && pod.isFull())) {
            return AnchorFillState.FULL;
        }
        return AnchorFillState.fromFillRatio(getStoredCount(), getMaxCapacity());
    }

    // ==================== TICK PROCESSING ====================

    @Override
    protected void tickProcessing(Level level, BlockPos pos, BlockState state) {
        if (level.getGameTime() % 100 == 0
                && podPositions.removeIf(p -> level.hasChunkAt(p) && !owns(level.getBlockEntity(p)))) {
            setChanged();
        }
        // Fill state change detection
        checkFillStateChange(level, pos, state);
    }

    // ==================== ITEM COLLECTION ====================

    /**
     * Overrides parent to store items directly in pods instead of anchor buffer.
     * Spawns pods as needed to store incoming items.
     */
    @Override
    protected int storeItems(ItemStack offered) {
        return addItems(offered);
    }

    /**
     * Tries to spawn a new pod at the next available position.
     * Uses expanding ring algorithm - searches outward from anchor.
     * @return true if a pod was spawned, false if no space available
     */
    protected boolean trySpawnPod(Level level) {
        BlockPos nextPos = findNextPodPosition(level);
        if (nextPos != null) {
            return spawnPod(level, nextPos);
        }
        return false;
    }

    /**
     * Finds the next available position for a pod using expanding ring algorithm.
     * Priority: same Y-level first, then Y+1 if blocked.
     * @return next valid position, or null if no space within spawn radius
     */
    protected BlockPos findNextPodPosition(Level level) {
        int maxRadius = getConfigSpawnRadius();
        List<BlockPos> candidates = new ArrayList<>();

        // Generate all candidate positions within radius, sorted by distance
        for (int dy = 0; dy <= 1; dy++) {
            for (int r = 1; r <= maxRadius; r++) {
                // Cardinal directions at this ring
                addCandidate(candidates, worldPosition.offset(r, dy, 0));
                addCandidate(candidates, worldPosition.offset(-r, dy, 0));
                addCandidate(candidates, worldPosition.offset(0, dy, r));
                addCandidate(candidates, worldPosition.offset(0, dy, -r));

                // Fill in the ring (diagonal and intermediate positions)
                for (int i = 1; i < r; i++) {
                    // All four quadrants
                    addCandidate(candidates, worldPosition.offset(r, dy, i));
                    addCandidate(candidates, worldPosition.offset(r, dy, -i));
                    addCandidate(candidates, worldPosition.offset(-r, dy, i));
                    addCandidate(candidates, worldPosition.offset(-r, dy, -i));
                    addCandidate(candidates, worldPosition.offset(i, dy, r));
                    addCandidate(candidates, worldPosition.offset(-i, dy, r));
                    addCandidate(candidates, worldPosition.offset(i, dy, -r));
                    addCandidate(candidates, worldPosition.offset(-i, dy, -r));
                }

                // Diagonal corners
                addCandidate(candidates, worldPosition.offset(r, dy, r));
                addCandidate(candidates, worldPosition.offset(r, dy, -r));
                addCandidate(candidates, worldPosition.offset(-r, dy, r));
                addCandidate(candidates, worldPosition.offset(-r, dy, -r));
            }
        }

        // Sort by: Y-level first (prefer same level), then distance from anchor
        candidates.sort(Comparator
                .comparingInt((BlockPos p) -> p.getY() - worldPosition.getY())
                .thenComparingDouble(p -> worldPosition.distSqr(p)));

        // Find first valid position
        for (BlockPos candidate : candidates) {
            if (!podPositions.contains(candidate) && canSpawnPodAt(level, candidate)) {
                return candidate;
            }
        }

        return null;
    }

    /**
     * Adds a position to the candidate list if not already present.
     */
    private void addCandidate(List<BlockPos> candidates, BlockPos pos) {
        if (!candidates.contains(pos)) {
            candidates.add(pos);
        }
    }

    /**
     * Checks if a pod can be spawned at the given position.
     * Valid positions are air or blocks tagged as pod_replaceable.
     */
    protected boolean canSpawnPodAt(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(FloraFaunaTags.Blocks.POD_REPLACEABLE);
    }

    /**
     * Spawns a pod at the given position.
     */
    protected boolean spawnPod(Level level, BlockPos pos) {
        Block block = getPodBlock();
        if (block == null || !level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL)
                || !(level.getBlockEntity(pos) instanceof AbstractStoragePodBlockEntity pod)
                || !pod.getBlockState().is(block) || isRemoved() || isTearingDown) return false;
        pod.attach(worldPosition, anchorId);
        podPositions.add(pos.immutable());
        setChanged();
        return true;
    }

    protected void checkFillStateChange(Level level, BlockPos pos, BlockState state) {
        AnchorFillState newFillState = getFillState();

        if (newFillState != currentFillState) {
            AnchorFillState oldState = currentFillState;
            currentFillState = newFillState;

            // Update block state visual
            VacuumState vacuumState = switch (newFillState) {
                case FULL -> VacuumState.BLOCKED;
                case WARNING -> VacuumState.WORKING;
                case NORMAL -> VacuumState.NORMAL;
            };

            if (state.hasProperty(STATE) && state.getValue(STATE) != vacuumState) {
                updateBlockState(level, pos, state, vacuumState);
            }

            // Fire events for symbiote dialogue
            onFillStateChanged(oldState, newFillState);
        }
    }

    /**
     * Called when fill state changes. Triggers dialogue and syncs to bound players.
     */
    protected void onFillStateChanged(AnchorFillState oldState, AnchorFillState newState) {
        if (level instanceof ServerLevel serverLevel) {
            MiningAnchorDialogueEvents.onFillStateChanged(serverLevel, worldPosition, oldState, newState);
        }
    }

    // ==================== POD MANAGEMENT ====================

    /**
     * Forces a pod to spawn, bypassing the growth threshold.
     * Used for testing via commands.
     *
     * @return true if a pod was spawned, false if no space available or max pods reached
     */
    public boolean forceSpawnPod() {
        if (level == null) {
            return false;
        }

        if (podPositions.size() >= getMaxPods()) {
            return false;
        }

        return trySpawnPod(level);
    }

    /**
     * Adds items directly to pods. Spawns new pods as needed.
     * Used by commands and other external sources.
     *
     * @param stack The items to add
     * @return The number of items that were added
     */
    public int addItems(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return 0;
        }

        int remaining = stack.getCount();
        int totalAdded = 0;

        // Try to add to existing pods first (closest to anchor first)
        for (BlockPos podPos : getPodPositionsByDistance()) {
            if (remaining <= 0) break;

            if (!level.hasChunkAt(podPos)) continue;
            BlockEntity be = level.getBlockEntity(podPos);
            if (be instanceof AbstractStoragePodBlockEntity pod && owns(pod) && !pod.isFull()) {
                int canAdd = Math.min(remaining, pod.getCapacity() - pod.getStoredCount());
                if (canAdd > 0) {
                    ItemStack toAdd = stack.copyWithCount(canAdd);
                    int added = pod.getBuffer().add(toAdd);
                    if (added > 0) {
                        remaining -= added;
                        totalAdded += added;
                        pod.markChangedAndSync();
                    }
                }
            }
        }

        // Spawn new pods if needed
        while (remaining > 0 && podPositions.size() < getMaxPods()) {
            if (!trySpawnPod(level)) {
                break;
            }

            BlockPos newPodPos = podPositions.get(podPositions.size() - 1);
            BlockEntity be = level.getBlockEntity(newPodPos);
            if (be instanceof AbstractStoragePodBlockEntity pod && owns(pod)) {
                int canAdd = Math.min(remaining, pod.getCapacity());
                if (canAdd > 0) {
                    ItemStack toAdd = stack.copyWithCount(canAdd);
                    int added = pod.getBuffer().add(toAdd);
                    if (added > 0) {
                        remaining -= added;
                        totalAdded += added;
                        pod.markChangedAndSync();
                    }
                }
            }
        }

        // Update fill state after adding items
        if (totalAdded > 0) {
            checkFillStateChange(level, worldPosition, getBlockState());
        }

        return totalAdded;
    }

    /**
     * Clears all items from all pods.
     */
    public void clearAllPods() {
        if (level == null) return;

        for (BlockPos podPos : podPositions) {
            BlockEntity be = level.getBlockEntity(podPos);
            if (be instanceof AbstractStoragePodBlockEntity pod && owns(pod)) {
                pod.getBuffer().clear();
                pod.markChangedAndSync();
            }
        }

        // Update fill state after clearing
        if (!level.isClientSide()) {
            checkFillStateChange(level, worldPosition, getBlockState());
        }
    }

    /**
     * Called when a pod is removed from the world.
     *
     * @param podPos The position of the removed pod
     */
    public void onPodRemoved(BlockPos podPos) {
        if (isTearingDown || !podPositions.remove(podPos)) return;
        setChanged();

        // Update fill state immediately when a pod is removed
        if (level != null && !level.isClientSide()) {
            checkFillStateChange(level, worldPosition, getBlockState());
        }
    }

    /**
     * Returns the current pod positions.
     */
    public List<BlockPos> getPodPositions() {
        return new ArrayList<>(podPositions);
    }

    /**
     * Returns pod positions sorted by distance from anchor (closest first).
     * Used for consistent fill order regardless of spawn order.
     */
    protected List<BlockPos> getPodPositionsByDistance() {
        List<BlockPos> sorted = new ArrayList<>(podPositions);
        sorted.sort(Comparator.comparingDouble(pos -> worldPosition.distSqr(pos)));
        return sorted;
    }

    /**
     * Returns the number of active pods.
     */
    public int getPodCount() {
        return podPositions.size();
    }

    // ==================== BLOCK REMOVAL ====================

    @Override
    public void onRemoved() {
        if (isTearingDown || !(level instanceof ServerLevel)) return;
        isTearingDown = true;
        super.onRemoved();
        sendTeardownDialogue();
        clearWaypointsForAllPlayers();

        // Recheck the reciprocal link immediately before each mutation. The pod's
        // own removal hook is the only path that packs or spills its inventory.
        for (BlockPos pos : List.copyOf(podPositions)) {
            if (owns(level.getBlockEntity(pos))) level.removeBlock(pos, false);
        }
        podPositions.clear();
    }

    /**
     * Clears waypoints for all players who have this anchor as their waypoint.
     * Called during teardown before removing pods.
     */
    protected void clearWaypointsForAllPlayers() {
        if (!(level instanceof ServerLevel serverLevel)) return;

        ResourceKey<Level> thisDim = serverLevel.dimension();

        for (ServerPlayer player : serverLevel.getServer().getPlayerList().getPlayers()) {
            PlayerSymbioteData data = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

            boolean changed = false;
            PlayerSymbioteData newData = data;

            // Clear active waypoint if it matches this anchor
            if (data.hasActiveWaypointAnchor() &&
                worldPosition.equals(data.activeWaypointAnchorPos()) &&
                thisDim.equals(data.activeWaypointAnchorDim())) {

                newData = newData.clearActiveWaypointAnchor();
                changed = true;
            }

            // Also clear bound anchor if it matches
            if (data.hasAnchorBound() &&
                worldPosition.equals(data.boundAnchorPos()) &&
                thisDim.equals(data.boundAnchorDim())) {

                newData = newData.clearBoundAnchor();
                changed = true;
            }

            if (changed) {
                net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, newData);
            }
        }
    }

    /**
     * Sends teardown confirmation dialogue to all players who had this anchor
     * as their waypoint or bound anchor.
     */
    protected void sendTeardownDialogue() {
        if (!(level instanceof ServerLevel serverLevel)) return;

        ResourceKey<Level> thisDim = serverLevel.dimension();

        for (ServerPlayer player : serverLevel.getServer().getPlayerList().getPlayers()) {
            PlayerSymbioteData data = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

            // Send dialogue to players who had this as waypoint or bound anchor
            boolean wasWaypoint = data.hasActiveWaypointAnchor() &&
                worldPosition.equals(data.activeWaypointAnchorPos()) &&
                thisDim.equals(data.activeWaypointAnchorDim());

            boolean wasBound = data.hasAnchorBound() &&
                worldPosition.equals(data.boundAnchorPos()) &&
                thisDim.equals(data.boundAnchorDim());

            if (wasWaypoint || wasBound) {
                SymbioteVoiceService.trySpeak(
                    player,
                    VoiceTier.TIER_1_AMBIENT,
                    ObservationCategory.MINING_ANCHOR,
                    "symbiote.dialogue.anchor_released"
                );
            }
        }
    }

    // ==================== SERIALIZATION ====================

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("anchor_id", UUIDUtil.CODEC, anchorId);
        output.store(KEY_POD_POSITIONS, BlockPos.CODEC.listOf(), podPositions);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        anchorId = input.read("anchor_id", UUIDUtil.CODEC).orElseGet(UUID::randomUUID);
        podPositions.clear();
        podPositions.addAll(input.read(KEY_POD_POSITIONS, BlockPos.CODEC.listOf()).orElse(List.of()));
    }
}
