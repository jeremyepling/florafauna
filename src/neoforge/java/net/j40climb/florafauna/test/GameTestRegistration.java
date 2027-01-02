package net.j40climb.florafauna.test;

import java.util.Arrays;
import net.j40climb.florafauna.FloraFauna;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

//? if >=26.1 {
@EventBusSubscriber(modid = FloraFauna.MOD_ID)
//?} else {
/*@EventBusSubscriber(modid = FloraFauna.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
*///?}
public final class GameTestRegistration {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        var namespaces = System.getProperty("neoforge.enabledGameTestNamespaces", "").split(",");
        if (!Arrays.asList(namespaces).contains(FloraFauna.MOD_ID)) return;
        //? if >=26.1 {
        FloraFaunaGameTests.registerTests(event);
        //?} else {
        /*event.register(LegacyGameTests.class);
        *///?}
    }
}
