package net.j40climb.florafauna.dev;

import net.j40climb.florafauna.FloraFauna;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
//? if >1.21.1 {
import net.minecraft.world.clock.ClockTimeMarkers;
//?}
import net.minecraft.world.level.gamerules.GameRules;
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
 * Development-only world setup that runs on player join.
 * Only active in dev environment (not in production builds).
 *
 * Sets up a comfortable dev environment:
 * - Unlocks all recipes
 * - Disables advancement announcements
 * - Sets time to day (1000)
 * - Stops daylight cycle
 * - Stops weather cycle
 * - Sets easy difficulty
 *
 * To reset: delete the world and recreate it.
 * World should be created as: Superflat, Creative, Tunneler's Dream preset
 */
//? if neoforge {
@EventBusSubscriber(modid = FloraFauna.MOD_ID)
//?}
public class DevWorldSetup {

    //? if neoforge {
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        onPlayerLoggedIn(event.getEntity());
    }
    //?}

    public static void onPlayerLoggedIn(net.minecraft.world.entity.player.Player subject) {
        // Only run in dev environment (not production)
        if (!net.j40climb.florafauna.platform.PlatformEnvironment.isProduction() && subject instanceof ServerPlayer player) {
            setupDevWorld(player);
        }
    }

    private static void setupDevWorld(ServerPlayer player) {
//? if >1.21.1 {
        ServerLevel serverLevel = player.level();
        MinecraftServer server = serverLevel.getServer();
        // GameTest fixtures control their own weather, clock and difficulty across player joins.
        if (server instanceof GameTestServer) return;
        var rules = serverLevel.getGameRules();
        rules.set(GameRules.SHOW_ADVANCEMENT_MESSAGES, false, server);
        rules.set(GameRules.ADVANCE_TIME, false, server);
        rules.set(GameRules.ADVANCE_WEATHER, false, server);
        player.awardRecipes(server.getRecipeManager().getRecipes());
        serverLevel.dimensionType().defaultClock().ifPresent(clock ->
                server.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.DAY));
        server.setWeatherParameters(ServerLevel.RAIN_DELAY.sample(serverLevel.getRandom()), 0, false, false);
//?} else {
/*        ServerLevel serverLevel = player.serverLevel();
        MinecraftServer server = serverLevel.getServer();
        var rules = serverLevel.getGameRules();
        rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, server);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        player.awardRecipes(server.getRecipeManager().getRecipes());
        serverLevel.setDayTime(1000L);
        serverLevel.setWeatherParameters(ServerLevel.RAIN_DELAY.sample(serverLevel.getRandom()), 0, false, false);
*///?}
        server.setDifficulty(Difficulty.EASY, true);
    }
}
