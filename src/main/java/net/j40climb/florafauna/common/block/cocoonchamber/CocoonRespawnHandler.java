package net.j40climb.florafauna.common.block.cocoonchamber;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.common.block.husk.HuskRecoveryService;
import net.j40climb.florafauna.platform.AttachmentAccess;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.common.symbiote.observation.ChaosSuppressor;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import org.jetbrains.annotations.Nullable;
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
        if (subject instanceof ServerPlayer player) HuskRecoveryService.repairMarkers(player);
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

    public record Spawn(GlobalPos location, float yaw, float pitch, boolean forced) {
        public static final Spawn EMPTY = new Spawn(GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO), 0, 0, false);
        public static final Codec<Spawn> CODEC = RecordCodecBuilder.create(b -> b.group(
                GlobalPos.CODEC.fieldOf("location").forGetter(Spawn::location),
                Codec.FLOAT.fieldOf("yaw").forGetter(Spawn::yaw),
                Codec.FLOAT.fieldOf("pitch").forGetter(Spawn::pitch),
                Codec.BOOL.fieldOf("forced").forGetter(Spawn::forced)
        ).apply(b, Spawn::new));

        public boolean matchesCocoon(PlayerSymbioteData data) {
            return forced && location.dimension().equals(data.cocoonSpawnDim())
                    && location.pos().equals(data.cocoonSpawnPos());
        }
    }

    @Nullable
    public static Spawn currentSpawn(ServerPlayer player) {
        //? if >1.21.1 {
        var config = player.getRespawnConfig();
        if (config == null) return null;
        var spawn = config.respawnData();
        return new Spawn(spawn.globalPos(), spawn.yaw(), spawn.pitch(), config.forced());
        //?} else {
        /*BlockPos pos = player.getRespawnPosition();
        return pos == null ? null : new Spawn(GlobalPos.of(player.getRespawnDimension(), pos),
                player.getRespawnAngle(), 0, player.isRespawnForced());
        *///?}
    }

    private static boolean apply(ServerPlayer player, @Nullable Spawn spawn) {
        //? if >1.21.1 {
        var config = spawn == null ? null : new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(
                spawn.location.dimension(), spawn.location.pos(), spawn.yaw, spawn.pitch), spawn.forced);
        player.setRespawnPosition(config, false);
        //?} else {
        /*if (spawn == null) player.setRespawnPosition(Level.OVERWORLD, null, 0, false, false);
        else player.setRespawnPosition(spawn.location.dimension(), spawn.location.pos(), spawn.yaw, spawn.forced, false);
        *///?}
        return java.util.Objects.equals(currentSpawn(player), spawn);
    }

    public static boolean selectSpawn(ServerPlayer player, BlockPos chamberPos) {
        var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
        var current = currentSpawn(player);
        var dimension = player.level().dimension();
        if (!apply(player, new Spawn(GlobalPos.of(dimension, chamberPos), 0, 0, true))) return false;
        if (current == null || !current.matchesCocoon(data)) {
            if (current == null) AttachmentAccess.remove(player, FloraFaunaRegistry.PREVIOUS_SPAWN);
            else AttachmentAccess.set(player, FloraFaunaRegistry.PREVIOUS_SPAWN, current);
            data = data.withPreviousBedSpawn(current == null ? null : current.location.pos(),
                    current == null ? null : current.location.dimension());
        }
        AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                data.withCocoonSpawn(chamberPos, dimension).withCocoonSpawnSetOnce(true));
        return true;
    }

    public static boolean clearSpawn(ServerPlayer player) {
        var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
        var current = currentSpawn(player);
        if (current != null && current.matchesCocoon(data)) {
            // Old saves lack angles and forced status. Require vanilla bed/anchor validation.
            Spawn previous = AttachmentAccess.existing(player, FloraFaunaRegistry.PREVIOUS_SPAWN).orElse(null);
            if (previous == null && data.previousBedSpawnPos() != null && data.previousBedSpawnDim() != null) {
                previous = new Spawn(GlobalPos.of(data.previousBedSpawnDim(), data.previousBedSpawnPos()), 0, 0, false);
            }
            if (!apply(player, previous)) return false;
        }
        AttachmentAccess.remove(player, FloraFaunaRegistry.PREVIOUS_SPAWN);
        AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                data.withCocoonSpawn(null, null).withPreviousBedSpawn(null, null));
        return true;
    }

    /** Resolve the selected spawn before vanilla chooses a destination and spends any anchor charge. */
    public static void beforeRespawn(ServerPlayer player) {
        var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
        if (data.cocoonSpawnPos() == null || data.cocoonSpawnDim() == null) return;
        Spawn current = currentSpawn(player);
        if (current == null || !current.matchesCocoon(data)) {
            clearSpawn(player);
            return;
        }
        ServerLevel level = player.level().getServer().getLevel(data.cocoonSpawnDim());
        if (level == null || !(level.getBlockState(data.cocoonSpawnPos()).getBlock() instanceof CocoonChamberBlock)) {
            if (clearSpawn(player)) player.sendSystemMessage(Component.translatable("symbiote.florafauna.cocoon_destroyed"));
        }
    }
}
