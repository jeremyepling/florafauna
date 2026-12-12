package net.j40climb.florafauna.test;

import net.j40climb.florafauna.Config;
import net.j40climb.florafauna.common.block.mobtransport.MobTransferData;
import net.j40climb.florafauna.common.block.mobtransport.MobCaptureEligibility;
import net.j40climb.florafauna.common.block.mobtransport.MobInputLinkingState;
import net.j40climb.florafauna.common.mobsymbiote.MobSymbioteHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.server.level.ServerPlayer;
import net.j40climb.florafauna.common.block.mobtransport.CapturedMobTicket;
import net.j40climb.florafauna.common.block.mobtransport.MobInputBlockEntity;
import net.j40climb.florafauna.common.block.mobtransport.MobOutputBlockEntity;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.j40climb.florafauna.common.util.EntityPersistence;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;
//? if <26.3 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
//? if >1.21.1 {
import net.minecraft.world.level.ServerExplosion;
//?}
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
//? if neoforge {
import net.neoforged.bus.api.EventPriority;
//?}
//? if neoforge {
import net.neoforged.neoforge.common.NeoForge;
//?}
//? if neoforge {
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
//?}

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static net.j40climb.florafauna.test.FloraFaunaGameTests.createTestPlayer;
import static net.j40climb.florafauna.test.FloraFaunaGameTests.SMALL_TEST_ROOM;

final class MobTransportReleaseGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);

    static void register(GameTestRegistrar tests) {
        tests.structure("mob_input_rejects_dying_slime", SMALL_TEST_ROOM, 100, MobTransportReleaseGameTests::dyingSlime);
        tests.structure("mob_output_cross_dimension_uuid_conflict", SMALL_TEST_ROOM, 100, MobTransportReleaseGameTests::uuidConflict);
        tests.structure("mob_output_obstructed_exit", SMALL_TEST_ROOM, 100, MobTransportReleaseGameTests::obstructedExit);
        tests.structure("mob_output_saturation", SMALL_TEST_ROOM, 100, MobTransportReleaseGameTests::saturation);
        tests.structure("mob_output_retry_fairness", SMALL_TEST_ROOM, 100, MobTransportReleaseGameTests::fairRetry);
        tests.structure("mob_output_direct_removal", SMALL_TEST_ROOM, 100, MobTransportReleaseGameTests::directRemoval);
        tests.structure("mob_input_stale_link", SMALL_TEST_ROOM, 100, MobTransportReleaseGameTests::staleLink);
        tests.structure("mob_output_retries_canceled_spawn", SMALL_TEST_ROOM, 100, MobTransportReleaseGameTests::regularRetry);
        tests.structure("mob_output_retains_failed_release_during_break", SMALL_TEST_ROOM, 100, h -> breakRetry(h, false));
        tests.structure("mob_input_retains_failed_release_during_break", SMALL_TEST_ROOM, 100, h -> breakRetry(h, true));
        tests.structure("mob_output_explosion_release_retry", SMALL_TEST_ROOM, 100, h -> explosionRetry(h, false));
        tests.structure("mob_input_explosion_release_retry", SMALL_TEST_ROOM, 100, h -> explosionRetry(h, true));
    }

    private static CapturedMobTicket cow(GameTestHelper h, UUID id, long readyAt) {
        var level = h.getLevel();
        var cow = EntityType.COW.create(level, EntitySpawnReason.TRIGGERED);
        cow.setUUID(id);
        cow.setCustomName(Component.literal("Passenger"));
        var tag = EntityPersistence.save(cow);
        return CapturedMobTicket.create(EntityType.COW, tag, 0, readyAt, h.absolutePos(CENTER), level.dimension());
    }

    private static Runnable cancelPassenger(GameTestHelper h, UUID id) {
        //? if neoforge {
        Consumer<EntityJoinLevelEvent> cancel = event -> {
            if (event.getLevel() == h.getLevel() && id.equals(event.getEntity().getUUID())) {
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, EntityJoinLevelEvent.class, cancel);
        return () -> NeoForge.EVENT_BUS.unregister(cancel);
        //?} else {
        /*return net.j40climb.florafauna.test.fabric.FabricSpawnVeto.block(h.getLevel(), id);
        *///?}
    }

    private static void dyingSlime(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_INPUT.get());
        h.setBlock(CENTER.east(3), FloraFaunaRegistry.MOB_OUTPUT.get());
        var level = h.getLevel();
        var input = h.getBlockEntity(CENTER, MobInputBlockEntity.class);
        var output = h.getBlockEntity(CENTER.east(3), MobOutputBlockEntity.class);
        input.pairWithOutput(output.getBlockPos());
        var slime = h.spawn(EntityType.SLIME, CENTER.above());
        slime.setSize(4, true);
        MobSymbioteHelper.applyMobSymbioteLevel1(slime, level.getGameTime());
        require(h, MobCaptureEligibility.isEligible(slime, level.getGameTime()), "Healthy bonded slime was ineligible");
        slime.setHealth(0);
        input.tick(level, input.getBlockPos(), input.getBlockState());
        require(h, !slime.isRemoved() && !MobCaptureEligibility.isEligible(slime, level.getGameTime())
                        && input.getBuffer().isEmpty() && output.getPendingReleaseCount() == 0
                        && !MobTransferData.get(level).contains(slime.getUUID()),
                "Dying slime was captured before its normal split");
        h.succeed();
    }

    private static void retry(MobOutputBlockEntity output, GameTestHelper h) {
        for (int i = 0; i < Config.releaseCheckIntervalTicks; i++) {
            output.tick(h.getLevel(), output.getBlockPos(), output.getBlockState());
        }
    }

    private static void uuidConflict(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_OUTPUT.get());
        var level = h.getLevel();
        var serverLevel = level.getServer().getLevel(Level.END);
        require(h, serverLevel != null && serverLevel != level, "Expected a separate End level");
        // Allow the disposable End chunk to enter entity tracking without a persistent force-load ticket.
        serverLevel.getChunk(0, 0);
        h.runAfterDelay(1, () -> {
            var output = h.getBlockEntity(CENTER, MobOutputBlockEntity.class);
            var data = MobTransferData.get(level);
            var conflict = EntityType.COW.create(serverLevel, EntitySpawnReason.TRIGGERED);
            UUID id = conflict.getUUID();
            conflict.setPos(0.5, 100, 0.5);
            var exit = new AABB(output.getBlockPos().above()).inflate(1);
            try {
                require(h, output.acceptTicket(cow(h, id, 0)), "Could not queue original passenger");
                require(h, serverLevel.addFreshEntity(conflict) && serverLevel.getEntity(id) == conflict && conflict.isAlive(),
                        "Duplicate UUID not visible in the End before release");
                retry(output, h);
                require(h, serverLevel.getEntity(id) == conflict && conflict.isAlive() && level.getEntity(id) == null
                                && level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, exit).isEmpty()
                                && data.contains(id) && output.getPendingReleaseCount() == 1,
                        "Live UUID in another dimension did not defer delivery with one ticket");
                conflict.discard();
                require(h, serverLevel.getEntity(id) == null, "Conflicting UUID was not removed");
                retry(output, h);
                var released = level.getEntity(id);
                require(h, released != null && released.isAlive() && Component.literal("Passenger").equals(released.getCustomName())
                                && !data.contains(id) && output.getPendingReleaseCount() == 0,
                        "Clearing the conflict did not deliver and retire the original passenger");
                retry(output, h);
                var occupants = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, exit);
                require(h, occupants.size() == 1 && occupants.getFirst() == released && level.getEntity(id) == released
                                && serverLevel.getEntity(id) == null && !data.contains(id) && output.getPendingReleaseCount() == 0,
                        "Another release interval duplicated or replaced the original passenger");
            } finally {
                if (!conflict.isRemoved()) conflict.discard();
                var passenger = level.getEntity(id);
                if (passenger != null) passenger.discard();
            }
            h.succeed();
        });
    }

    private static void obstructedExit(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_OUTPUT.get());
        h.setBlock(CENTER.above(2), Blocks.STONE);
        var output = h.getBlockEntity(CENTER, MobOutputBlockEntity.class);
        var level = h.getLevel();
        UUID id = UUID.randomUUID();
        require(h, output.acceptTicket(cow(h, id, 0)), "Output rejected fixture cow");
        output.tick(level, output.getBlockPos(), output.getBlockState());
        require(h, level.getEntity(id) == null && output.getPendingReleaseCount() == 1,
                "Adult cow released into one-block headroom");
        h.setBlock(CENTER.above(2), Blocks.AIR);
        retry(output, h);
        var released = level.getEntity(id);
        require(h, released != null && released.isAlive() && output.getPendingReleaseCount() == 0
                        && !MobTransferData.get(level).contains(id), "Cleared exit failed to release original cow");
        h.startSequence().thenIdle(5).thenExecute(() -> require(h,
                level.getEntity(id) == released && released instanceof net.minecraft.world.entity.LivingEntity living
                        && living.getHealth() == living.getMaxHealth(), "Released cow took damage or disappeared")).thenSucceed();
    }

    private static void saturation(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_OUTPUT.get());
        var output = h.getBlockEntity(CENTER, MobOutputBlockEntity.class);
        var level = h.getLevel();
        List<UUID> accepted = new ArrayList<>();
        for (int i = 0; i < MobTransferData.OUTPUT_CAPACITY; i++) {
            var id = UUID.randomUUID();
            require(h, output.acceptTicket(cow(h, id, 0)), "Rejected passenger before reaching output capacity");
            accepted.add(id);
        }
        UUID excess = UUID.randomUUID();
        require(h, !output.acceptTicket(cow(h, excess, 0)) && !MobTransferData.get(level).contains(excess)
                        && output.getPendingReleaseCount() == accepted.size(),
                "Full output consumed an excess ticket");
        for (var id : accepted) {
            retry(output, h);
            require(h, level.getEntity(id) != null && !MobTransferData.get(level).contains(id),
                    "Draining full output lost passenger " + id);
            level.getEntity(id).discard();
        }
        require(h, output.getPendingReleaseCount() == 0, "Drained output retained tickets");
        h.succeed();
    }

    private static void fairRetry(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_OUTPUT.get());
        var output = h.getBlockEntity(CENTER, MobOutputBlockEntity.class);
        var level = h.getLevel();
        UUID blocked = UUID.randomUUID();
        UUID next = UUID.randomUUID();
        require(h, output.acceptTicket(cow(h, blocked, 0)) && output.acceptTicket(cow(h, next, 0)),
                "Output did not accept two distinct tickets");
        require(h, !output.acceptTicket(cow(h, blocked, 0)), "Same UUID accepted twice");
        var veto = cancelPassenger(h, blocked);
        try {
            output.tick(level, output.getBlockPos(), output.getBlockState());
            require(h, level.getEntity(next) == null && output.getPendingReleaseCount() == 2,
                    "Output retried multiple passengers in a single interval");
            retry(output, h);
            require(h, level.getEntity(next) != null && level.getEntity(blocked) == null && output.getPendingReleaseCount() == 1,
                    "A rejected UUID starved the next eligible passenger");
        } finally {
            veto.run();
        }
        retry(output, h);
        require(h, level.getEntity(blocked) != null && output.getPendingReleaseCount() == 0,
                "Deferred passenger did not release once the veto cleared");
        h.succeed();
    }

    private static void directRemoval(GameTestHelper h) {
        h.setBlock(CENTER.below(), Blocks.STONE);
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_OUTPUT.get());
        var output = h.getBlockEntity(CENTER, MobOutputBlockEntity.class);
        var level = h.getLevel();
        var data = MobTransferData.get(level);
        UUID id = UUID.randomUUID();
        require(h, output.acceptTicket(cow(h, id, 0)), "Output rejected fixture cow");
        var veto = cancelPassenger(h, id);
        try {
            level.destroyBlock(output.getBlockPos(), false);
            data.recoverOrphans(level);
            require(h, level.isEmptyBlock(output.getBlockPos()) && level.getEntity(id) == null && data.contains(id),
                    "Direct removal lost a vetoed passenger");
        } finally {
            veto.run();
        }
        h.startSequence().thenWaitUntil(() -> require(h, level.getEntity(id) != null && !data.contains(id)
                        && Component.literal("Passenger").equals(level.getEntity(id).getCustomName()),
                "No automatic recovery of orphaned passenger")).thenSucceed();
    }

    private static void useOutput(GameTestHelper h, ServerPlayer player, BlockPos pos) {
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);
        h.getLevel().getBlockState(pos).useItemOn(ItemStack.EMPTY, h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }

    private static void staleLink(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_INPUT.get());
        h.setBlock(CENTER.east(), FloraFaunaRegistry.MOB_OUTPUT.get());
        h.setBlock(CENTER.south(), FloraFaunaRegistry.MOB_OUTPUT.get());
        var input = h.getBlockEntity(CENTER, MobInputBlockEntity.class);
        var first = h.getBlockEntity(CENTER.east(), MobOutputBlockEntity.class);
        var second = h.getBlockEntity(CENTER.south(), MobOutputBlockEntity.class);
        var a = createTestPlayer(h);
        var b = createTestPlayer(h);
        try {
            MobInputLinkingState.setLinkingFrom(a, input.getBlockPos());
            MobInputLinkingState.setLinkingFrom(b, input.getBlockPos());
            useOutput(h, a, first.getBlockPos());
            useOutput(h, b, second.getBlockPos());
            require(h, first.getBlockPos().equals(input.getPairedOutputPos()) && first.getInputCount() == 1
                            && second.getInputCount() == 0, "Stale selection redirected a committed route");
            input.unpairOutput();
            MobInputLinkingState.setLinkingFrom(b, input.getBlockPos());
            h.getLevel().destroyBlock(input.getBlockPos(), false);
            h.setBlock(CENTER, FloraFaunaRegistry.MOB_INPUT.get());
            useOutput(h, b, second.getBlockPos());
            require(h, !h.getBlockEntity(CENTER, MobInputBlockEntity.class).isPaired() && second.getInputCount() == 0,
                    "Stale selection paired a replacement input");
        } finally {
            MobInputLinkingState.onLogout(a);
            MobInputLinkingState.onLogout(b);
        }
        h.succeed();
    }

    private static void regularRetry(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_OUTPUT.get());
        var level = h.getLevel();
        var output = h.getBlockEntity(CENTER, MobOutputBlockEntity.class);
        UUID id = UUID.randomUUID();
        output.acceptTicket(cow(h, id, level.getGameTime()));
        var listener = cancelPassenger(h, id);
        try {
            output.tick(level, output.getBlockPos(), output.getBlockState());
            require(h, output.getPendingReleaseCount() == 1 && level.getEntity(id) == null,
                    "Rejected spawn removed the ticket");
        } finally {
            listener.run();
        }
        for (int i = 0; i < Config.releaseCheckIntervalTicks; i++) {
            output.tick(level, output.getBlockPos(), output.getBlockState());
        }
        var released = level.getEntity(id);
        require(h, output.getPendingReleaseCount() == 0 && released != null
                && Component.literal("Passenger").equals(released.getCustomName()), "Retry lost the original passenger");
        h.succeed();
    }

    private static void breakRetry(GameTestHelper h, boolean breakInput) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_INPUT.get());
        h.setBlock(CENTER.east(), FloraFaunaRegistry.MOB_OUTPUT.get());
        var level = h.getLevel();
        var input = h.getBlockEntity(CENTER, MobInputBlockEntity.class);
        var output = h.getBlockEntity(CENTER.east(), MobOutputBlockEntity.class);
        input.pairWithOutput(output.getBlockPos());
        BlockEntity transport = breakInput ? input : output;
        var player = createTestPlayer(h);
        player.setGameMode(GameType.SURVIVAL);
        UUID first = UUID.randomUUID();
        UUID blocked = UUID.randomUUID();
        for (UUID id : new UUID[]{first, blocked}) {
            var ticket = cow(h, id, Long.MAX_VALUE);
            if (breakInput) {
                input.getBuffer().add(ticket);
            } else {
                output.acceptTicket(ticket);
            }
        }
        var listener = cancelPassenger(h, blocked);
        try {
            player.gameMode.destroyBlock(transport.getBlockPos());
            require(h, level.getBlockEntity(transport.getBlockPos()) == transport, "Removed the block holding a rejected spawn");
            int waiting = breakInput ? input.getBuffer().size() : output.getPendingReleaseCount();
            require(h, waiting == 1 && level.getEntity(first) != null && level.getEntity(blocked) == null,
                    "Partial release lost a ticket or kept a completed ticket");
            require(h, input.isPaired() && output.getInputCount() == 1, "Failed break canceled a pairing");
        } finally {
            listener.run();
        }
        var firstEntity = level.getEntity(first);
        player.gameMode.destroyBlock(transport.getBlockPos());
        require(h, level.isEmptyBlock(transport.getBlockPos()) && level.getEntity(first) == firstEntity
                && level.getEntity(blocked) != null, "Retry failed to remove the block and release exactly the remaining passenger");
        require(h, !input.isPaired() && output.getInputCount() == 0, "Successful break left a pairing");
        h.succeed();
    }

    private static void explosionRetry(GameTestHelper h, boolean hitInput) {
        h.setBlock(CENTER, FloraFaunaRegistry.MOB_INPUT.get());
        h.setBlock(CENTER.east(), FloraFaunaRegistry.MOB_OUTPUT.get());
        var level = h.getLevel();
        var input = h.getBlockEntity(CENTER, MobInputBlockEntity.class);
        var output = h.getBlockEntity(CENTER.east(), MobOutputBlockEntity.class);
        input.pairWithOutput(output.getBlockPos());
        BlockEntity target = hitInput ? input : output;
        BlockPos pos = target.getBlockPos();
        UUID first = UUID.randomUUID();
        UUID blocked = UUID.randomUUID();
        for (UUID id : new UUID[]{first, blocked}) {
            var ticket = cow(h, id, Long.MAX_VALUE);
            if (hitInput) input.getBuffer().add(ticket);
            else output.acceptTicket(ticket);
        }

        List<ItemStack> drops = new ArrayList<>();
        explosionHit(h, pos, Explosion.BlockInteraction.TRIGGER_BLOCK, drops);
        require(h, level.getBlockEntity(pos) == target && drops.isEmpty() && level.getEntity(first) == null
                && level.getEntity(blocked) == null && input.isPaired(), "Trigger-only blast disturbed transport");

        var veto = cancelPassenger(h, blocked);
        try {
            explosionHit(h, pos, Explosion.BlockInteraction.DESTROY_WITH_DECAY, drops);
            int waiting = hitInput ? input.getBuffer().size() : output.getPendingReleaseCount();
            require(h, level.getBlockEntity(pos) == target && waiting == 1 && drops.isEmpty()
                    && level.getEntity(first) != null && level.getEntity(blocked) == null && input.isPaired(),
                    "Destructive blast lost custody, pairing or emitted loot after a rejected spawn");
        } finally {
            veto.run();
        }

        var firstEntity = level.getEntity(first);
        var expectedItem = target.getBlockState().getBlock().asItem();
        explosionHit(h, pos, Explosion.BlockInteraction.DESTROY, drops);
        require(h, level.isEmptyBlock(pos) && drops.size() == 1 && drops.getFirst().is(expectedItem)
                && drops.getFirst().getCount() == 1 && level.getEntity(first) == firstEntity && level.getEntity(blocked) != null,
                "Blast retry failed to release the remaining mob and drop one transport block");
        require(h, !input.isPaired() && output.getInputCount() == 0, "Blast left a stale pairing");
        h.succeed();
    }

    private static void explosionHit(GameTestHelper h, BlockPos pos, Explosion.BlockInteraction mode, List<ItemStack> drops) {
        var level = h.getLevel();
//? if >1.21.1 {
        var blast = new ServerExplosion(level, null, null, null, Vec3.atCenterOf(pos), 1, false, mode);
//?} else {
/*        var blast = new Explosion(level, null, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 1, false, mode);
*///?}
        level.getBlockState(pos).onExplosionHit(level, pos, blast, (stack, at) -> drops.add(stack));
    }

    private static void require(GameTestHelper h, boolean condition, String message) {
        if (!condition) throw h.assertionException(message);
    }
}
