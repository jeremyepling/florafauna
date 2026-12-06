package net.j40climb.florafauna.test;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;

@FunctionalInterface
interface GameTestRegistrar {
    void register(String name, Identifier structure, int timeout, int setupTicks, Consumer<GameTestHelper> test);

    default void test(String name, Consumer<GameTestHelper> test) {
        register(name, Identifier.withDefaultNamespace("empty"), 100, 0, test);
    }

    default void structure(String name, Identifier structure, int timeout, Consumer<GameTestHelper> test) {
        register(name, structure, timeout, 20, test);
    }
}
