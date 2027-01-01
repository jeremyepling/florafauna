package net.j40climb.florafauna.test;

import com.mojang.logging.LogUtils;
import net.j40climb.florafauna.Config;
import net.j40climb.florafauna.common.block.cocoonchamber.CocoonRespawnHandler;
import net.j40climb.florafauna.common.block.containmentchamber.ContainmentChamberBlockEntity;
import net.j40climb.florafauna.common.block.containmentchamber.ContainmentChamberMenu;
import net.j40climb.florafauna.common.block.iteminput.fieldrelay.FieldRelayBlockEntity;
import net.j40climb.florafauna.common.block.mininganchor.pod.Tier1PodBlockEntity;
import net.j40climb.florafauna.common.block.vacuum.BlockDropData;
import net.j40climb.florafauna.common.block.vacuum.ItemBuffer;
import net.j40climb.florafauna.platform.AttachmentAccess;
import net.j40climb.florafauna.common.block.husk.HuskBlock;
import net.j40climb.florafauna.common.block.husk.HuskRecovery;
import net.j40climb.florafauna.common.block.husk.HuskRecoveryService;
import net.j40climb.florafauna.common.block.husk.HuskBlockEntity;
import net.j40climb.florafauna.common.block.husk.HuskPlacementHelper;
import net.j40climb.florafauna.common.block.husk.HuskDeathHandler;
import net.j40climb.florafauna.common.block.husk.HuskType;
import net.j40climb.florafauna.common.block.iteminput.rootiteminput.ItemInputBlockEntity;
import net.j40climb.florafauna.common.block.iteminput.storageanchor.StorageAnchorBlockEntity;
import net.j40climb.florafauna.common.block.mininganchor.Tier1MiningAnchorBlockEntity;
import net.j40climb.florafauna.common.block.mininganchor.pod.Tier2PodBlockEntity;
import net.j40climb.florafauna.common.block.vacuum.ClaimedItemData;
import net.j40climb.florafauna.common.symbiote.abilities.DashPayload;
import net.j40climb.florafauna.common.symbiote.abilities.SymbioteAbilityEvents;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.common.symbiote.data.SymbioteState;
import net.j40climb.florafauna.common.symbiote.observation.ChaosSuppressor;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantments;
import net.j40climb.florafauna.common.symbiote.onboarding.SymbioteOnboarding;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
//? if neoforge {
import net.neoforged.neoforge.common.NeoForge;
//?}
//? if neoforge {
import net.neoforged.neoforge.common.damagesource.DamageContainer;
//?}
//? if neoforge {
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
//?}
//? if neoforge {
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
//?}
//? if neoforge {
import net.neoforged.neoforge.transfer.item.ItemResource;
//?} else {
/*import net.j40climb.florafauna.platform.transfer.item.ItemResource;
*///?}
//? if neoforge {
import net.neoforged.neoforge.transfer.transaction.Transaction;
//?} else {
/*import net.j40climb.florafauna.platform.transfer.transaction.Transaction;
*///?}

import static net.j40climb.florafauna.test.FloraFaunaGameTests.createTestPlayer;
import static net.j40climb.florafauna.test.FloraFaunaGameTests.SMALL_TEST_ROOM;

final class StorageRecoveryGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);

    static void register(GameTestRegistrar tests) {
        tests.structure("cocoon_respects_newer_dimension", SMALL_TEST_ROOM, 100, StorageRecoveryGameTests::changedSpawn);
        tests.test("containment_replacement_invalidates_menu", StorageRecoveryGameTests::staleMenu);
        tests.test("intake_and_relay_nonplayer_removal", StorageRecoveryGameTests::intakeRemoval);
        tests.test("intake_capacity_shrink_twice", StorageRecoveryGameTests::capacityShrink);
        tests.test("intake_escaped_legacy_claim", StorageRecoveryGameTests::escapedClaim);
        tests.structure("pod_nonplayer_removal_preserves_replacement", SMALL_TEST_ROOM, 100, StorageRecoveryGameTests::podRemoval);
        tests.test("pod_transactions", StorageRecoveryGameTests::podTransactions);
        tests.test("intake_claim_overflow", StorageRecoveryGameTests::intakeClaimOverflow);
        tests.structure("intake_rejects_replacement_anchor", SMALL_TEST_ROOM, 100, StorageRecoveryGameTests::replacedAnchor);
        tests.structure("intake_named_partial_delivery", SMALL_TEST_ROOM, 100, StorageRecoveryGameTests::namedDelivery);
        tests.test("intake_budgets", StorageRecoveryGameTests::intakeBudgets);
        tests.test("sealed_anchor_preserves_drop", StorageRecoveryGameTests::sealedAnchor);
        tests.structure("anchor_distinguishes_mining_from_berry_harvest", SMALL_TEST_ROOM, 100,
                StorageRecoveryGameTests::blockDropOrigin);
        tests.structure("shared_pollen_grants_first_contact", SMALL_TEST_ROOM, 100, StorageRecoveryGameTests::sharedPollen);
        tests.structure("husk_old_remainder_cannot_restore_new_death", SMALL_TEST_ROOM, 100, StorageRecoveryGameTests::repeatDeath);
        tests.structure("husk_respects_inventory_rules", SMALL_TEST_ROOM, 100, StorageRecoveryGameTests::inventoryRules);
        tests.test("husk_partial_recovery", StorageRecoveryGameTests::partialRecovery);
        tests.test("husk_rejects_visitor_mining", StorageRecoveryGameTests::huskOwnership);
        tests.test("void_husk_returns_to_cocoon_dimension", StorageRecoveryGameTests::voidHusk);
        tests.test("failed_husk_placement_keeps_inventory", StorageRecoveryGameTests::failedPlacement);
        tests.test("husk_death_veto_preserves_inventory", StorageRecoveryGameTests::deathVeto);
        tests.test("dash_requires_active_grant", StorageRecoveryGameTests::dashGrant);
        tests.test("dash_safe_landing", StorageRecoveryGameTests::dashSafeLanding);
        tests.test("one_observation_per_damage_event", StorageRecoveryGameTests::damageObservations);
        tests.test("player_fall_damage_uses_symbiote_ability", StorageRecoveryGameTests::fallDamage);
        tests.test("containment_shift_click_preserves_counted_stacks", StorageRecoveryGameTests::containmentShiftClick);
    }

    private static ItemStack namedCopper(int count) {
        var stack = new ItemStack(Items.COPPER_INGOT, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Counted copper"));
        return stack;
    }

    private static void expectCopperDrops(GameTestHelper h, BlockPos pos, int expected) {
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
                item -> item.getItem().is(Items.COPPER_INGOT));
        require(h, drops.stream().allMatch(item -> ItemStack.isSameItemSameComponents(item.getItem(), namedCopper(1)))
                        && drops.stream().mapToInt(item -> item.getItem().getCount()).sum() == expected,
                "Expected exactly " + expected + " named copper in world drops");
    }

    private static void staleMenu(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.SYMBIOTE_CONTAINMENT_CHAMBER.get());
        var original = h.getBlockEntity(CENTER, ContainmentChamberBlockEntity.class);
        var pos = original.getBlockPos();
        var viewer = createTestPlayer(h);
        viewer.setPos(Vec3.atCenterOf(pos.above()));
        var breaker = createTestPlayer(h);
        breaker.setGameMode(GameType.SURVIVAL);
        original.handler.set(1, ItemResource.of(namedCopper(1)), 12);
        var menu = new ContainmentChamberMenu(1, viewer.getInventory(), original,
                new net.minecraft.world.inventory.SimpleContainerData(2));
        require(h, menu.stillValid(viewer), "Original menu unusable");
        require(h, breaker.gameMode.destroyBlock(pos), "Second player could not remove chamber");
        h.setBlock(CENTER, FloraFaunaRegistry.SYMBIOTE_CONTAINMENT_CHAMBER.get());
        var replacement = h.getBlockEntity(CENTER, ContainmentChamberBlockEntity.class);
        viewer.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT, 7));
        require(h, replacement != original && !menu.stillValid(viewer), "Same-position replacement revived menu");
        require(h, menu.quickMoveStack(viewer, 37).isEmpty() && menu.quickMoveStack(viewer, 0).isEmpty(),
                "Stale menu accepted a withdrawal or deposit");
        require(h, viewer.getInventory().countItem(Items.COPPER_INGOT) == 0
                        && breaker.getInventory().countItem(Items.COPPER_INGOT) == 0 && menu.getCarried().isEmpty()
                        && viewer.getInventory().countItem(Items.IRON_INGOT) == 7
                        && original.handler.getAmountAsInt(1) == 0 && replacement.handler.getAmountAsInt(1) == 0,
                "Detached chamber retained, duplicated or stranded items");
        expectCopperDrops(h, pos, 12);
        h.succeed();
    }

    private static void intakeRemoval(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.ITEM_INPUT.get());
        h.setBlock(CENTER.east(), FloraFaunaRegistry.FIELD_RELAY.get());
        var input = h.getBlockEntity(CENTER, ItemInputBlockEntity.class);
        var relay = h.getBlockEntity(CENTER.east(), FieldRelayBlockEntity.class);
        input.getBuffer().add(namedCopper(12));
        relay.getBuffer().add(namedCopper(5));
        h.getLevel().destroyBlock(input.getBlockPos(), false);
        h.getLevel().destroyBlock(relay.getBlockPos(), false);
        require(h, input.getBuffer().isEmpty() && relay.getBuffer().isEmpty(), "Removed intake retained stock");
        expectCopperDrops(h, input.getBlockPos(), 17);
        h.succeed();
    }

    private static void podRemoval(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.TIER1_MINING_ANCHOR.get());
        var anchor = h.getBlockEntity(CENTER, Tier1MiningAnchorBlockEntity.class);
        require(h, anchor.addItems(namedCopper(17)) == 17, "Anchor could not stock a pod");
        var pos = anchor.getPodPositions().getFirst();
        var pod = (Tier1PodBlockEntity) h.getLevel().getBlockEntity(pos);
        h.getLevel().destroyBlock(pos, false);
        require(h, anchor.getPodCount() == 0 && pod.getStoredCount() == 0, "Destroyed pod retained link or stock");
        h.getLevel().setBlockAndUpdate(pos, Blocks.DIAMOND_BLOCK.defaultBlockState());
        var player = createTestPlayer(h);
        player.setGameMode(GameType.SURVIVAL);
        require(h, player.gameMode.destroyBlock(anchor.getBlockPos()) && h.getLevel().getBlockState(pos).is(Blocks.DIAMOND_BLOCK),
                "Anchor removed the replacement diamond block");
        expectCopperDrops(h, pos, 17);
        h.succeed();
    }

    private static void capacityShrink(GameTestHelper h) {
        var buffer = new ItemBuffer(4);
        buffer.setStack(0, new ItemStack(Items.STONE, 64));
        buffer.setStack(3, namedCopper(17));
        var registries = h.getLevel().registryAccess();
        for (int pass = 0; pass < 2; pass++) {
            var restored = new ItemBuffer(1);
            //? if >1.21.1 {
            var reporter = net.minecraft.util.ProblemReporter.DISCARDING;
            var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(reporter, registries);
            buffer.serialize(out);
            restored.deserialize(net.minecraft.world.level.storage.TagValueInput.create(reporter, registries, out.buildResult()));
            //?} else {
            /*var tag = new net.minecraft.nbt.CompoundTag();
            buffer.serialize(new net.j40climb.florafauna.compat.ValueOutput(tag, registries));
            restored.deserialize(new net.j40climb.florafauna.compat.ValueInput(tag, registries));
            *///?}
            var extra = namedCopper(1);
            require(h, !restored.canAccept(extra) && restored.add(extra) == 0 && ItemStack.matches(extra, namedCopper(1))
                            && restored.getTotalItemCount() == 81,
                    "Overflow became writable or lost items on reload " + pass);
            buffer = restored;
        }
        require(h, ItemStack.matches(buffer.poll(), new ItemStack(Items.STONE, 64))
                        && ItemStack.matches(buffer.poll(), namedCopper(17)) && buffer.isEmpty(),
                "Could not withdraw the original named overflow after two reloads");
        h.succeed();
    }

    private static void escapedClaim(GameTestHelper h) {
        var site = Vec3.atCenterOf(h.absolutePos(CENTER));
        var escaped = new ItemEntity(h.getLevel(), site.x, site.y, site.z, namedCopper(17));
        var distant = h.absolutePos(CENTER).east(128);
        AttachmentAccess.set(escaped, FloraFaunaRegistry.CLAIMED_ITEM_DATA,
                ClaimedItemData.create(distant, h.getLevel().getGameTime() - 100, 20));
        escaped.setPickUpDelay(Integer.MAX_VALUE);
        require(h, h.getLevel().addFreshEntity(escaped), "Legacy item failed to join the level");
        require(h, escaped.isAlive() && ItemStack.matches(escaped.getItem(), namedCopper(17))
                        && !escaped.hasPickUpDelay() && !AttachmentAccess.get(escaped, FloraFaunaRegistry.CLAIMED_ITEM_DATA).claimed(),
                "Expired claim still prevented pickup outside collector range");
        h.succeed();
    }

    private static void podTransactions(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.TIER2_POD.get());
        var pod = h.getBlockEntity(CENTER, Tier2PodBlockEntity.class);
        var handler = net.j40climb.florafauna.platform.StorageAccess.get(h.getLevel(), pod.getBlockPos(), Direction.DOWN);
        var item = ItemResource.of(Items.AMETHYST_SHARD);
        pod.addItems(new ItemStack(Items.AMETHYST_SHARD, 17));
        try (var outer = Transaction.openRoot()) {
            require(h, handler.extract(0, item, 5, outer) == 5, "Could not extract five");
            try (var inner = Transaction.open(outer)) {
                require(h, handler.insert(1, item, 5, inner) == 5, "Could not insert five");
                inner.commit();
            }
        }
        require(h, handler.getAmountAsLong(0) == 17 && handler.getAmountAsLong(1) == 0,
                "Aborted transfer changed pod contents");
        try (var outer = Transaction.openRoot()) {
            handler.extract(0, item, 5, outer);
            try (var inner = Transaction.open(outer)) {
                handler.insert(1, item, 5, inner);
            }
            outer.commit();
        }
        require(h, pod.getStoredCount() == 12 && handler.getAmountAsLong(1) == 0, "Nested abort failed");
        h.succeed();
    }

    private static ItemEntity loose(GameTestHelper h, BlockPos pos, ItemStack stack) {
        ItemEntity drop = new ItemEntity(h.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        h.getLevel().addFreshEntity(drop);
        return drop;
    }

    private static void intakeClaimOverflow(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.ITEM_INPUT.get());
        var input = h.getBlockEntity(CENTER, ItemInputBlockEntity.class);
        var buffer = input.getBuffer();
        for (int i = 1; i < buffer.getMaxStacks(); i++) {
            buffer.setStack(i, new ItemStack(Items.STONE, 64));
        }
        buffer.setStack(0, new ItemStack(Items.IRON_INGOT, 63));
        var pos = input.getBlockPos();
        var a = loose(h, pos, new ItemStack(Items.IRON_INGOT, 3));
        var b = loose(h, pos, new ItemStack(Items.IRON_INGOT, 2));
        input.tick(h.getLevel(), pos, input.getBlockState());
        require(h, buffer.getStack(0).getCount() == 64, "Expected one ingot stored");
        require(h, a.isAlive() && b.isAlive() && a.getItem().getCount() + b.getItem().getCount() == 4,
                "Expected four collectible excess ingots");
        for (ItemEntity drop : new ItemEntity[]{a, b}) {
            require(h, !net.j40climb.florafauna.platform.AttachmentAccess.get(drop, FloraFaunaRegistry.CLAIMED_ITEM_DATA).claimed() && !drop.hasPickUpDelay(),
                    "Excess ingots stayed claimed");
        }
        h.succeed();
    }

    private static void replacedAnchor(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.ITEM_INPUT.get());
        h.setBlock(CENTER.east(), FloraFaunaRegistry.STORAGE_ANCHOR.get());
        h.setBlock(CENTER.west(), Blocks.CHEST);
        var input = h.getBlockEntity(CENTER, ItemInputBlockEntity.class);
        var original = h.getBlockEntity(CENTER.east(), StorageAnchorBlockEntity.class);
        var chest = h.getBlockEntity(CENTER.west(), ChestBlockEntity.class);
        input.pairWithAnchor(original.getBlockPos());
        require(h, original.getPairedItemInputs().contains(input.getBlockPos()), "Original pairing missing");
        input.getBuffer().add(namedCopper(17));
        h.getLevel().destroyBlock(original.getBlockPos(), false);
        h.setBlock(CENTER.east(), FloraFaunaRegistry.STORAGE_ANCHOR.get());
        var replacement = h.getBlockEntity(CENTER.east(), StorageAnchorBlockEntity.class);
        require(h, replacement != original && replacement.linkContainer(chest.getBlockPos()),
                "Replacement could not link the destination chest");
        int radius = Config.collectRadius;
        try {
            Config.collectRadius = 0;
            input.tick(h.getLevel(), input.getBlockPos(), input.getBlockState());
            require(h, chest.isEmpty() && ItemStack.matches(input.getBuffer().peek(), namedCopper(17))
                            && !replacement.getPairedItemInputs().contains(input.getBlockPos()),
                    "Replacement inherited an old pairing or received its buffered copper");
            input.pairWithAnchor(replacement.getBlockPos());
            for (int i = 0; i <= Config.blockedRetryBaseTicks + Config.transferIntervalTicks; i++) {
                input.tick(h.getLevel(), input.getBlockPos(), input.getBlockState());
            }
            require(h, input.getBuffer().isEmpty() && ItemStack.matches(chest.getItem(0), namedCopper(17))
                            && chest.countItem(Items.COPPER_INGOT) == 17,
                    "Explicit re-pairing did not deliver the original seventeen named ingots exactly once");
        } finally {
            Config.collectRadius = radius;
        }
        h.succeed();
    }

    private static void namedDelivery(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.ITEM_INPUT.get());
        h.setBlock(CENTER.east(), FloraFaunaRegistry.STORAGE_ANCHOR.get());
        h.setBlock(CENTER.west(), Blocks.CHEST);
        var input = h.getBlockEntity(CENTER, ItemInputBlockEntity.class);
        var anchor = h.getBlockEntity(CENTER.east(), StorageAnchorBlockEntity.class);
        var chest = h.getBlockEntity(CENTER.west(), ChestBlockEntity.class);
        input.pairWithAnchor(anchor.getBlockPos());
        anchor.linkContainer(chest.getBlockPos());
        for (int i = 1; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
        chest.setItem(0, namedCopper(59));
        input.getBuffer().add(namedCopper(17));
        // Adjacent GameTests deliberately leave loose copper. Exercise only the preloaded source.
        int radius = Config.collectRadius;
        try {
            Config.collectRadius = 0;
            input.tick(h.getLevel(), input.getBlockPos(), input.getBlockState());
        } finally {
            Config.collectRadius = radius;
        }
        require(h, ItemStack.matches(chest.getItem(0), namedCopper(64))
                        && ItemStack.matches(input.getBuffer().peek(), namedCopper(12))
                        && input.getBuffer().getTotalItemCount() == 12,
                "Expected 64 named copper in chest and 12 in intake, got chest=" + chest.getItem(0)
                        + ", intake=" + input.getBuffer().getContentsForDrop());
        h.getLevel().destroyBlock(input.getBlockPos(), false);
        expectCopperDrops(h, input.getBlockPos(), 12);
        require(h, input.getBuffer().isEmpty() && ItemStack.matches(chest.getItem(0), namedCopper(64)),
                "Removing the intake disturbed a committed partial delivery");
        h.succeed();
    }

    private static String intakeDrop(ItemEntity drop) {
        var stack = drop.getItem();
        return "#" + drop.getId() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem())
                + " x" + stack.getCount() + " at " + drop.position();
    }

    private static void intakeBudgets(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.ITEM_INPUT.get());
        h.setBlock(CENTER.east(), FloraFaunaRegistry.STORAGE_ANCHOR.get());
        h.setBlock(CENTER.west(), Blocks.CHEST);
        var input = h.getBlockEntity(CENTER, ItemInputBlockEntity.class);
        var anchor = h.getBlockEntity(CENTER.east(), StorageAnchorBlockEntity.class);
        var chest = h.getBlockEntity(CENTER.west(), ChestBlockEntity.class);
        input.pairWithAnchor(anchor.getBlockPos());
        anchor.linkContainer(chest.getBlockPos());
        input.getBuffer().add(new ItemStack(Items.COBBLESTONE, 64));
        var drop = loose(h, input.getBlockPos(), new ItemStack(Items.IRON_INGOT, 64));
        var buffer = input.getBuffer();
        var area = new AABB(input.getBlockPos()).inflate(Config.collectRadius);
        var nearby = h.getLevel().getEntitiesOfClass(ItemEntity.class, area);
        // Preserve scan order and snapshot counts before the collector mutates the entities.
        var before = nearby.stream().map(StorageRecoveryGameTests::intakeDrop).toList();
        boolean initiallyClaimed = AttachmentAccess.has(drop, FloraFaunaRegistry.CLAIMED_ITEM_DATA)
                && AttachmentAccess.get(drop, FloraFaunaRegistry.CLAIMED_ITEM_DATA).claimed();
        LogUtils.getLogger().info("intake_budgets tick={} radius={} source={} uuid={} claimed={} delay={} before={}",
                h.getLevel().getGameTime(), Config.collectRadius, intakeDrop(drop), drop.getUUID(),
                initiallyClaimed, drop.hasPickUpDelay(), before);
        require(h, nearby.contains(drop) && drop.isAlive() && !initiallyClaimed && !drop.hasPickUpDelay()
                        && ItemStack.matches(drop.getItem(), new ItemStack(Items.IRON_INGOT, 64)),
                "Expected 64 collectible iron ingots in the intake scan");
        require(h, chest.isEmpty() && buffer.getTotalItemCount() == 64
                        && ItemStack.matches(buffer.getStack(0), new ItemStack(Items.COBBLESTONE, 64)),
                "Expected an empty chest and only 64 cobblestone in the intake");
        int oldTransfer = Config.maxItemsPerTransferTick;
        int oldCollect = Config.maxItemsPerCollect;
        try {
            Config.maxItemsPerTransferTick = 1;
            Config.maxItemsPerCollect = 3;
            input.tick(h.getLevel(), input.getBlockPos(), input.getBlockState());
        } finally {
            Config.maxItemsPerTransferTick = oldTransfer;
            Config.maxItemsPerCollect = oldCollect;
        }
        boolean claimed = AttachmentAccess.get(drop, FloraFaunaRegistry.CLAIMED_ITEM_DATA).claimed();
        var after = h.getLevel().getEntitiesOfClass(ItemEntity.class, area).stream()
                .map(StorageRecoveryGameTests::intakeDrop).toList();
        int chestTotal = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) chestTotal += chest.getItem(i).getCount();
        LogUtils.getLogger().info("intake_budgets tick={} buffer={} chestCobble={} chestTotal={} source={} alive={} claimed={} delay={} after={}",
                h.getLevel().getGameTime(), buffer.getContentsForDrop(), chest.countItem(Items.COBBLESTONE),
                chestTotal, intakeDrop(drop), drop.isAlive(), claimed, drop.hasPickUpDelay(), after);
        require(h, ItemStack.matches(buffer.getStack(0), new ItemStack(Items.COBBLESTONE, 63))
                        && chest.countItem(Items.COBBLESTONE) == 1 && chestTotal == 1,
                "Expected 63 cobblestone in the intake and one in the chest");
        require(h, ItemStack.matches(buffer.getStack(1), new ItemStack(Items.IRON_INGOT, 3)),
                "Expected three ingots immediately in slot 1, got " + buffer.getContentsForDrop());
        require(h, !claimed, "Intake retained a claim on the source ingots");
        require(h, drop.isAlive() && ItemStack.matches(drop.getItem(), new ItemStack(Items.IRON_INGOT, 61)),
                "Expected 61 loose ingots on the original source, got " + intakeDrop(drop));
        require(h, !drop.hasPickUpDelay(), "Intake left the source ingots on pickup delay");
        require(h, buffer.getTotalItemCount() == 66, "Unexpected extra items in the intake");
        h.succeed();
    }

    private static void blockDropOrigin(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos stone = CENTER.east(2);
        BlockPos bush = stone.south(2);
        h.setBlock(CENTER, FloraFaunaRegistry.TIER1_MINING_ANCHOR.get());
        h.setBlock(stone, Blocks.STONE);
        h.setBlock(bush.below(), Blocks.DIRT);
        h.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
        var player = createTestPlayer(h);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        require(h, player.gameMode.destroyBlock(h.absolutePos(stone)), "Survival stone break was rejected");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var absoluteBush = h.absolutePos(bush);
        var harvest = level.getBlockState(absoluteBush).useWithoutItem(level, player,
                new BlockHitResult(Vec3.atCenterOf(absoluteBush), Direction.UP, absoluteBush, false));
        require(h, harvest.consumesAction(), "Ripe berry harvest was rejected");

        var area = new AABB(h.absolutePos(CENTER)).inflate(5);
        var stones = level.getEntitiesOfClass(ItemEntity.class, area, item -> item.getItem().is(Items.COBBLESTONE));
        var berries = level.getEntitiesOfClass(ItemEntity.class, area, item -> item.getItem().is(Items.SWEET_BERRIES));
        require(h, stones.size() == 1 && stones.getFirst().getItem().getCount() == 1,
                "Breaking one stone did not yield exactly one cobblestone entity");
        int berryCount = berries.stream().mapToInt(item -> item.getItem().getCount()).sum();
        require(h, berryCount >= 2 && berryCount <= 3,
                "A ripe bush did not yield its vanilla two-or-three berries, got " + berryCount);
        var mined = stones.getFirst();
        // Vanilla harvest uses two loot pools and can emit separate entities. Freeze merging so each original stack is traceable.
        var harvestedStacks = berries.stream().map(item -> item.getItem().copy()).toList();
        berries.forEach(ItemEntity::setNeverPickUp);
        require(h, net.j40climb.florafauna.platform.AttachmentAccess.get(mined, FloraFaunaRegistry.BLOCK_DROP_DATA).isBlockDrop(),
                "Stone mining loot was not marked as a block drop");
        require(h, berries.stream().noneMatch(item -> net.j40climb.florafauna.platform.AttachmentAccess.get(item, FloraFaunaRegistry.BLOCK_DROP_DATA).isBlockDrop()),
                "Right-click berry harvest was incorrectly marked as block-breaking loot");
        require(h, ItemStack.isSameItemSameComponents(new ItemStack(Items.COBBLESTONE), mined.getItem()),
                "Origin tagging changed the mined cobblestone components");

        var anchor = h.getBlockEntity(CENTER, Tier1MiningAnchorBlockEntity.class);
        anchor.tick(level, anchor.getBlockPos(), anchor.getBlockState());
        require(h, !mined.isAlive() && anchor.getStoredCount() == 1
                        && berries.stream().noneMatch(item -> net.j40climb.florafauna.platform.AttachmentAccess.get(item, FloraFaunaRegistry.CLAIMED_ITEM_DATA).claimed()),
                "Block-drop-only anchor did not distinguish mining from right-click harvesting");
        h.startSequence().thenWaitUntil(() -> require(h, anchor.getStoredCount() == 1 && !mined.isAlive(),
                        "Anchor did not absorb exactly the one mined cobblestone"))
                .thenExecute(() -> {
                    for (int index = 0; index < berries.size(); index++) {
                        var harvested = berries.get(index);
                        var original = harvestedStacks.get(index);
                        require(h, harvested.isAlive() && harvested.getItem().getCount() == original.getCount()
                                        && ItemStack.isSameItemSameComponents(original, harvested.getItem())
                                        && !net.j40climb.florafauna.platform.AttachmentAccess.get(harvested, FloraFaunaRegistry.CLAIMED_ITEM_DATA).claimed(),
                                "Anchor consumed or changed a non-mining berry harvest stack");
                    }
                })
                .thenSucceed();
    }

    private static void sealedAnchor(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.TIER1_MINING_ANCHOR.get());
        var anchor = h.getBlockEntity(CENTER, Tier1MiningAnchorBlockEntity.class);
        var pos = anchor.getBlockPos();
        var drop = loose(h, pos, new ItemStack(Items.DIAMOND, 8));
        AttachmentAccess.set(drop, FloraFaunaRegistry.BLOCK_DROP_DATA, BlockDropData.create(h.getLevel().getGameTime()));
        int radius = Config.miningAnchorPodSpawnRadius;
        try {
            Config.miningAnchorPodSpawnRadius = 1;
            for (int dy = 0; dy <= 1; dy++) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos side = CENTER.above(dy).relative(dir);
                    h.setBlock(side, Blocks.STONE);
                    h.setBlock(side.relative(dir.getClockWise()), Blocks.STONE);
                }
            }
            anchor.tick(h.getLevel(), pos, anchor.getBlockState());
        } finally {
            Config.miningAnchorPodSpawnRadius = radius;
        }
        require(h, anchor.getPodCount() == 0 && drop.isAlive() && drop.getItem().getCount() == 8,
                "Sealed anchor destroyed its mining drop");
        require(h, !net.j40climb.florafauna.platform.AttachmentAccess.get(drop, FloraFaunaRegistry.CLAIMED_ITEM_DATA).claimed() && !drop.hasPickUpDelay(),
                "Sealed anchor retained its claim");
        h.succeed();
    }

    private static void sharedPollen(GameTestHelper h) {
        var finder = createTestPlayer(h);
        finder.setGameMode(GameType.SURVIVAL);
        var recipient = connectSurvivalPlayer(h);
        try {
            var plot = new BlockPos(2, 2, 2);
            h.setBlock(plot.below(), Blocks.GRASS_BLOCK);
            h.setBlock(plot, FloraFaunaRegistry.RESONANT_BLOOM.get());
            var flower = h.absolutePos(plot);
            finder.setPos(Vec3.atBottomCenterOf(h.absolutePos(plot.west())));
            recipient.setPos(Vec3.atBottomCenterOf(h.absolutePos(plot.east())));
            require(h, !SymbioteOnboarding.hasBloomContact(finder) && !SymbioteOnboarding.hasBloomContact(recipient),
                    "Both players must start without bloom contact");
            require(h, finder.gameMode.destroyBlock(flower), "Finder did not break bloom");
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(flower).inflate(1),
                    item -> item.getItem().is(FloraFaunaRegistry.SYMBIOTIC_POLLEN.get()));
            int pollen = drops.stream().mapToInt(item -> item.getItem().getCount()).sum();
            require(h, pollen == 2, "Finder expected two pollen at " + flower + ", got " + pollen);
            require(h, SymbioteOnboarding.hasBloomContact(finder), "Finder did not earn first contact by breaking the bloom");
            require(h, !SymbioteOnboarding.hasBloomContact(recipient), "Nearby player earned contact before eating pollen");
            var shared = drops.getFirst().getItem().split(1);
            recipient.setItemInHand(InteractionHand.MAIN_HAND, shared);
            shared.getItem().finishUsingItem(shared, h.getLevel(), recipient);
            var prepared = AttachmentAccess.get(recipient, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
            require(h, shared.isEmpty() && SymbioteOnboarding.hasBloomContact(recipient)
                            && prepared.symbioteBindable() && prepared.pollenConsumedOnce()
                            && drops.stream().mapToInt(item -> item.getItem().getCount()).sum() == 1,
                    "Eating one shared pollen did not grant first contact and binding readiness");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(recipient);
        }
        h.succeed();
    }

    private static void useHusk(ServerPlayer player, ServerLevel level, BlockPos pos) {
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);
        level.getBlockState(pos).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
    }

    private static void repeatDeath(GameTestHelper h) {
        var level = h.getLevel();
        var player = connectSurvivalPlayer(h);
        var inventory = player.getInventory();
        try {
            h.setBlock(CENTER.below(), Blocks.STONE);
            h.setBlock(CENTER.east(2).below(), Blocks.STONE);
            var first = h.absolutePos(CENTER);
            var second = h.absolutePos(CENTER.east(2));
            player.setPos(Vec3.atBottomCenterOf(first));
            AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                    PlayerSymbioteData.DEFAULT.withSymbioteState(SymbioteState.BONDED_ACTIVE));
            inventory.setItem(7, namedCopper(17));
            HuskDeathHandler.onPlayerDeath(player);
            var oldId = h.getBlockEntity(CENTER, HuskBlockEntity.class).getDeathId();
            require(h, inventory.isEmpty() && ItemStack.matches(HuskRecoveryService.storedItem(player, oldId, 7), namedCopper(17)),
                    "First death lost named inventory");
            for (int i = 0; i < 36; i++) inventory.setItem(i, new ItemStack(Items.STONE, 64));
            inventory.setItem(0, namedCopper(59));
            useHusk(player, level, first);
            require(h, ItemStack.matches(inventory.getItem(0), namedCopper(64))
                            && ItemStack.matches(HuskRecoveryService.storedItem(player, oldId, 7), namedCopper(12))
                            && AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA).symbioteState() == SymbioteState.BONDED_ACTIVE,
                    "Partial recovery did not restore the bond and retain twelve");
            player.setPos(Vec3.atBottomCenterOf(second));
            HuskDeathHandler.onPlayerDeath(player);
            var newId = h.getBlockEntity(CENTER.east(2), HuskBlockEntity.class).getDeathId();
            require(h, !oldId.equals(newId) && inventory.isEmpty(), "Second death reused old record");
            level.destroyBlock(second, false);
            HuskRecoveryService.repairMarkers(player);
            require(h, newId.equals(h.getBlockEntity(CENTER.east(2), HuskBlockEntity.class).getDeathId()),
                    "Destroyed marker was not rebuilt with original death identity");
            useHusk(player, level, first);
            useHusk(player, level, first);
            var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
            require(h, inventory.countItem(Items.COPPER_INGOT) == 12 && HuskRecoveryService.storedItem(player, oldId, 7).isEmpty()
                            && data.symbioteState() == SymbioteState.BONDED_WEAKENED && second.equals(data.restorationHuskPos())
                            && ItemStack.matches(HuskRecoveryService.storedItem(player, newId, 0), namedCopper(64)),
                    "Old husk paid twice or restored a newer death");
            expectCopperDrops(h, second, 0);
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void inventoryRules(GameTestHelper h) {
        var level = h.getLevel();
        var player = connectSurvivalPlayer(h);
        var rules = level.getGameRules();
        //? if >1.21.1 {
        boolean previous = rules.get(GameRules.KEEP_INVENTORY);
        //?} else {
        /*boolean previous = rules.getBoolean(GameRules.RULE_KEEPINVENTORY);
        *///?}
        try {
            h.setBlock(CENTER.below(), Blocks.STONE);
            h.setBlock(CENTER, Blocks.AIR);
            h.setBlock(CENTER.above(), Blocks.AIR);
            player.setPos(Vec3.atBottomCenterOf(h.absolutePos(CENTER)));
            AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                    PlayerSymbioteData.DEFAULT.withSymbioteState(SymbioteState.BONDED_ACTIVE));
            var boots = new ItemStack(Items.IRON_BOOTS);
            boots.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE), 1);
            player.getInventory().setItem(0, namedCopper(17));
            player.getInventory().setItem(1, boots.copy());
            keepInventory(level, true);
            HuskDeathHandler.onPlayerDeath(player);
            require(h, ItemStack.matches(player.getInventory().getItem(0), namedCopper(17))
                            && ItemStack.matches(player.getInventory().getItem(1), boots)
                            && level.isEmptyBlock(h.absolutePos(CENTER)), "keepInventory should retain both stacks without a marker, got copper=" + player.getInventory().getItem(0)
                            + ", boots=" + player.getInventory().getItem(1) + ", marker=" + h.getBlockState(CENTER));
            keepInventory(level, false);
            clearDamageCooldown(player);
            player.hurtServer(h.getLevel(), player.damageSources().generic(), Float.MAX_VALUE);
            require(h, !player.isAlive(), "Expected a completed Survival death");
            var id = h.getBlockEntity(CENTER, HuskBlockEntity.class).getDeathId();
            require(h, player.getInventory().isEmpty() && ItemStack.matches(HuskRecoveryService.storedItem(player, id, 0), namedCopper(17))
                            && HuskRecoveryService.storedItem(player, id, 1).isEmpty()
                            && level.getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(CENTER)).inflate(2),
                                    drop -> drop.getItem().is(Items.IRON_BOOTS) || drop.getItem().is(Items.COPPER_INGOT)).isEmpty(),
                    "Vanishing item was recoverable or regular inventory was lost");
        } finally {
            keepInventory(level, previous);
            level.getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void keepInventory(ServerLevel level, boolean enabled) {
        //? if >1.21.1 {
        level.getGameRules().set(GameRules.KEEP_INVENTORY, enabled, level.getServer());
        //?} else {
        /*level.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(enabled, level.getServer());
        *///?}
    }

    private static void partialRecovery(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.HUSK.get());
        var husk = h.getBlockEntity(CENTER, HuskBlockEntity.class);
        var player = connectSurvivalPlayer(h);
        try {
            var inventory = player.getInventory();
            husk.setOwner(player.getUUID());
            BlockPos pos = husk.getBlockPos();
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);
            var shards = new ItemStack(Items.AMETHYST_SHARD, 17);
            shards.set(DataComponents.CUSTOM_NAME, Component.literal("Recovered shards"));
            for (int slot = 0; slot < 36; slot++) {
                inventory.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            inventory.setItem(0, shards.copyWithCount(63));
            husk.handler.set(7, ItemResource.of(shards), shards.getCount());
            var fullHusk = h.getBlockState(CENTER);
            require(h, fullHusk.getLightEmission() == 10
                            && fullHusk.setValue(HuskBlock.HUSK_TYPE, HuskType.CONTAINER).getLightEmission() == 10,
                    "Both recoverable husk types should emit light level 10");
            require(h, fullHusk.useItemOn(player.getMainHandItem(), h.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                    "Owner could not use the stocked husk");
            require(h, ItemStack.matches(inventory.getItem(0), shards.copyWithCount(64))
                            && ItemStack.matches(HuskRecoveryService.storedItem(player, husk.getDeathId(), 7), shards.copyWithCount(16))
                            && h.getBlockState(CENTER).getValue(HuskBlock.HUSK_TYPE) == HuskType.RESTORATION
                            && h.getBlockState(CENTER).getLightEmission() == 10,
                    "Partial pickup failed to preserve the named remainder or stocked husk state");
            checkRecovery(h, player, shards, false, "Partial pickup");
            reloadHusk(h, player);
            checkRecovery(h, player, shards, false, "Reload after partial pickup");
            h.getBlockState(CENTER).useItemOn(player.getMainHandItem(), h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
            checkRecovery(h, player, shards, false, "Retry with full inventory");
            inventory.setItem(1, ItemStack.EMPTY);
            require(h, h.getBlockState(CENTER).useItemOn(player.getMainHandItem(), h.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                    "Owner could not recover the rest of the shards");
            var shell = h.getBlockState(CENTER);
            require(h, shell.is(FloraFaunaRegistry.HUSK.get()) && shell.getValue(HuskBlock.HUSK_TYPE) == HuskType.BROKEN
                            && shell.getLightEmission() == 0,
                    "Final pickup did not leave an unlit broken husk shell");
            checkRecovery(h, player, shards, true, "Final pickup");
            reloadHusk(h, player);
            checkRecovery(h, player, shards, true, "Reload after final pickup");
            require(h, !h.getBlockState(CENTER).useItemOn(player.getMainHandItem(), h.getLevel(), player,
                    InteractionHand.MAIN_HAND, hit).consumesAction(), "Broken husk accepted a second claim");
            checkRecovery(h, player, shards, true, "Repeat claim");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void reloadHusk(GameTestHelper h, ServerPlayer player) {
        var level = h.getLevel();
        var original = h.getBlockEntity(CENTER, HuskBlockEntity.class);
        var pos = original.getBlockPos();
        var ops = level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var records = AttachmentAccess.get(player, FloraFaunaRegistry.HUSK_RECOVERY);
        var encoded = HuskRecovery.CODEC.encodeStart(ops, records).getOrThrow();
        var decoded = HuskRecovery.CODEC.parse(ops, encoded).getOrThrow();
        var saved = original.saveWithFullMetadata(level.registryAccess());
        var restored = BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess());
        require(h, restored instanceof HuskBlockEntity, "Could not decode the saved husk");
        level.removeBlockEntity(pos);
        level.setBlockEntity(restored);
        AttachmentAccess.set(player, FloraFaunaRegistry.HUSK_RECOVERY, decoded);
        require(h, level.getBlockEntity(pos) == restored && restored != original
                        && original.getDeathId() != null && original.getDeathId().equals(((HuskBlockEntity) restored).getDeathId()),
                "Husk reload reused the old marker or lost its death identity");
        require(h, decoded != records && AttachmentAccess.get(player, FloraFaunaRegistry.HUSK_RECOVERY) == decoded,
                "Retry would use the old player recovery record");
    }

    private static void checkRecovery(GameTestHelper h, ServerPlayer player, ItemStack shards, boolean complete, String step) {
        var inventory = player.getInventory();
        var husk = h.getBlockEntity(CENTER, HuskBlockEntity.class);
        var records = AttachmentAccess.get(player, FloraFaunaRegistry.HUSK_RECOVERY);
        require(h, records.deaths().size() == (complete ? 0 : 1) && records.active().isEmpty(),
                step + " left a missing, duplicate or active recovery record");
        require(h, husk.isEmpty() == complete && husk.isOwner(player) && h.getBlockState(CENTER).getValue(HuskBlock.HUSK_TYPE)
                        == (complete ? HuskType.BROKEN : HuskType.RESTORATION), step + " changed owner or shell state");
        require(h, ItemStack.matches(inventory.getItem(0), shards.copyWithCount(64))
                        && (!complete || ItemStack.matches(inventory.getItem(1), shards.copyWithCount(16)))
                        && inventory.countItem(Items.AMETHYST_SHARD) == (complete ? 80 : 64),
                step + " lost, duplicated or changed the owner's named shards");
        for (int slot = 0; slot < HuskBlockEntity.TOTAL_SLOTS; slot++) {
            var stored = HuskRecoveryService.storedItem(player, husk.getDeathId(), slot);
            require(h, !complete && slot == 7 ? ItemStack.matches(stored, shards.copyWithCount(16)) : stored.isEmpty(),
                    step + " left unexpected contents in recovery slot " + slot);
            require(h, husk.handler.getAmountAsInt(slot) == 0 && husk.handler.getResource(slot).isEmpty(),
                    step + " left an extra copy in legacy husk slot " + slot);
        }
        require(h, h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(husk.getBlockPos()).inflate(4),
                drop -> drop.getItem().is(Items.AMETHYST_SHARD)).isEmpty(), step + " dropped shards outside the husk");
    }

    private static void huskOwnership(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.HUSK.get());
        var husk = h.getBlockEntity(CENTER, HuskBlockEntity.class);
        var owner = createTestPlayer(h);
        var visitor = createTestPlayer(h);
        husk.setOwner(owner.getUUID());
        husk.handler.set(0, ItemResource.of(Items.DIAMOND), 3);
        for (GameType mode : new GameType[]{GameType.CREATIVE, GameType.SURVIVAL}) {
            visitor.setGameMode(mode);
            visitor.gameMode.destroyBlock(husk.getBlockPos());
            require(h, h.getLevel().getBlockEntity(husk.getBlockPos()) == husk && husk.handler.getAmountAsInt(0) == 3,
                    "Visitor destroyed a stocked husk in " + mode);
        }
        owner.setGameMode(GameType.SURVIVAL);
        require(h, owner.gameMode.destroyBlock(husk.getBlockPos()) && h.getLevel().isEmptyBlock(husk.getBlockPos()),
                "Owner could not break their husk");
        h.succeed();
    }

    private static void changedSpawn(GameTestHelper h) {
        var player = connectSurvivalPlayer(h);
        try {
            h.setBlock(CENTER, FloraFaunaRegistry.COCOON_CHAMBER.get());
            var pos = h.absolutePos(CENTER);
            require(h, CocoonRespawnHandler.selectSpawn(player, pos), "Could not select the cocoon");
            // Another spawn selected at identical coordinates in a different dimension owns the next respawn.
            //? if >1.21.1 {
            player.setRespawnPosition(new ServerPlayer.RespawnConfig(
                    LevelData.RespawnData.of(Level.END, pos, 45, 0), true), false);
            //?} else {
            /*player.setRespawnPosition(Level.END, pos, 45, true, false);
            *///?}
            var replacement = CocoonRespawnHandler.currentSpawn(player);
            require(h, replacement != null && replacement.location().dimension().equals(Level.END)
                            && replacement.location().pos().equals(pos), "Replacement spawn was not selected");
            h.setBlock(CENTER, Blocks.AIR);
            CocoonRespawnHandler.beforeRespawn(player);
            require(h, replacement.equals(CocoonRespawnHandler.currentSpawn(player))
                            && AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA).cocoonSpawnPos() == null,
                    "Destroyed cocoon overwrote newer same-coordinate spawn or retained stale selection");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void voidHusk(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.COCOON_CHAMBER.get());
        h.setBlock(CENTER.above(), Blocks.AIR);
        h.setBlock(CENTER.east(), Blocks.STONE);
        h.setBlock(CENTER.east().above(), Blocks.AIR);
        ServerLevel overworld = h.getLevel();
        ServerLevel end = overworld.getServer().getLevel(Level.END);
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        BlockPos cocoon = h.absolutePos(CENTER);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                PlayerSymbioteData.DEFAULT.withCocoonSpawn(cocoon, overworld.dimension()));
        var placement = HuskPlacementHelper.findPlacementPosition(player, new BlockPos(0, end.getMinY() - 1, 0), end);
        require(h, placement != null && placement.level() == overworld
                        && (placement.pos().getX() != cocoon.getX() || placement.pos().getZ() != cocoon.getZ()),
                "Void fallback missed the cocoon dimension or overwrote the cocoon");
        overworld.getServer().getPlayerList().remove(player);
        h.succeed();
    }

    private static void failedPlacement(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var player = h.makeMockServerPlayerInLevel();
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                PlayerSymbioteData.DEFAULT.withSymbioteState(SymbioteState.BONDED_ACTIVE));
        player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        BlockPos outside = h.absolutePos(CENTER).atY(level.getMinY() - 32);
        //? if >1.21.1 {
        var previousSpawn = level.getRespawnData();
        //?} else {
        /*var previousSpawn = level.getSharedSpawnPos();
        float previousAngle = level.getSharedSpawnAngle();
        *///?}
        try {
            //? if >1.21.1 {
            level.setRespawnData(LevelData.RespawnData.of(level.dimension(), outside, 0, 0));
            //?} else {
            /*level.setDefaultSpawnPos(outside, 0);
            *///?}
            player.setPos(Vec3.atCenterOf(outside));
            HuskDeathHandler.onPlayerDeath(player);
            require(h, player.getInventory().countItem(Items.DIAMOND) == 5, "Failed placement cleared the inventory");
            var bond = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
            require(h, bond.symbioteState() == SymbioteState.BONDED_ACTIVE && !bond.restorationHuskActive(),
                    "Failed placement committed recovery state");
        } finally {
            //? if >1.21.1 {
            level.setRespawnData(previousSpawn);
            //?} else {
            /*level.setDefaultSpawnPos(previousSpawn, previousAngle);
            *///?}
            level.getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void deathVeto(GameTestHelper h) {
        var player = connectSurvivalPlayer(h);
        player.setGameMode(GameType.SURVIVAL);
        var stack = new ItemStack(Items.AMETHYST_SHARD, 17);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("Protected shards"));
        player.getInventory().setItem(4, stack.copy());
        var bond = PlayerSymbioteData.DEFAULT.withSymbioteState(SymbioteState.BONDED_ACTIVE);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, bond);
        Runnable removeVeto;
        //? if neoforge {
        java.util.function.Consumer<LivingDeathEvent> veto = event -> {
            if (event.getEntity() == player) event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, LivingDeathEvent.class, veto);
        removeVeto = () -> NeoForge.EVENT_BUS.unregister(veto);
        //?} else {
        /*removeVeto = net.j40climb.florafauna.test.fabric.FabricDeathVeto.block(player);
        *///?}
        try {
            clearDamageCooldown(player);
            player.hurtServer(h.getLevel(), player.damageSources().generic(), Float.MAX_VALUE);
            var retained = player.getInventory().getItem(4);
            require(h, retained.getCount() == 17 && ItemStack.isSameItemSameComponents(stack, retained),
                    "Vetoed death moved, changed or lost the named seventeen-shard stack");
            var retainedBond = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
            require(h, retainedBond.symbioteState() == SymbioteState.BONDED_ACTIVE && !retainedBond.restorationHuskActive(),
                    "Vetoed death created a husk or changed the active bond");
        } finally {
            removeVeto.run();
            player.setHealth(20);
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void dashGrant(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        for (var state : SymbioteState.values()) {
            for (boolean grant : new boolean[]{false, true}) {
                net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                        PlayerSymbioteData.DEFAULT.withSymbioteState(state).withDash(grant));
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 9;
                DashPayload.dash(player);
                boolean eligible = state.areAbilitiesActive() && grant;
                require(h, (player.getDeltaMovement().lengthSqr() > 8) == eligible
                        && player.fallDistance == (eligible ? 0 : 9), "Invalid dash result for " + state + ", grant=" + grant);
            }
        }
        h.getLevel().getServer().getPlayerList().remove(player);
        h.succeed();
    }

    private static void dashSafeLanding(GameTestHelper h) {
        h.setBlock(CENTER, Blocks.STONE);
        Vec3 landing = Vec3.atBottomCenterOf(h.absolutePos(CENTER).above());
        var player = connectSurvivalPlayer(h);
        var bonded = PlayerSymbioteData.DEFAULT.withSymbioteState(SymbioteState.BONDED_ACTIVE);
        try {
            AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, bonded.withDash(true));
            player.setOnGround(false);
            player.setPos(landing.add(0, 9, 0));
            DashPayload.dash(player);
            hardLanding(h, player, landing, false, "airborne dash");
            hardLanding(h, player, landing, true, "next fall without a dash");

            AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, bonded.withDash(false));
            player.setOnGround(false);
            player.setPos(landing.add(0, 9, 0));
            DashPayload.dash(player);
            hardLanding(h, player, landing, true, "rejected dash");

            AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, bonded.withDash(true));
            player.setPos(landing);
            player.setOnGround(true);
            player.setXRot(-90.0F);
            DashPayload.dash(player);
            require(h, player.onGround() && player.getDeltaMovement().y > 0,
                    "Delayed takeoff fixture needs an upward dash accepted on the floor");
            // Grounded movement can keep arriving while the dash impulse is in transit.
            replayGroundedMovementTicks(player, 3);
            replayDashMovement(player, new Vec3(0, 1, 0), false);
            hardLanding(h, player, landing, false, "first landing after delayed upward dash takeoff");
            hardLanding(h, player, landing, true, "second landing after delayed takeoff");

            player.setPos(landing);
            player.setOnGround(true);
            player.setXRot(0.0F);
            DashPayload.dash(player);
            // Remain on the floor after a level dash, then start an unrelated fall.
            replayGroundedMovementTicks(player, 2);
            hardLanding(h, player, landing, true, "grounded dash that never left the floor");

            // Earlier damaging falls can unlock Feather Falling and mask the blocked-dash result.
            AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, bonded.withDash(true));
            player.setOnGround(true);
            player.setDeltaMovement(Vec3.ZERO);
            player.setXRot(-90.0F);
            DashPayload.dash(player);
            require(h, player.onGround() && player.getDeltaMovement().y > 0,
                    "Blocked takeoff fixture needs an accepted upward dash");
            // Replay the grounded reports from an upward dash blocked before takeoff.
            replayGroundedMovementTicks(player, 21);
            hardLanding(h, player, landing, true, "unrelated fall after a blocked upward dash");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        // Use a fresh actor so prior damage, unlocks and impulses cannot influence the ledge.
        var runner = connectSurvivalPlayer(h);
        try {
            AttachmentAccess.set(runner, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, bonded.withDash(true));
            horizontalDashOffLedge(h, runner, landing);
        } finally {
            h.getLevel().getServer().getPlayerList().remove(runner);
        }
        LogUtils.getLogger().info("dash_safe_landing passed delayed, blocked and horizontal ledge landings");
        h.succeed();
    }

    private static void horizontalDashOffLedge(GameTestHelper h, ServerPlayer player, Vec3 landing) {
        Vec3 launch = Vec3.atBottomCenterOf(h.absolutePos(CENTER.north(3)).above(10));
        Vec3 direction = landing.add(0, 9, 0).subtract(launch).normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        player.setPos(launch);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        // The server has accepted a turn, but Player.aiStep has not copied it to the head yet.
        player.setYHeadRot(yaw + 45.0F);
        player.setXRot(0.0F);
        player.setYRot(yaw);
        require(h, player.onGround() && player.getHealth() == 20 && player.getYHeadRot() == yaw + 45.0F,
                "Ledge fixture needs a healthy grounded player with a pending head turn");
        DashPayload.dash(player);
        double projected = player.getDeltaMovement().dot(direction);
        LogUtils.getLogger().info("dash_safe_landing yaw={} head={} grounded={} impulse={} projected={}",
                player.getYRot(), player.getYHeadRot(), player.onGround(), player.getDeltaMovement(), projected);
        require(h, player.onGround() && projected > 2.99,
                "Grounded dash must follow the accepted turn toward the edge, projected impulse=" + projected);

        // Replay accepted movement samples on the ledge as the dash impulse arrives and decays.
        replayGroundedMovementTicks(player, 3);
        for (double distance : new double[]{1.5, 0.8, 0.4, 0.2}) {
            player.tickCount++;
            replayDashMovement(player, direction.scale(distance), true);
            SymbioteAbilityEvents.onPlayerTick(player);
        }
        player.tickCount++;
        replayDashMovement(player, direction.scale(0.1), false);
        SymbioteAbilityEvents.onPlayerTick(player);
        require(h, !player.onGround() && player.position().distanceToSqr(landing.add(0, 9, 0)) < 1.0e-6,
                "Dash must carry the player beyond the ledge before descent");
        // The next tick is the last coast tick. Descend from the actual position without resetting the player.
        for (int height = 8; height >= 0; height--) {
            player.tickCount++;
            replayDashMovement(player, new Vec3(0, -1, 0), height == 0);
            SymbioteAbilityEvents.onPlayerTick(player);
        }
        require(h, player.onGround() && player.getHealth() == 20,
                "First landing after a horizontal dash off a ledge: health was " + player.getHealth()
                        + ", tick=" + player.tickCount + ", grounded=" + player.onGround());
        hardLanding(h, player, landing, true, "second landing after a horizontal dash off a ledge");
    }

    private static void replayDashMovement(ServerPlayer player, Vec3 movement, boolean grounded) {
        player.setPos(player.position().add(movement));
        player.setOnGroundWithMovement(grounded, false, movement);
        //? if >=26.4 {
        /*player.updateFallDistanceAndCheckFallDamageForClientControlledEntity(movement, grounded);
        *///?} else {
        player.doCheckFallDamage(movement.x, movement.y, movement.z, grounded);
        //?}
    }

    private static void replayGroundedMovementTicks(ServerPlayer player, int ticks) {
        // An embedded player is outside the world's entity tick loop, which normally advances tickCount.
        for (int i = 0; i < ticks; i++) {
            player.tickCount++;
            replayDashMovement(player, Vec3.ZERO, true);
            SymbioteAbilityEvents.onPlayerTick(player);
        }
    }

    private static void hardLanding(GameTestHelper h, ServerPlayer player, Vec3 landing,
                                    boolean expectDamage, String phase) {
        clearDamageCooldown(player);
        player.setHealth(20);
        player.setPos(landing.add(0, 9, 0));
        // Replay the movement and fall checks used for accepted player move packets.
        for (int height = 8; height >= 0; height--) {
            boolean grounded = height == 0;
            player.setPos(landing.add(0, height, 0));
            player.setOnGroundWithMovement(grounded, false, new Vec3(0, -1, 0));
            player.doCheckFallDamage(0, -1, 0, grounded);
        }
        require(h, (player.getHealth() < 20) == expectDamage, phase + ": health was " + player.getHealth()
                + ", tick=" + player.tickCount + ", grounded=" + player.onGround());
    }

    private static void damageObservations(GameTestHelper h) {
        var player = connectSurvivalPlayer(h);
        var attacker = (net.minecraft.world.entity.LivingEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getValue(net.minecraft.resources.Identifier.withDefaultNamespace("zombie"))
                .create(h.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        player.setGameMode(GameType.SURVIVAL);
        // A living attacker exercises combat observations; an unscaled type keeps the fixture independent of difficulty.
        var source = new net.minecraft.world.damagesource.DamageSource(player.damageSources().generic().typeHolder(), attacker);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                PlayerSymbioteData.DEFAULT.withSymbioteState(SymbioteState.BONDED_ACTIVE));
        try {
            for (int hit = 1; hit <= 5; hit++) {
                clearDamageCooldown(player);
                float previousHealth = player.getHealth();
                player.hurtServer(h.getLevel(), source, 1);
                require(h, player.getHealth() == previousHealth - 1, "Combat fixture did not deliver damage on hit " + hit);
                require(h, ChaosSuppressor.isSuppressed(player) == (hit == 5), "Wrong voice suppression on hit " + hit);
            }
        } finally {
            ChaosSuppressor.clearPlayer(player);
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void fallDamage(GameTestHelper h) {
        var player = connectSurvivalPlayer(h);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.setHealth(20);
        player.setAbsorptionAmount(0);
        var bonded = PlayerSymbioteData.DEFAULT.withSymbioteState(SymbioteState.BONDED_ACTIVE);
        try {
            net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                    bonded.withFeatherFalling(true));
            clearDamageCooldown(player);
            player.hurtServer(h.getLevel(), player.damageSources().fall(), 6);
            require(h, player.getHealth() == 20, "Actual player fall damage bypassed the granted feather-falling ability");
            net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                    bonded.withFeatherFalling(false));
            clearDamageCooldown(player);
            player.hurtServer(h.getLevel(), player.damageSources().fall(), 4);
            require(h, player.getHealth() == 16, "Fall damage remained canceled after the ability was removed");
        } finally {
            ChaosSuppressor.clearPlayer(player);
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void containmentShiftClick(GameTestHelper h) {
        h.setBlock(CENTER, FloraFaunaRegistry.SYMBIOTE_CONTAINMENT_CHAMBER.get());
        var chamber = h.getBlockEntity(CENTER,
                net.j40climb.florafauna.common.block.containmentchamber.ContainmentChamberBlockEntity.class);
        var player = createTestPlayer(h);
        player.setPos(Vec3.atCenterOf(chamber.getBlockPos().above()));
        var inventory = player.getInventory();
        var countedCopper = new ItemStack(Items.COPPER_INGOT);
        countedCopper.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("Counted copper"));
        chamber.handler.set(1, ItemResource.of(countedCopper), 32);
        inventory.setItem(9, countedCopper.copyWithCount(32));
        var menu = new net.j40climb.florafauna.common.block.containmentchamber.ContainmentChamberMenu(
                1, inventory, chamber, new net.minecraft.world.inventory.SimpleContainerData(2));
        require(h, !menu.quickMoveStack(player, 0).isEmpty(), "Player-to-feed shift-click failed");
        require(h, inventory.getItem(9).isEmpty() && chamber.handler.getAmountAsInt(1) == 64
                        && inventory.countItem(Items.COPPER_INGOT) + chamber.handler.getAmountAsInt(1) == 64
                        && ItemStack.isSameItemSameComponents(countedCopper, chamber.handler.getResource(1).toStack(64)),
                "Merging matching feed stacks lost count or the custom name");

        for (int slot = 0; slot < 36; slot++) inventory.setItem(slot, new ItemStack(Items.STONE, 64));
        inventory.setItem(9, countedCopper.copyWithCount(60));
        chamber.handler.set(1, ItemResource.of(countedCopper), 12);
        require(h, !menu.quickMoveStack(player, 37).isEmpty(), "Feed-to-player partial shift-click failed");
        require(h, chamber.handler.getAmountAsInt(1) == 8 && inventory.getItem(9).getCount() == 64
                        && inventory.countItem(Items.COPPER_INGOT) + chamber.handler.getAmountAsInt(1) == 72,
                "Partial feed extraction did not retain eight and deliver exactly four copper");
        require(h, ItemStack.isSameItemSameComponents(countedCopper, chamber.handler.getResource(1).toStack(8))
                        && ItemStack.isSameItemSameComponents(countedCopper, inventory.getItem(9)),
                "Partial shift-click changed named stack components");
        h.succeed();
    }

    /** Real Survival semantics and an acknowledged embedded connection are required to exercise player damage. */
    static ServerPlayer connectSurvivalPlayer(GameTestHelper h) {
        var level = h.getLevel();
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "survival-fixture"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {};
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        //? if neoforge && <=1.21.1 {
        /*net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        *///?}
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        //? if neoforge && >1.21.1 {
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        //?}
        //? if >1.21.1 {
        player.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        //?} else {
        /*for (int tick = 0; tick < 60; tick++) player.tick(); // Wait out 1.21.1 login damage immunity.
        *///?}
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(h.absoluteVec(new Vec3(2.5, 1, 2.5)), 0, 0);
        require(h, player.connection.hasClientLoaded() && player.gameMode() == GameType.SURVIVAL,
                "Embedded damage fixture did not enter loaded Survival mode");
        return player;
    }

    static void clearDamageCooldown(ServerPlayer player) {
        //? if <26.3 {
        player.invulnerableTime = 0;
        //?} else {
        /*player.damageCooldownTime = 0;
        *///?}
    }

    private static void require(GameTestHelper helper, boolean condition, String message) {
        if (!condition) throw helper.assertionException(message);
    }
}
