package net.j40climb.florafauna.common.block.mobbarrier;

import com.mojang.serialization.MapCodec;
import net.j40climb.florafauna.common.block.mobbarrier.data.MobBarrierConfig;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.j40climb.florafauna.common.block.vacuum.InventoryDrops;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * An invisible barrier block that blocks configurable mobs while allowing
 * all other entities (including players) to pass through freely.
 *
 * Features:
 * - Completely invisible when placed
 * - Solid collision ONLY for configured entities (by ID or tag)
 * - All other entities pass through freely
 * - Allows interaction through the block
 * - Blocks pathfinding for configured entities
 * - Sneak with a pickaxe to recover a configured barrier
 * - Shift-right-click to copy config from placed block to held item
 */
public class MobBarrierBlock extends BaseEntityBlock {

    //? if <26.3 {
    public static final MapCodec<MobBarrierBlock> CODEC = simpleCodec(MobBarrierBlock::new);
    //?}
    // 24 pixels = 1.5 blocks tall, same as fences - prevents jumping over
    private static final VoxelShape BARRIER_SHAPE = Block.box(0, 0, 0, 16, 24, 16);

    public MobBarrierBlock(Properties properties) {
        super(properties);
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().is(ItemTags.PICKAXES)) return 0;
        return super.getDestroyProgress(state, player, level, pos);
    }

    //? if <26.3 {
    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (level instanceof ServerLevel server) recoverBarrier(server, pos, blockEntity);
    }
    //?} else {
    /*@Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state,
                              BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        recoverBarrier(level, pos, blockEntity);
    }
    *///?}

    private void recoverBarrier(ServerLevel level, BlockPos pos, BlockEntity blockEntity) {
        ItemStack stack = new ItemStack(asItem());
        if (blockEntity instanceof MobBarrierBlockEntity barrier) {
            stack.set(FloraFaunaRegistry.MOB_BARRIER_CONFIG.get(), barrier.getConfig());
        }
        InventoryDrops.release(level, pos, stack);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MobBarrierBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /**
     * Gets the MobBarrierConfig from the block entity at the given position.
     */
    private MobBarrierConfig getConfigAtPos(BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MobBarrierBlockEntity blockEntity) {
            return blockEntity.getConfig();
        }
        return MobBarrierConfig.DEFAULT;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext) {
            Entity entity = entityContext.getEntity();
            MobBarrierConfig config = getConfigAtPos(level, pos);

            if (config.shouldBlockEntity(entity)) {
                return BARRIER_SHAPE;
            }
        }
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return InteractionResult.PASS;
    }

    /**
     * Handle shift-right-click to copy config from placed block to held stack.
     */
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
        return copyToHeldItem(level, pos, player, stack);
    }

    InteractionResult copyToHeldItem(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (player.isShiftKeyDown() && stack.is(FloraFaunaRegistry.MOB_BARRIER.asItem())) {
            if (!level.isClientSide()) {
                MobBarrierConfig placedConfig = getConfigAtPos(level, pos);
                stack.set(FloraFaunaRegistry.MOB_BARRIER_CONFIG.get(), placedConfig);
                player.sendOverlayMessage(
                        Component.translatable("message.florafauna.mob_barrier.copied")
                );
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    //? if fabric {
    /*@Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level,pos,state,placer,stack);
        if(!level.isClientSide()&&level.getBlockEntity(pos) instanceof MobBarrierBlockEntity barrier)
            barrier.setConfig(stack.getOrDefault(FloraFaunaRegistry.MOB_BARRIER_CONFIG.get(),MobBarrierConfig.DEFAULT));
    }
    *///?}

    @Nullable
    //? if neoforge {
    @Override
    //?}
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        if (mob != null) {
            MobBarrierConfig config = getConfigAtPos(level, pos);
            if (config.shouldBlockEntity(mob)) {
                return PathType.BLOCKED;
            }
        }
        return null;
    }
}
