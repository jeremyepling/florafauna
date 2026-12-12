package net.j40climb.florafauna.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class StoredBlockEntity extends BlockEntity {
    protected StoredBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected final void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(new ValueInput(tag, registries));
    }

    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input.tag(), input.registries());
    }

    @Override
    protected final void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        saveAdditional(new ValueOutput(tag, registries));
    }

    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output.tag(), output.registries());
    }
}
