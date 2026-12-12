package net.j40climb.florafauna.common.block.cocoonchamber;

import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.common.symbiote.observation.ChaosSuppressor;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
//? if neoforge {
import net.neoforged.bus.api.SubscribeEvent;
//?}
//? if neoforge {
import net.neoforged.fml.common.EventBusSubscriber;
//?}
//? if neoforge {
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
//?}

/**
 * Handles respawn validation for Cocoon Chamber spawns.
 * If the cocoon spawn point is invalid (block destroyed), restores previous bed spawn.
 */
//? if neoforge {
@EventBusSubscriber(modid = FloraFauna.MOD_ID)
//?}
public class CocoonRespawnHandler {

    //? if neoforge {
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        onPlayerRespawn(event.getEntity());
    }
    //?}

    public static void onPlayerRespawn(net.minecraft.world.entity.player.Player subject) {
        if (!(subject instanceof ServerPlayer player)) {
            return;
        }

        PlayerSymbioteData data = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        // Only check if player has cocoon spawn set
        if (data.cocoonSpawnPos() == null || data.cocoonSpawnDim() == null) {
            return;
        }

        // Validate cocoon spawn is still valid
        if (!isCocoonSpawnValid(player, data.cocoonSpawnPos(), data.cocoonSpawnDim())) {
            // Cocoon spawn is invalid - restore previous bed spawn
            restorePreviousBedSpawn(player, data);
        }
    }

    //? if neoforge {
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        onPlayerLogout(event.getEntity());
    }
    //?}

    public static void onPlayerLogout(net.minecraft.world.entity.player.Player subject) {
        if (subject instanceof ServerPlayer player) {
            ChaosSuppressor.clearPlayer(player);
        }
    }

    /**
     * Checks if the cocoon spawn point is still valid (block exists and is a CocoonChamber).
     */
    private static boolean isCocoonSpawnValid(ServerPlayer player, BlockPos pos, ResourceKey<Level> dim) {
        // Get the server level for the cocoon spawn dimension
        ServerLevel targetLevel = player.level().getServer().getLevel(dim);
        if (targetLevel == null) {
            return false;
        }

        // Check if the chunk is loaded - if not, assume it's valid (don't force-load)
        if (!targetLevel.isLoaded(pos)) {
            return true; // Assume valid if not loaded
        }

        // Check if the block at the position is a CocoonChamberBlock
        return targetLevel.getBlockState(pos).getBlock() instanceof CocoonChamberBlock;
    }

    /**
     * Restores the previous bed spawn point and clears the cocoon spawn data.
     */
    private static void restorePreviousBedSpawn(ServerPlayer player, PlayerSymbioteData data) {
        // Restore previous bed spawn if available
        if (data.previousBedSpawnPos() != null && data.previousBedSpawnDim() != null) {
            setSpawn(player, data.previousBedSpawnDim(), data.previousBedSpawnPos());
        } else {
            // Clear respawn entirely (will use world spawn)
            setSpawn(player, Level.OVERWORLD, null);
        }

        // Clear cocoon spawn data but preserve previous bed spawn for future use
        PlayerSymbioteData updatedData = data.withCocoonSpawn(null, null);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, updatedData);

        // Notify player
        player.sendSystemMessage(
                Component.translatable("symbiote.florafauna.cocoon_destroyed")
                        .withStyle(style -> style.withColor(0xFF6B6B))
        );
    }
    public static void setSpawn(ServerPlayer player, ResourceKey<Level> dimension, BlockPos pos) {
        //? if >1.21.1 {
        var respawn = pos == null ? null : new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(dimension, pos, 0f, 0f), true);
        player.setRespawnPosition(respawn, true);
        //?} else {
        /*player.setRespawnPosition(dimension, pos, 0f, pos != null, true);
        *///?}
    }
}
