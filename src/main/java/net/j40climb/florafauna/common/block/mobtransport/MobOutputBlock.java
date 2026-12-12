package net.j40climb.florafauna.common.block.mobtransport;

import com.mojang.serialization.MapCodec;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
//? if >=26.3 {
/*import net.minecraft.world.level.block.BonemealSource;
*///?}
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * MobOutput block where captured mobs emerge.
 * <p>
 * Implements BonemealableBlock to grow pre-paired MobInput blocks adjacent to it.
 * Similar to how MiningAnchor grows pods.
 * <p>
 * Interactions:
 * - Right-click (while linking): Complete pairing with MobInput
 * - Right-click: Show status
 */
public class MobOutputBlock extends BaseEntityBlock implements BonemealableBlock {

    //? if <26.3 {
    public static final MapCodec<MobOutputBlock> CODEC = simpleCodec(MobOutputBlock::new);
    //?}
    // Cardinal direction offsets for MobInput spawning (like MiningAnchor pods)
    private static final BlockPos[] INPUT_OFFSETS = {
            new BlockPos(1, 0, 0),   // East
            new BlockPos(-1, 0, 0),  // West
            new BlockPos(0, 0, 1),   // South
            new BlockPos(0, 0, -1)   // North
    };

    public MobOutputBlock(Properties properties) {
        super(properties);
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //?}

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MobOutputBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // ==================== BONEMEAL GROWTH ====================

    @Override
    //? if <26.3 {
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    //?} else {
    /*public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
    *///?}
        // Can grow if there's an empty adjacent space
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MobOutputBlockEntity output)) {
            return false;
        }

        // Check if we've reached max inputs
        if (output.getInputCount() >= INPUT_OFFSETS.length) {
            return false;
        }

        // Check if there's an available position
        for (BlockPos offset : INPUT_OFFSETS) {
            BlockPos checkPos = pos.offset(offset);
            if (level.getBlockState(checkPos).isAir()) {
                return true;
            }
        }
        return false;
    }

    @Override
    //? if <26.3 {
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    //?} else {
    /*public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
    *///?}
        return true; // Always succeeds if valid
    }

    @Override
    //? if <26.3 {
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    //?} else {
    /*public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
    *///?}
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MobOutputBlockEntity output)) {
            return;
        }

        // Find first available position
        for (BlockPos offset : INPUT_OFFSETS) {
            BlockPos inputPos = pos.offset(offset);
            if (level.getBlockState(inputPos).isAir()) {
                // Place MobInput
                level.setBlock(inputPos, FloraFaunaRegistry.MOB_INPUT.get().defaultBlockState(), Block.UPDATE_ALL);

                // Get the new MobInput and pair it
                BlockEntity inputBe = level.getBlockEntity(inputPos);
                if (inputBe instanceof MobInputBlockEntity mobInput) {
                    mobInput.pairWithOutput(pos);
                }
                break;
            }
        }
    }

    // ==================== INTERACTION ====================

//? if >1.21.1 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hitResult) {
//?} else {
/*    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hitResult) {
        return net.j40climb.florafauna.compat.BlockInteraction.convert(useWithItem(stack, state, level, pos, player, hand, hitResult));
    }

    private InteractionResult useWithItem(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hitResult) {
*///?}
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        // Check if player is in linking mode
        BlockPos linkingFrom = MobInputLinkingState.getLinkingFrom(player);
        if (linkingFrom != null) {
            // Complete the pairing
            BlockEntity inputBe = level.getBlockEntity(linkingFrom);
            BlockEntity outputBe = level.getBlockEntity(pos);

            if (inputBe instanceof MobInputBlockEntity mobInput && outputBe instanceof MobOutputBlockEntity
                    && mobInput.pairWithOutput(pos)) {
                MobInputLinkingState.clearLinking(player);
                player.sendOverlayMessage(
                        Component.translatable("message.florafauna.mob_input.paired_to_output",
                                linkingFrom.getX(), linkingFrom.getY(), linkingFrom.getZ())
                );
                return InteractionResult.SUCCESS;
            }
            MobInputLinkingState.clearLinking(player);
        }

        // Show status
        if (stack.isEmpty()) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MobOutputBlockEntity output) {
                if (output.blocked()) {
                    player.sendOverlayMessage(Component.translatable("message.florafauna.mob_transport.release_blocked"));
                    return InteractionResult.SUCCESS;
                }
                int inputs = output.getInputCount();
                int queued = output.getPendingReleaseCount();
                player.sendOverlayMessage(
                        Component.translatable("message.florafauna.mob_output.status", inputs, queued)
                );
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, FloraFaunaRegistry.MOB_OUTPUT_BE.get(),
                (lvl, pos, st, be) -> be.tick(lvl, pos, st));
    }

    @Override
    //? if >1.21.1 {
    protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion,
    //?} else {
    /*protected void onExplosionHit(BlockState state, Level world, BlockPos pos, Explosion explosion,
    *///?}
                                  BiConsumer<ItemStack, BlockPos> drops) {
        //? if <=1.21.1 {
        /*if (!(world instanceof ServerLevel level)) {
            super.onExplosionHit(state, world, pos, explosion, drops);
            return;
        }
        *///?}
        // Vanilla gathers loot before removing the block. Keep both when a release fails.
        if (explosion.getBlockInteraction() != Explosion.BlockInteraction.TRIGGER_BLOCK
                && level.getBlockEntity(pos) instanceof MobOutputBlockEntity transport
                && !transport.releaseBeforeRemoval(level)) {
            return;
        }
        super.onExplosionHit(state, level, pos, explosion, drops);
    }

    //? if neoforge {
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       //? if >1.21.1 {
                                       ItemStack tool, boolean willHarvest, FluidState fluid) {
                                       //?} else {
                                       /*boolean willHarvest, FluidState fluid) {
                                       *///?}
        if (!MobTransportRemoval.beforePlayerBreak(level,pos,player)) return false;
        //? if >1.21.1 {
        return super.onDestroyedByPlayer(state, level, pos, player, tool, willHarvest, fluid);
        //?} else {
        /*return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        *///?}
    }
    //?}
}
