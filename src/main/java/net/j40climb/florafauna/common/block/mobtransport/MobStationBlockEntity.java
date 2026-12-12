package net.j40climb.florafauna.common.block.mobtransport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;
import java.util.UUID;

/** Stable station key. Only pre-upgrade chunks can contain inline tickets. */
public abstract class MobStationBlockEntity extends BlockEntity {
    private MobTransferData.Station station;
    private final String legacyKey;
    private List<CapturedMobTicket> legacy = List.of();
    private boolean needsSave;

    MobStationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String legacyKey) {
        super(type, pos, state);
        station = new MobTransferData.Station(UUID.randomUUID(), pos.immutable());
        this.legacyKey = legacyKey;
    }

    final MobTransferData.Station station() {
        return station;
    }

    final MobTransferData transfers() {
        return MobTransferData.get((ServerLevel) level);
    }

    final int count() {
        return level instanceof ServerLevel ? transfers().size(station) : legacy.size();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        migrate();
    }

    private void migrate() {
        if (!(level instanceof ServerLevel) || legacy.isEmpty()) return;
        for (CapturedMobTicket ticket : legacy) {
            transfers().migrate(station, null, ticket);
        }
        legacy = List.of();
        needsSave = true;
    }

    final void saveUpgradeIfNeeded() {
        if (needsSave) {
            needsSave = false;
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("station_id", UUIDUtil.CODEC, station.id());
        if (!legacy.isEmpty()) output.store(legacyKey, CapturedMobTicket.CODEC.listOf(), legacy);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        var id = input.read("station_id", UUIDUtil.CODEC);
        needsSave = id.isEmpty();
        station = new MobTransferData.Station(id.orElseGet(UUID::randomUUID), worldPosition.immutable());
        legacy = input.read(legacyKey, CapturedMobTicket.CODEC.listOf()).orElse(List.of());
        migrate();
    }
}
