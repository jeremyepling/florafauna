package net.j40climb.florafauna.playtest;

import net.minecraft.server.MinecraftServer;
//? if neoforge {
import net.j40climb.florafauna.FloraFauna;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
//?}

/** Let this target's dedicated server write one native world for the two self-contained plots. */
//? if neoforge {
@EventBusSubscriber(modid = FloraFauna.MOD_ID)
//?}
public final class IntegrationSeed {
    private IntegrationSeed() {}

    //? if neoforge {
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) { check(event.getServer()); }
    //?}

    static void check(MinecraftServer server) {
        if ("true".equals(System.clearProperty("florafauna.integrationSeed"))) {
            server.halt(false);
        }
    }
}
