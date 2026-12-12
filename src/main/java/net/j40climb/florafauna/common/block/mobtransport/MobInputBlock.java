package net.j40climb.florafauna.common.block.mobtransport;

import com.mojang.serialization.MapCodec;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * The MobInput "chompy plant" block that lures and captures eligible mobs.
 * <p>
 * Visual appearance changes based on state:
 * - IDLE: Default, waiting for mobs
 * - OPEN: Mouth open, actively luring mobs
 * - CHOMPING: Capture animation in progress
 * <p>
 * Interactions:
 * - Shift+right-click: Enter linking mode or unpair
 * - Right-click: Show status
 */
public class MobInputBlock extends BaseEntityBlock {

    //? if <26.3 {
    public static final MapCodec<MobInputBlock> CODEC = simpleCodec(MobInputBlock::new);
    //?}

    public static final EnumProperty<MobInputState> STATE = EnumProperty.create("state", MobInputState.class);

    public MobInputBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STATE, MobInputState.IDLE));
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MobInputBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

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

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MobInputBlockEntity mobInput)) {
            return InteractionResult.PASS;
        }

        if (stack.isEmpty()) {
            // Shift+right-click: enter linking mode or unpair
            if (player.isShiftKeyDown()) {
                if (mobInput.isPaired()) {
                    mobInput.unpairOutput();
                    player.sendOverlayMessage(
                            Component.translatable("message.florafauna.mob_input.unpaired")
                    );
                } else {
                    // Enter linking mode
                    MobInputLinkingState.setLinkingFrom(player, pos);
                    player.sendOverlayMessage(
                            Component.translatable("message.florafauna.mob_input.linking_mode")
                    );
                }
                return InteractionResult.SUCCESS;
            }

            // Regular right-click: show status
            showStatus(player, mobInput);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    private void showStatus(Player player, MobInputBlockEntity mobInput) {
        int queued = mobInput.getBuffer().size();
        int maxQueue = mobInput.getBuffer().getMaxSize();
        boolean paired = mobInput.isPaired();

        if (paired) {
            player.sendOverlayMessage(
                    Component.translatable("message.florafauna.mob_input.status_paired", queued, maxQueue)
            );
        } else {
            player.sendOverlayMessage(
                    Component.translatable("message.florafauna.mob_input.status_unpaired")
            );
        }
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, FloraFaunaRegistry.MOB_INPUT_BE.get(),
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
                && level.getBlockEntity(pos) instanceof MobInputBlockEntity transport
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
