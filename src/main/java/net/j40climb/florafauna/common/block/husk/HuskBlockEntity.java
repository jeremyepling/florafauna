package net.j40climb.florafauna.common.block.husk;

import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//? if neoforge {
import net.neoforged.neoforge.transfer.item.ItemResource;
//?} else {
/*import net.j40climb.florafauna.platform.transfer.item.ItemResource;
*///?}
//? if neoforge {
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
//?} else {
/*import net.j40climb.florafauna.platform.transfer.item.ItemStacksResourceHandler;
*///?}
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Block entity for the Symbiotic Husk.
 * Identifies a server-side death record. Only pre-migration husks contain items.
 *
 * Slot layout:
 * - 0-35: Main inventory (hotbar 0-8 + main 9-35)
 * - 36-39: Armor slots (feet, legs, chest, head)
 * - 40: Offhand slot
 */
public class HuskBlockEntity extends BlockEntity {
    /**
     * Total slots: 36 main inventory + 4 armor + 1 offhand = 41
     */
    public static final int TOTAL_SLOTS = 41;

    /**
     * Slot indices for inventory mapping
     */
    public static final int MAIN_INV_START = 0;
    public static final int MAIN_INV_END = 36;
    public static final int ARMOR_START = 36;
    public static final int ARMOR_END = 40;
    public static final int OFFHAND_SLOT = 40;

    // Read legacy saves until the owner first claims the husk or the marker is removed.
    public final ItemStacksResourceHandler handler = new ItemStacksResourceHandler(TOTAL_SLOTS) {
        @Override
        public boolean isValid(int index, ItemResource resource) {
            return true; // Accept any item in any slot
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            super.onContentsChanged(index, previousContents);
            setChanged();
        }

        @Override
        protected int getCapacity(int index, ItemResource resource) {
            return 64;
        }
    };

    @Nullable
    private UUID ownerUUID;
    @Nullable
    private UUID deathId;

    @Nullable
    public UUID getDeathId() {
        return deathId;
    }

    void identify(UUID owner, UUID id) {
        this.deathId = id;
        setOwner(owner);
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public HuskBlockEntity(BlockPos pos, BlockState blockState) {
        super(FloraFaunaRegistry.HUSK_BE.get(), pos, blockState);
    }

    /**
     * Set the owner of this husk.
     */
    public void setOwner(UUID uuid) {
        this.ownerUUID = uuid;
        setChanged();
    }

    /**
     * Get the owner UUID.
     */
    @Nullable
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    /**
     * Check if the given player is the owner of this husk.
     */
    public boolean isOwner(Player player) {
        return ownerUUID != null && ownerUUID.equals(player.getUUID());
    }

    List<ItemStack> legacyItems() {
        return IntStream.range(0, TOTAL_SLOTS)
                .mapToObj(i -> handler.getResource(i).toStack(handler.getAmountAsInt(i))).toList();
    }

    void retireLegacyItems(UUID id) {
        identify(ownerUUID, id);
        for (int i = 0; i < TOTAL_SLOTS; i++) {
            if (!handler.getResource(i).isEmpty()) handler.set(i, ItemResource.EMPTY, 0);
        }
    }

    public boolean isEmpty() {
        if (deathId != null) return getBlockState().getValue(HuskBlock.HUSK_TYPE) == HuskType.BROKEN;
        return legacyItems().stream().allMatch(ItemStack::isEmpty);
    }

    //? if >1.21.1 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        HuskRecoveryService.preserveLegacy(this);
        super.preRemoveSideEffects(pos, state);
    }
    //?}

    @Override
    protected void saveAdditional(ValueOutput output) {
        if (deathId == null) handler.serialize(output);
        else output.store("husk.death", net.minecraft.core.UUIDUtil.CODEC, deathId);
        if (ownerUUID != null) {
            output.putLong("husk.owner_most", ownerUUID.getMostSignificantBits());
            output.putLong("husk.owner_least", ownerUUID.getLeastSignificantBits());
        }
        super.saveAdditional(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        deathId = input.read("husk.death", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        if (deathId == null && (level == null || !level.isClientSide())) handler.deserialize(input);

        long most = input.getLongOr("husk.owner_most", 0);
        long least = input.getLongOr("husk.owner_least", 0);
        if (most != 0 || least != 0) {
            ownerUUID = new UUID(most, least);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (ownerUUID != null) {
            tag.putLong("husk.owner_most", ownerUUID.getMostSignificantBits());
            tag.putLong("husk.owner_least", ownerUUID.getLeastSignificantBits());
        }
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
