package net.j40climb.florafauna.common.block.containmentchamber;

import net.j40climb.florafauna.common.symbiote.item.DormantSymbioteItem;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.j40climb.florafauna.common.block.vacuum.InventoryDrops;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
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
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for the Symbiote Containment Chamber.
 * Stores a symbiote item and feeding items to unlock abilities on the symbiote.
 * Slot 0: Symbiote item
 * Slot 1: Feeding items
 */
public class ContainmentChamberBlockEntity extends BlockEntity implements MenuProvider {
    public final ItemStacksResourceHandler handler = new ItemStacksResourceHandler(2) {
        @Override
        public boolean isValid(int index, ItemResource resource) {
            // Slot 0 only accepts DormantSymbioteItem
            if (index == 0) {
                return resource.getItem() instanceof DormantSymbioteItem;
            }
            return true;
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            super.onContentsChanged(index, previousContents);
            setChanged();
            if (!draining && level != null && !level.isClientSide()) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        protected int getCapacity(int index, ItemResource resource) {
            if (index == 0) {
                return 1;
            }
            return resource.isEmpty() ? 64 : resource.getMaxStackSize();
        }
    };

    protected final ContainerData data;
    private int progress = 0;
    private int maxProgress = 72;

    public ContainmentChamberBlockEntity(BlockPos pos, BlockState blockState) {
        super(FloraFaunaRegistry.CONTAINMENT_CHAMBER_BE.get(), pos, blockState);
        data = new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> ContainmentChamberBlockEntity.this.progress;
                    case 1 -> ContainmentChamberBlockEntity.this.maxProgress;
                    default -> 0;
                };
            }

            @Override
            public void set(int i, int value) {
                switch (i) {
                    case 0 -> ContainmentChamberBlockEntity.this.progress = value;
                    case 1 -> ContainmentChamberBlockEntity.this.maxProgress = value;
                }
            }

            @Override
            public int getCount() {
                return 2;
            }
        };
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.florafauna.containment_chamber");

    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ContainmentChamberMenu(containerId, playerInventory, this, this.data);
    }

    //? if neoforge && >=26.4 {
    /*@Override
    public void writeClientSideData(net.minecraft.server.level.ServerPlayer player, AbstractContainerMenu menu,
                                    net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(getBlockPos());
    }
    *///?}

    private boolean draining;

    public boolean isCurrent(Player player) {
        return !draining && !isRemoved() && level != null && level == player.level()
                && level.getBlockEntity(worldPosition) == this;
    }

    public void drops() {
        if (draining || !(level instanceof net.minecraft.server.level.ServerLevel server)) return;
        draining = true;
        for (int i = 0; i < handler.size(); i++) {
            int amount = handler.getAmountAsInt(i);
            if (amount == 0) continue;
            ItemStack stack = handler.getResource(i).toStack(amount);
            handler.set(i, ItemResource.EMPTY, 0);
            InventoryDrops.release(server, worldPosition, stack);
        }
    }
//? if >1.21.1 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        drops();
        super.preRemoveSideEffects(pos, state);
    }
//?}

    @Override
    protected void saveAdditional(ValueOutput output) {
        handler.serialize(output);
        output.putInt("growth_chamber.progress", progress);
        output.putInt("growth_chamber.max_progress", maxProgress);

        super.saveAdditional(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);

        handler.deserialize(input);
        progress = input.getIntOr("growth_chamber.progress", 0);
        maxProgress = input.getIntOr("growth_chamber.max_progress", 0);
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
