package net.j40climb.florafauna.common.block.husk;

import net.j40climb.florafauna.common.symbiote.data.SymbioteState;
import net.j40climb.florafauna.platform.AttachmentAccess;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;

/** Called after both loaders have accepted death, just before vanilla processes death drops. */
public final class HuskDeathHandler {
    private HuskDeathHandler() {}

    public static void onPlayerDeath(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        //? if >1.21.1 {
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) return;
        //?} else {
        /*if (level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        *///?}
        var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
        if (!data.symbioteState().isBonded()) return;

        var placement = HuskPlacementHelper.findPlacementPosition(player, player.blockPosition(), level);
        if (placement != null) {
            HuskRecoveryService.capture(player, placement, data.symbioteState() == SymbioteState.BONDED_ACTIVE);
        }
    }
}
