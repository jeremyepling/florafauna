package net.j40climb.florafauna.common.symbiote.abilities;

import io.netty.buffer.ByteBuf;
import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
//? if neoforge {
import net.neoforged.neoforge.network.handling.IPayloadContext;
//?} else {
/*import net.j40climb.florafauna.platform.network.IPayloadContext;
*///?}

import java.util.Map;
import java.util.WeakHashMap;

public enum DashPayload implements CustomPacketPayload {
    INSTANCE;

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final boolean TRACE = Boolean.getBoolean("florafauna.traceDash")
            || System.getProperty("florafauna.gameTestXmlReport") != null
            || System.getProperty("fabric-api.gametest") != null
            || System.getProperty("florafauna.legacyGameTestReport") != null;
    private static final Map<ServerPlayer, Launch> LAUNCHES = new WeakHashMap<>();

    // A grounded player can keep reporting their old position until the impulse reaches the client.
    private static final class Launch {
        private static final int TAKEOFF_TIMEOUT = 20;
        // Allow three slowing steps across a ledge and one tick for the first downward movement.
        private static final int COAST_TICKS = 4;
        private static final double MIN_DASH_STEP = 0.75;

        private final int startTick;
        private final Vec3 direction;
        private Vec3 lastPosition;
        private int takeoffThrough;
        private boolean airborne;

        Launch(ServerPlayer player, Vec3 direction) {
            this.direction = direction;
            startTick = player.tickCount;
            takeoffThrough = startTick + 1;
            lastPosition = player.position();
            airborne = !player.onGround();
        }

        private boolean trackTakeoff(ServerPlayer player, boolean onGround) {
            if (player.tickCount - startTick > TAKEOFF_TIMEOUT) return false;
            // After the initial two ticks, require a burst in the dash direction. A horizontal
            // dash can travel along the ground before carrying the player over a ledge.
            Vec3 step = player.position().subtract(lastPosition);
            lastPosition = player.position();
            double projected = step.dot(direction);
            if (projected >= MIN_DASH_STEP) {
                takeoffThrough = player.tickCount + COAST_TICKS;
            }
            if (TRACE) LOGGER.info("Dash tick={} ground={} dy={} projected={} takeoffThrough={}",
                    player.tickCount, onGround, step.y, projected, takeoffThrough);
            // A level burst can briefly report no floor contact without actually leaving the floor.
            if (onGround || step.y == 0.0) return true;
            airborne = player.tickCount <= takeoffThrough;
            if (TRACE) LOGGER.info("Dash tick={} airborne={}", player.tickCount, airborne);
            return airborne;
        }
    }

    public static final Type<DashPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(FloraFauna.MOD_ID, "dash_payload"));
    public static final StreamCodec<ByteBuf, DashPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    public static void onServerReceived(DashPayload data, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            dash(player);
        }
    }

    public static void dash(ServerPlayer player) {
        PlayerSymbioteData symbiote = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
        if (!symbiote.symbioteState().areAbilitiesActive() || !symbiote.dash()) {
            return;
        }
        // A turn packet can precede the next head rotation sync in Player.aiStep.
        Vec3 direction = player.getLookAngle();
        player.setDeltaMovement(direction.scale(3.0));
        if (TRACE) LOGGER.info("Dash tick={} yaw={} head={} impulse={}",
                player.tickCount, player.getYRot(), player.getYHeadRot(), player.getDeltaMovement());
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.resetFallDistance();
        LAUNCHES.put(player, new Launch(player, direction));
    }

    /** A grounded packet sent before the impulse arrives cannot spend the landing. */
    public static boolean consumeLanding(ServerPlayer player, boolean onGround) {
        Launch launch = LAUNCHES.get(player);
        if (launch == null) return false;
        if (!launch.airborne) {
            if (!launch.trackTakeoff(player, onGround)) {
                LAUNCHES.remove(player);
                if (TRACE) LOGGER.info("Dash tick={} takeoff expired", player.tickCount);
            }
            return false;
        }
        boolean consumed = onGround && LAUNCHES.remove(player) != null;
        if (TRACE && consumed) LOGGER.info("Dash tick={} landing consumed", player.tickCount);
        return consumed;
    }

    public static void expireLanding(ServerPlayer player) {
        Launch launch = LAUNCHES.get(player);
        if (launch == null) return;
        if (player.isInLiquid() || player.onClimbable() || player.isPassenger() || player.getAbilities().flying
                || player.tickCount - launch.startTick > 1200
                || (launch.airborne ? player.onGround() : !launch.trackTakeoff(player, player.onGround()))) {
            LAUNCHES.remove(player);
            if (TRACE) LOGGER.info("Dash tick={} landing expired", player.tickCount);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
