package net.j40climb.florafauna.common.symbiote.voice;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.j40climb.florafauna.common.symbiote.observation.ObservationCategory;
import org.junit.jupiter.api.Test;

import static net.j40climb.florafauna.common.symbiote.voice.VoiceTier.*;
import static org.junit.jupiter.api.Assertions.*;

class VoiceCooldownStateTest {
    @Test void savedBreakthroughKeepsItsLockoutAcrossCategories() {
        var state = VoiceCooldownState.DEFAULT.afterSpeaking(TIER_2_BREAKTHROUGH, ObservationCategory.SLEEP, 42);
        var saved = VoiceCooldownState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        var restored = VoiceCooldownState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(state, restored);
        long resume = 42 + POST_TIER2_LOCKOUT_TICKS;
        assertFalse(restored.canSpeak(TIER_1_AMBIENT, ObservationCategory.FALL_DAMAGE, resume - 1));
        assertTrue(restored.canSpeak(TIER_1_AMBIENT, ObservationCategory.FALL_DAMAGE, resume));
    }

    @Test void clientReceivesCategoryAndTierCooldownsIncludingTheFirstTick() {
        var first = VoiceCooldownState.DEFAULT;
        assertTrue(first.canSpeak(TIER_1_AMBIENT, ObservationCategory.SLEEP, 0));
        var state = first.afterSpeaking(TIER_1_AMBIENT, ObservationCategory.SLEEP, 0);
        var buffer = Unpooled.buffer();
        try {
            VoiceCooldownState.STREAM_CODEC.encode(buffer, state);
            var copy = VoiceCooldownState.STREAM_CODEC.decode(buffer);
            assertEquals(state, copy);
            assertFalse(buffer.isReadable());
            long resume = TIER_1_AMBIENT.getGlobalCooldownTicks();
            assertFalse(copy.canSpeak(TIER_1_AMBIENT, ObservationCategory.FALL_DAMAGE, resume - 1));
            assertTrue(copy.canSpeak(TIER_1_AMBIENT, ObservationCategory.FALL_DAMAGE, resume));
            assertTrue(first.categoryLastSpokeTick().isEmpty());
        } finally {
            buffer.release();
        }
    }
}
