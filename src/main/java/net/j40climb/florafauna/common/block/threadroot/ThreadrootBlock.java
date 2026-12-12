package net.j40climb.florafauna.common.block.threadroot;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
//? if >=26.3 {
/*import net.minecraft.world.level.block.BonemealSource;
*///?}
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ThreadrootBlock extends BushBlock implements BonemealableBlock {
    //? if <=1.21.1 {
    /*private static final com.mojang.serialization.MapCodec<ThreadrootBlock> CODEC = simpleCodec(ThreadrootBlock::new);

    @Override
    protected com.mojang.serialization.MapCodec<ThreadrootBlock> codec() {
        return CODEC;
    }
    *///?}
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 12, 13);

    public ThreadrootBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    //? if <26.3 {
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    //?} else {
    /*public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
    *///?}
        return true;
    }

    @Override
    //? if <26.3 {
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    //?} else {
    /*public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
    *///?}
        return true;
    }

    @Override
    //? if <26.3 {
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    //?} else {
    /*public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
    *///?}
        popResource(level, pos, new ItemStack(asItem()));
    }
}
