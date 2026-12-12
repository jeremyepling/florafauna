package net.j40climb.florafauna.test;

import net.j40climb.florafauna.common.block.mobbarrier.MobBarrierBlockEntity;
import net.j40climb.florafauna.common.block.mobbarrier.data.MobBarrierConfig;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.j40climb.florafauna.test.FloraFaunaGameTests.SMALL_TEST_ROOM;
import static net.j40climb.florafauna.test.StorageRecoveryGameTests.connectSurvivalPlayer;

final class LivingAutomationGameTests {
    private static final BlockPos PLOT = new BlockPos(1, 1, 1);

    static void register(GameTestRegistrar tests) {
        tests.test("threadroot_recipes", LivingAutomationGameTests::recipes);
        tests.structure("threadroot_propagation", SMALL_TEST_ROOM, 100, LivingAutomationGameTests::propagate);
        tests.structure("mob_barrier_survival_recovery", SMALL_TEST_ROOM, 100, LivingAutomationGameTests::recoverBarrier);
        tests.structure("mob_barrier_shift_copy", SMALL_TEST_ROOM, 100, LivingAutomationGameTests::copyBarrier);
    }

    private static void recipes(GameTestHelper h) {
        var root = FloraFaunaRegistry.THREADROOT.get();
        var plank = Items.OAK_PLANKS;
        var copper = Items.COPPER_INGOT;
        var iron = Items.IRON_INGOT;
        var bars = Items.IRON_BARS;
        var glass = Items.GLASS;
        var stone = Items.STONE;
        var obsidian = Items.OBSIDIAN;
        var string = Items.STRING;
        craft(h, root, 2, Items.DANDELION, FloraFaunaRegistry.SYMBIOTIC_POLLEN.get());
        craft(h, FloraFaunaRegistry.ITEM_INPUT.get(), 1,
                string, null, string, copper, root, copper, plank, plank, plank);
        craft(h, FloraFaunaRegistry.FIELD_RELAY.get(), 1,
                null, copper, null, copper, root, copper, null, Items.REDSTONE, null);
        craft(h, FloraFaunaRegistry.STORAGE_ANCHOR.get(), 1,
                plank, copper, plank, iron, root, iron, plank, plank, plank);
        craft(h, FloraFaunaRegistry.MOB_INPUT.get(), 1,
                string, null, string, Items.LEATHER, root, Items.LEATHER, plank, plank, plank);
        craft(h, FloraFaunaRegistry.MOB_OUTPUT.get(), 1,
                Items.OAK_FENCE, null, Items.OAK_FENCE, copper, root, copper, plank, plank, plank);
        craft(h, FloraFaunaRegistry.MOB_BARRIER.get(), 4,
                bars, string, bars, bars, root, bars, bars, string, bars);
        craft(h, FloraFaunaRegistry.SYMBIOTE_CONTAINMENT_CHAMBER.get(), 1,
                iron, glass, iron, glass, root, glass, iron, copper, iron);
        craft(h, FloraFaunaRegistry.TIER1_MINING_ANCHOR.get(), 1,
                null, stone, null, iron, root, iron, stone, stone, stone);
        craft(h, FloraFaunaRegistry.TIER2_MINING_ANCHOR.get(), 1,
                obsidian, Items.DIAMOND, obsidian, copper, root, copper, obsidian, obsidian, obsidian);
        h.succeed();
    }

    private static void craft(GameTestHelper h, ItemLike result, int count, ItemLike... ingredients) {
        var level = h.getLevel();
        var slots = java.util.Arrays.stream(ingredients)
                .map(item -> item == null ? ItemStack.EMPTY : new ItemStack(item)).toList();
        var input = slots.size() == 2 ? CraftingInput.of(2, 1, slots) : CraftingInput.of(3, 3, slots);
        var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .orElseThrow(() -> h.assertionException("No recipe for " + result));
        //? if >1.21.1 {
        var output = recipe.value().assemble(input);
        //?} else {
        /*var output = recipe.value().assemble(input, level.registryAccess());
        *///?}
        h.assertTrue(output.is(result.asItem()) && output.getCount() == count,
                "Expected " + count + " of " + result + ", got " + output);
    }

    private static void useTopFace(GameTestHelper h, ServerPlayer player) {
        var pos = h.absolutePos(PLOT);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);
        h.assertTrue(player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit)
                .consumesAction(), "Server rejected use on " + h.getBlockState(PLOT));
    }

    private static void propagate(GameTestHelper h) {
        h.setBlock(PLOT.below(), Blocks.DIRT);
        h.setBlock(PLOT, FloraFaunaRegistry.THREADROOT.get());
        var player = connectSurvivalPlayer(h);
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 2));
            useTopFace(h, player);
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(PLOT)).inflate(1),
                    item -> item.getItem().is(FloraFaunaRegistry.THREADROOT.asItem()));
            h.assertTrue(h.getBlockState(PLOT).is(FloraFaunaRegistry.THREADROOT.get())
                            && ItemStack.matches(player.getMainHandItem(), new ItemStack(Items.BONE_MEAL))
                            && drops.stream().mapToInt(item -> item.getItem().getCount()).sum() == 1,
                    "One bone meal must leave the parent planted and drop one Threadroot");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void recoverBarrier(GameTestHelper h) {
        h.setBlock(PLOT, FloraFaunaRegistry.MOB_BARRIER.get());
        var config = new MobBarrierConfig(List.of("cow"), List.of("minecraft:undead"), true);
        h.getBlockEntity(PLOT, MobBarrierBlockEntity.class).setConfig(config);
        var player = connectSurvivalPlayer(h);
        try {
            var pos = h.absolutePos(PLOT);
            var level = h.getLevel();
            var state = level.getBlockState(pos);
            var barrier = FloraFaunaRegistry.MOB_BARRIER.asItem();
            // destroyBlock commits the break directly. Check the normal mining gate first.
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
            player.setShiftKeyDown(false);
            h.assertTrue(state.getDestroyProgress(player, level, pos) == 0,
                    "Standing pickaxe use must leave the barrier intact");
            player.setShiftKeyDown(true);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            h.assertTrue(state.getDestroyProgress(player, level, pos) == 0,
                    "Sneaking without a pickaxe must not allow mining");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
            h.assertTrue(state.getDestroyProgress(player, level, pos) > 0,
                    "Sneaking with a pickaxe did not permit mining");
            h.assertTrue(player.gameMode.destroyBlock(pos) && level.isEmptyBlock(pos),
                    "Survival mining did not remove the barrier");
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1),
                    item -> item.getItem().is(barrier));
            h.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1
                            && config.equals(drops.getFirst().getItem().get(FloraFaunaRegistry.MOB_BARRIER_CONFIG.get()))
                            && player.getInventory().countItem(barrier) == 0,
                    "Expected one dropped barrier retaining the mob, tag and vision filters, got " + drops);
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    private static void copyBarrier(GameTestHelper h) {
        h.setBlock(PLOT, FloraFaunaRegistry.MOB_BARRIER.get());
        h.setBlock(PLOT.above(), Blocks.AIR);
        var source = h.getBlockEntity(PLOT, MobBarrierBlockEntity.class);
        var config = new MobBarrierConfig(List.of("cow"), List.of(), true);
        source.setConfig(config);
        var player = connectSurvivalPlayer(h);
        try {
            var stack = new ItemStack(FloraFaunaRegistry.MOB_BARRIER.asItem(), 4);
            var component = FloraFaunaRegistry.MOB_BARRIER_CONFIG.get();
            stack.set(component, new MobBarrierConfig(List.of("pig"), List.of(), false));
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.setShiftKeyDown(true);
            useTopFace(h, player);
            h.assertTrue(config.equals(player.getMainHandItem().get(component)) && config.equals(source.getConfig())
                            && player.getMainHandItem().getCount() == 4 && h.getBlockState(PLOT.above()).isAir(),
                    "Sneak-use must copy the placed preset without placing or consuming a barrier");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }
}
