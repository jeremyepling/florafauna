package net.j40climb.florafauna.common.block.husk;

import net.j40climb.florafauna.common.block.husk.HuskRecovery.Death;
import net.j40climb.florafauna.common.block.vacuum.InventoryDrops;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.common.symbiote.data.SymbioteState;
import net.j40climb.florafauna.platform.AttachmentAccess;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** A marker is a key, never an independent copy of its player's inventory. */
public final class HuskRecoveryService {
    private HuskRecoveryService() {}

    private static HuskRecovery records(Object holder) {
        return AttachmentAccess.existing(holder, FloraFaunaRegistry.HUSK_RECOVERY).orElse(HuskRecovery.EMPTY);
    }

    private static void save(Object holder, List<Death> deaths, Optional<UUID> active) {
        AttachmentAccess.set(holder, FloraFaunaRegistry.HUSK_RECOVERY, new HuskRecovery(List.copyOf(deaths), active));
    }

    private static boolean place(HuskPlacementHelper.Placement target, UUID owner, UUID id, boolean restoration) {
        var state = FloraFaunaRegistry.HUSK.get().defaultBlockState().setValue(HuskBlock.HUSK_TYPE,
                restoration ? HuskType.RESTORATION : HuskType.CONTAINER);
        if (!target.level().setBlock(target.pos(), state, 3)
                || !(target.level().getBlockEntity(target.pos()) instanceof HuskBlockEntity marker)) return false;
        marker.identify(owner, id);
        return true;
    }

    static void capture(ServerPlayer player, HuskPlacementHelper.Placement target, boolean restoration) {
        UUID id = UUID.randomUUID();
        if (!place(target, player.getUUID(), id, restoration)) return;

        // Only claim the vanilla inventory, armor and offhand. Leave Vanishing and extra slots to vanilla.
        Inventory inventory = player.getInventory();
        var items = new ArrayList<ItemStack>(HuskBlockEntity.TOTAL_SLOTS);
        for (int i = 0; i < HuskBlockEntity.TOTAL_SLOTS; i++) {
            ItemStack stack = inventory.getItem(i);
            items.add(stack.isEmpty() || EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)
                    ? ItemStack.EMPTY : stack.copy());
        }
        var previous = records(player);
        var deaths = new ArrayList<>(previous.deaths());
        var pos = GlobalPos.of(target.level().dimension(), target.pos());
        deaths.add(new Death(id, player.getUUID(), pos, restoration, List.copyOf(items)));
        save(player, deaths, restoration ? Optional.of(id) : previous.active());
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty()) inventory.setItem(i, ItemStack.EMPTY);
        }
        if (restoration) {
            var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
            AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                    data.withSymbioteState(SymbioteState.BONDED_WEAKENED).withRestorationHusk(pos.pos(), pos.dimension(), true));
        }
    }

    public static ItemStack storedItem(ServerPlayer player, UUID deathId, int slot) {
        for (Death death : records(player).deaths()) {
            if (death.owner().equals(player.getUUID()) && death.id().equals(deathId)) return death.items().get(slot).copy();
        }
        return ItemStack.EMPTY;
    }

    private static boolean tracked(PlayerSymbioteData data, Death death) {
        return death.restoration() && data.symbioteState() == SymbioteState.BONDED_WEAKENED
                && data.restorationHuskActive() && death.marker().dimension().equals(data.restorationHuskDim())
                && death.marker().pos().equals(data.restorationHuskPos());
    }

    /** Before migration only the block knew its contents. Keep those even if the owner is offline. */
    static void preserveLegacy(HuskBlockEntity marker) {
        if (!(marker.getLevel() instanceof ServerLevel level) || marker.getDeathId() != null
                || marker.getOwnerUUID() == null || marker.getBlockState().getValue(HuskBlock.HUSK_TYPE) == HuskType.BROKEN) return;
        var world = level.getServer().overworld();
        var pending = new ArrayList<>(records(world).deaths());
        var death = legacy(marker, level);
        pending.add(death);
        save(world, pending, Optional.empty());
        marker.retireLegacyItems(death.id());
    }

    private static Death legacy(HuskBlockEntity marker, ServerLevel level) {
        return new Death(UUID.randomUUID(), marker.getOwnerUUID(), GlobalPos.of(level.dimension(), marker.getBlockPos()),
                marker.getBlockState().getValue(HuskBlock.HUSK_TYPE).restoresAbilities(), marker.legacyItems());
    }

    private static void adopt(ServerPlayer player, Death death) {
        var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
        var previous = records(player);
        var deaths = new ArrayList<>(previous.deaths());
        deaths.add(death);
        save(player, deaths, previous.active().isEmpty() && tracked(data, death) ? Optional.of(death.id()) : previous.active());
    }

    static boolean claim(ServerPlayer player, HuskBlockEntity marker, boolean mine) {
        if (!(marker.getLevel() instanceof ServerLevel level) || !marker.isOwner(player)
                || level.getBlockEntity(marker.getBlockPos()) != marker
                || !marker.getBlockState().getValue(HuskBlock.HUSK_TYPE).holdsItems()) return false;
        if (marker.getDeathId() == null) {
            var legacy = legacy(marker, level);
            adopt(player, legacy);
            marker.retireLegacyItems(legacy.id());
        }
        var previous = records(player);
        var position = GlobalPos.of(level.dimension(), marker.getBlockPos());
        for (Death death : previous.deaths()) {
            if (!death.owner().equals(player.getUUID()) || !death.id().equals(marker.getDeathId())
                    || !death.marker().equals(position)) continue;

            var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
            boolean restore = previous.active().filter(death.id()::equals).isPresent() && tracked(data, death);
            var deaths = new ArrayList<>(previous.deaths());
            deaths.remove(death);
            var active = previous.active().filter(id -> !death.id().equals(id));
            // Retire the claim before any world or inventory callback can re-enter it.
            save(player, deaths, active);
            if (restore) {
                AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                        data.withSymbioteState(SymbioteState.BONDED_ACTIVE).clearRestorationHusk());
                player.sendSystemMessage(Component.translatable("symbiote.florafauna.abilities_restored")
                        .withStyle(style -> style.withColor(0x9B59B6).withItalic(true)));
            }
            if (mine) {
                for (ItemStack item : death.items()) InventoryDrops.release(level, position.pos(), item);
                return true;
            }
            var remainder = new ArrayList<ItemStack>();
            boolean transferred = false;
            for (int i = 0; i < death.items().size(); i++) {
                ItemStack stack = death.items().get(i).copy();
                if (!stack.isEmpty()) insert(player.getInventory(), i, stack);
                transferred |= stack.getCount() < death.items().get(i).getCount();
                remainder.add(stack);
            }
            if (remainder.stream().allMatch(ItemStack::isEmpty)) {
                level.setBlock(position.pos(), marker.getBlockState().setValue(HuskBlock.HUSK_TYPE, HuskType.BROKEN), 3);
            } else {
                var current = records(player);
                var remaining = new ArrayList<>(current.deaths());
                remaining.add(new Death(death.id(), death.owner(), position, death.restoration(), List.copyOf(remainder)));
                save(player, remaining, current.active());
            }
            return transferred;
        }
        return false;
    }

    private static void insert(Inventory inventory, int original, ItemStack stack) {
        if (inventory.getItem(original).isEmpty()) {
            inventory.setItem(original, stack.copy());
            stack.setCount(0);
            return;
        }
        // Never give Inventory.add a creative-mode remainder to discard.
        while (!stack.isEmpty()) {
            int slot = inventory.getSlotWithRemainingSpace(stack);
            if (slot < 0) slot = inventory.getFreeSlot();
            if (slot < 0) return;
            var current = inventory.getItem(slot);
            int accepted = Math.min(stack.getCount(), inventory.getMaxStackSize(stack) - current.getCount());
            if (accepted <= 0) return;
            inventory.setItem(slot, stack.copyWithCount(current.getCount() + accepted));
            stack.shrink(accepted);
        }
    }

    /** Check loaded locations only. Arriving near a lost marker repairs it without forcing distant chunks. */
    public static void repairMarkers(ServerPlayer player) {
        var world = player.level().getServer().overworld();
        var pending = records(world);
        if (!pending.deaths().isEmpty()) {
            var unclaimed = new ArrayList<>(pending.deaths());
            for (Death death : pending.deaths()) {
                if (death.owner().equals(player.getUUID())) {
                    adopt(player, death);
                    unclaimed.remove(death);
                }
            }
            if (unclaimed.size() != pending.deaths().size()) save(world, unclaimed, Optional.empty());
        }
        var recovery = records(player);
        for (Death death : recovery.deaths()) {
            if (!death.owner().equals(player.getUUID())) continue;
            var pos = death.marker().pos();
            var level = world.getServer().getLevel(death.marker().dimension());
            if (level != null && !level.hasChunkAt(pos)) continue;
            if (level != null && level.getBlockEntity(pos) instanceof HuskBlockEntity marker && marker.isOwner(player)
                    && death.id().equals(marker.getDeathId()) && marker.getBlockState().getValue(HuskBlock.HUSK_TYPE).holdsItems()) continue;
            var target = level == null ? HuskPlacementHelper.findPlacementPosition(player, player.blockPosition(), (ServerLevel) player.level())
                    : HuskPlacementHelper.findPlacementPosition(player, pos, level);
            if (target == null || !place(target, death.owner(), death.id(), death.restoration())) continue;
            var current = records(player);
            var deaths = new ArrayList<>(current.deaths());
            deaths.remove(death);
            deaths.add(death.at(GlobalPos.of(target.level().dimension(), target.pos())));
            save(player, deaths, current.active());
            if (current.active().filter(death.id()::equals).isPresent()) {
                var data = AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);
                AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA,
                        data.withRestorationHusk(target.pos(), target.level().dimension(), true));
            }
        }
    }
}
