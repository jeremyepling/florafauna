package net.j40climb.florafauna.common.block.husk;

import net.j40climb.florafauna.common.block.cocoonchamber.CocoonRespawnHandler;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Helper for finding valid husk placement positions on player death.
 *
 * Placement rules (from spec):
 * - Death in fluid → first air block above the surface
 * - Death in air → first solid block below
 * - Void death → cocoon spawn, else world spawn
 * - Blocked → upward then radial search
 * - Valid placement: air/replaceable block with solid support below
 */
public final class HuskPlacementHelper {
    private HuskPlacementHelper() {} // Utility class

    private static final int MAX_UPWARD_SEARCH = 10;
    private static final int MAX_RADIAL_SEARCH = 5;

    public record Placement(ServerLevel level, BlockPos pos) {}

    /**
     * Find a valid placement position for a husk near the death location.
     *
     * @param player The player who died
     * @param deathPos The position where the player died
     * @param level The server level
     * @return A validated destination, or null if no safe location exists
     */
    @Nullable
    public static Placement findPlacementPosition(ServerPlayer player, BlockPos deathPos, ServerLevel level) {
        var spawn = CocoonRespawnHandler.currentSpawn(player);
        var data = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
        var search = new Search(level, spawn, data);
        // 1. Check for void death (Y < world minimum)
        if (deathPos.getY() < level.getMinY()) {
            return getFallbackSpawn(level, spawn, data);
        }

        // 2. Check if death in fluid
        if (!level.getFluidState(deathPos).isEmpty()) {
            BlockPos aboveFluid = search.surface(deathPos);
            if (aboveFluid != null) {
                return new Placement(level, aboveFluid);
            }
        }

        // 3. Check if death in air (no solid below immediate position)
        if (!level.getBlockState(deathPos.below()).isSolid()) {
            BlockPos belowSolid = search.findFirstSolidBelow(deathPos);
            if (belowSolid != null) {
                return new Placement(level, belowSolid);
            }
        }

        // 4. Try direct placement at death location
        if (search.isValidPlacement(deathPos)) {
            return new Placement(level, deathPos);
        }

        // 5. Search upward
        BlockPos upward = search.searchUpward(deathPos);
        if (upward != null) {
            return new Placement(level, upward);
        }

        // 6. Search radially
        BlockPos radial = search.searchRadial(deathPos);
        if (radial != null) {
            return new Placement(level, radial);
        }

        // 7. Fallback to cocoon spawn or world spawn
        return getFallbackSpawn(level, spawn, data);
    }

    private record Search(ServerLevel level, @Nullable CocoonRespawnHandler.Spawn spawn, PlayerSymbioteData data) {
        private boolean reserved(BlockPos pos, @Nullable BlockPos origin) {
            return origin != null && origin.getX() == pos.getX() && origin.getZ() == pos.getZ()
                    && pos.getY() >= origin.getY() && pos.getY() <= origin.getY() + 2;
        }

        private boolean available(BlockPos pos) {
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (level.dimension().equals(Level.END)) {
                BlockPos end = ServerLevel.END_SPAWN_POINT;
                if (Math.abs(pos.getX() - end.getX()) <= 2 && Math.abs(pos.getZ() - end.getZ()) <= 2
                        && Math.abs(pos.getY() - end.getY()) <= 2) return false;
            }
            if (spawn != null && spawn.location().dimension().equals(level.dimension())
                    && reserved(pos, spawn.location().pos())) return false;
            if (level.dimension().equals(data.cocoonSpawnDim()) && reserved(pos, data.cocoonSpawnPos())) return false;
            BlockState state = level.getBlockState(pos);
            return state.getFluidState().isEmpty() && (state.isAir() || state.canBeReplaced());
        }

        private boolean isValidPlacement(BlockPos pos) {
            return available(pos) && level.getBlockState(pos.below()).isSolid();
        }

        @Nullable
        private BlockPos surface(BlockPos start) {
            var pos = start.mutable();
            while (!level.isOutsideBuildHeight(pos) && !level.getFluidState(pos).isEmpty()) pos.move(Direction.UP);
            return available(pos) && level.getBlockState(pos).isAir() ? pos.immutable() : null;
        }

        /**
         * Find the first solid block below and return the position above it.
         */
        private BlockPos findFirstSolidBelow(BlockPos start) {
            BlockPos.MutableBlockPos pos = start.mutable();

            for (int y = start.getY(); y > level.getMinY(); y--) {
                pos.setY(y);

                if (isValidPlacement(pos)) return pos.immutable();
            }

            return null;
        }

        /**
         * Search upward from a position for a valid placement.
         */
        private BlockPos searchUpward(BlockPos start) {
            BlockPos.MutableBlockPos pos = start.mutable();

            for (int dy = 1; dy <= MAX_UPWARD_SEARCH; dy++) {
                pos.setY(start.getY() + dy);

                if (pos.getY() > level.getMaxY()) {
                    break;
                }

                if (isValidPlacement(pos)) {
                    return pos.immutable();
                }
            }

            return null;
        }

        /**
         * Search radially around a position for valid placement.
         */
        private BlockPos searchRadial(BlockPos center) {
            for (int radius = 1; radius <= MAX_RADIAL_SEARCH; radius++) {
                // Search in a square pattern at each radius
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        // Skip inner positions (already checked at smaller radius)
                        if (Math.abs(dx) < radius && Math.abs(dz) < radius) {
                            continue;
                        }

                        // Check at same Y level and nearby Y levels
                        for (int dy = -2; dy <= 2; dy++) {
                            BlockPos testPos = center.offset(dx, dy, dz);

                            if (testPos.getY() < level.getMinY() ||
                                    testPos.getY() > level.getMaxY()) {
                                continue;
                            }

                            if (isValidPlacement(testPos)) {
                                return testPos;
                            }
                        }
                    }
                }
            }

            return null;
        }

    }

    /**
     * Get a fallback spawn position (cocoon spawn or world spawn).
     */
    @Nullable
    private static Placement getFallbackSpawn(ServerLevel deathLevel, @Nullable CocoonRespawnHandler.Spawn selected,
                                              PlayerSymbioteData data) {
        if (data.cocoonSpawnPos() != null && data.cocoonSpawnDim() != null) {
            ServerLevel cocoonLevel = deathLevel.getServer().getLevel(data.cocoonSpawnDim());
            if (cocoonLevel != null) {
                var search = new Search(cocoonLevel, selected, data);
                BlockPos lateral = search.searchRadial(data.cocoonSpawnPos());
                if (lateral != null) return new Placement(cocoonLevel, lateral);
            }
        }

//? if >1.21.1 {
        var spawn = deathLevel.getServer().getRespawnData();
        ServerLevel spawnLevel = deathLevel.getServer().getLevel(spawn.dimension());
        return spawnLevel == null ? null : findNear(new Search(spawnLevel, selected, data), spawn.pos());
//?} else {
/*        ServerLevel spawnLevel = deathLevel.getServer().overworld();
        return findNear(new Search(spawnLevel, selected, data), spawnLevel.getSharedSpawnPos());
*///?}
    }

    @Nullable
    private static Placement findNear(Search search, BlockPos pos) {
        var level = search.level();
        if (search.isValidPlacement(pos)) {
            return new Placement(level, pos);
        }
        BlockPos nearby = search.searchUpward(pos);
        if (nearby == null) {
            nearby = search.searchRadial(pos);
        }
        return nearby == null ? null : new Placement(level, nearby);
    }
}
