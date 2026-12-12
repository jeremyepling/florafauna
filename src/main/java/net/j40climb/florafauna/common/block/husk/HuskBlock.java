package net.j40climb.florafauna.common.block.husk;

import com.mojang.serialization.MapCodec;
import net.j40climb.florafauna.FloraFauna;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
//? if neoforge {
import net.neoforged.bus.api.EventPriority;
//?}
//? if neoforge {
import net.neoforged.bus.api.SubscribeEvent;
//?}
//? if neoforge {
import net.neoforged.fml.common.EventBusSubscriber;
//?}
//? if neoforge {
//? if <26.1.2 {
/*import net.neoforged.neoforge.event.level.BlockEvent;
*///?} else {
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
//?}
//?}
import org.jetbrains.annotations.Nullable;

/**
 * The Symbiotic Husk block - stores player inventory on death.
 * Created when a bonded player dies to preserve items and symbiote state.
 *
 * Key behaviors:
 * - Only the owner can interact with and break the block
 * - Mobs cannot damage or interact with it
 * - Never used as a spawn point
 * - Light and fireflies for recoverable husks
 */
//? if neoforge {
@EventBusSubscriber(modid = FloraFauna.MOD_ID)
//?}
public class HuskBlock extends BaseEntityBlock {

    public static final EnumProperty<HuskType> HUSK_TYPE = EnumProperty.create("husk_type", HuskType.class);
    //? if <26.3 {
    public static final MapCodec<HuskBlock> CODEC = simpleCodec(HuskBlock::new);
    //?}

    public HuskBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HUSK_TYPE, HuskType.RESTORATION));
    }

    //? if <26.3 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HUSK_TYPE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HuskBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(HUSK_TYPE).holdsItems()) return;

        // Start above the shell, where the fireflies won't be hidden inside the block.
        for (int i = 0; i < 2; i++) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 2.0;
            double y = pos.getY() + 1.05 + random.nextDouble() * 0.75;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 2.0;
            level.addParticle(ParticleTypes.FIREFLY, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    /**
     * Explicitly prevent respawning at this block.
     * Per spec: Husks are never used as spawn points.
     */
    @Override
    public boolean isPossibleToRespawnInThis(BlockState state) {
        return false;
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

        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof HuskBlockEntity huskEntity)) {
            return InteractionResult.PASS;
        }

        // Delegate to the interaction handler
        return HuskInteractionHandler.handleInteraction(serverPlayer, huskEntity, state, serverLevel, pos);
    }

    //? if neoforge {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BreakBlockEvent event) {
        if (event.getState().getBlock() instanceof HuskBlock
                && event.getLevel().getBlockEntity(event.getPos()) instanceof HuskBlockEntity husk
                && !husk.isOwner(event.getPlayer())) {
            event.setCanceled(true);
        }
    }
    //?}


    /**
     * Prevent non-owners from breaking the block.
     * Returns 0 (unbreakable) for non-owners.
     */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof HuskBlockEntity huskEntity) {
            if (!huskEntity.isOwner(player)) {
                return 0.0f; // Unbreakable for non-owners
            }
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player instanceof ServerPlayer owner && level.getBlockEntity(pos) instanceof HuskBlockEntity husk
                && husk.isOwner(owner) && state.getValue(HUSK_TYPE).holdsItems()) {
            HuskRecoveryService.claim(owner, husk, true);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    //? if <=1.21.1 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof HuskBlockEntity husk) {
            HuskRecoveryService.preserveLegacy(husk);
        }
        super.onRemove(state, level, pos, next, moving);
    }
    *///?}
}
