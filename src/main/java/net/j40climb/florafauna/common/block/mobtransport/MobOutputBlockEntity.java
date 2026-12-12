package net.j40climb.florafauna.common.block.mobtransport;

import net.j40climb.florafauna.Config;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Block entity for MobOutput - destination where captured mobs emerge.
 * <p>
 * Features:
 * - Receives tickets from paired MobInputs
 * - Spawns mobs when tickets are ready for release
 * - Tracks all paired MobInputs
 * - Can grow new MobInputs when bonemealed
 */
public class MobOutputBlockEntity extends MobStationBlockEntity {
    private static final String KEY_PAIRED_INPUTS = "paired_inputs";

    // Paired MobInput positions
    private final Set<BlockPos> pairedInputs = new HashSet<>();

    private boolean blocked;

    // Release cooldown
    private int releaseCooldown = 0;

    public MobOutputBlockEntity(BlockPos pos, BlockState state) {
        super(FloraFaunaRegistry.MOB_OUTPUT_BE.get(), pos, state, "pending_release");
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) {
            return;
        }

        saveUpgradeIfNeeded();
        tickRelease(level, pos);
    }

    private void tickRelease(Level level, BlockPos pos) {
        releaseCooldown--;
        if (releaseCooldown > 0) {
            return;
        }
        releaseCooldown = Config.releaseCheckIntervalTicks;

        if (count() == 0) return;
        var server = (ServerLevel) level;
        if (transfers().releaseNext(server, station(), false)) {
            blocked = false;
            server.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1.0f, 0.8f + server.getRandom().nextFloat() * 0.4f);
        } else {
            blocked = true;
        }
    }

    public boolean acceptTicket(CapturedMobTicket ticket) {
        return level instanceof ServerLevel && !isRemoved() && level.getBlockEntity(worldPosition) == this
                && transfers().store(station(), station().id(), ticket, MobTransferData.OUTPUT_CAPACITY);
    }

    boolean hasCapacity() {
        return count() < MobTransferData.OUTPUT_CAPACITY;
    }

    boolean blocked() {
        return blocked && count() > 0;
    }

    boolean hasInput(BlockPos pos) {
        return pairedInputs.contains(pos);
    }

    /**
     * Registers a MobInput as paired.
     *
     * @param inputPos The MobInput position
     */
    public void pairInput(BlockPos inputPos) {
        if (pairedInputs.add(inputPos)) {
            setChanged();
        }
    }

    /**
     * Unregisters a MobInput.
     *
     * @param inputPos The MobInput position
     */
    public void unpairInput(BlockPos inputPos) {
        if (pairedInputs.remove(inputPos)) {
            setChanged();
        }
    }

    /**
     * Gets the number of paired inputs.
     */
    public int getInputCount() {
        return pairedInputs.size();
    }

    /**
     * Gets the number of mobs pending release.
     */
    public int getPendingReleaseCount() {
        return count();
    }

    /**
     * Gets a copy of all paired input positions.
     */
    public Set<BlockPos> getPairedInputs() {
        return new HashSet<>(pairedInputs);
    }

    /**
     * Release each mob immediately and keep failed tickets and their links for a retry.
     */
    boolean releaseBeforeRemoval(ServerLevel level) {
        if (!transfers().releaseForRemoval(level, station())) return false;

        // Unpair all inputs
        for (BlockPos inputPos : new HashSet<>(pairedInputs)) {
            if (!level.hasChunkAt(inputPos)) continue;
            BlockEntity be = level.getBlockEntity(inputPos);
            if (be instanceof MobInputBlockEntity input && input.isPairedTo(this)) {
                input.unpairOutput();
            }
        }
        pairedInputs.clear();
        return true;
    }

    // ==================== SERIALIZATION ====================

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);

        output.store(KEY_PAIRED_INPUTS, BlockPos.CODEC.listOf(), pairedInputs.stream().toList());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);

        pairedInputs.clear();
        input.read(KEY_PAIRED_INPUTS, BlockPos.CODEC.listOf()).ifPresent(pairedInputs::addAll);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return new CompoundTag();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
