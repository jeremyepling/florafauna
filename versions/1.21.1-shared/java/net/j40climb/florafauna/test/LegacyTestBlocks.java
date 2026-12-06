package net.j40climb.florafauna.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class LegacyTestBlocks {
    private LegacyTestBlocks() {}

    public static BlockEntity get(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    public static <T extends BlockEntity> T get(GameTestHelper helper, BlockPos pos, Class<T> type) {
        return type.cast(get(helper, pos));
    }
}
