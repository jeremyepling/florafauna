package net.j40climb.florafauna.common.block.containmentchamber;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A containment chamber block that houses a symbiote.
 * Items can be inserted to feed the symbiote and unlock abilities.
 */
public class ContainmentChamberBlock extends BaseEntityBlock {

    //? if <26.3 {
    public static final MapCodec<ContainmentChamberBlock> CODEC = simpleCodec(ContainmentChamberBlock::new);
    //?}

    public ContainmentChamberBlock(Properties properties) {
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
        return new ContainmentChamberBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // Use MODEL for custom block model, ENTITYBLOCK_ANIMATED for animated via block entity renderer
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
        if (!level.isClientSide()) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof ContainmentChamberBlockEntity chamber) {
                if (player instanceof ServerPlayer serverPlayer) {
                    //? if neoforge {
                    //? if >=26.4 {
                    /*serverPlayer.openMenu(chamber);
                    *///?} else {
                    serverPlayer.openMenu(new SimpleMenuProvider(chamber, Component.translatable("block.florafauna.containment_chamber")), pos);
                    //?}
                    //?} else {
                    /*serverPlayer.openMenu(new net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider<net.minecraft.core.BlockPos>() {
                        public net.minecraft.core.BlockPos getScreenOpeningData(ServerPlayer player) { return pos; }
                        public net.minecraft.network.chat.Component getDisplayName() { return chamber.getDisplayName(); }
                        public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inventory, Player player) { return chamber.createMenu(id, inventory, player); }
                    });
                    *///?}
                }
            }
        }
        return InteractionResult.SUCCESS;
    }
    //? if <=1.21.1 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof ContainmentChamberBlockEntity chamber) chamber.drops();
        super.onRemove(state, level, pos, next, moving);
    }
    *///?}
}
