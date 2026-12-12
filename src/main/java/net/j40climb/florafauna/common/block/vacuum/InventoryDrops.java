package net.j40climb.florafauna.common.block.vacuum;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.j40climb.florafauna.common.util.LevelSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.List;

//? if neoforge {
import net.j40climb.florafauna.FloraFauna;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
//?}

/** A detached inventory cannot take a rejected drop back. Retain it in its dimension instead. */
//? if neoforge {
@EventBusSubscriber(modid = FloraFauna.MOD_ID)
//?}
public final class InventoryDrops extends LevelSavedData {
    private record Drop(BlockPos pos, ItemStack stack) {
        static final Codec<Drop> CODEC = RecordCodecBuilder.create(b -> b.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Drop::pos),
                ItemStack.CODEC.fieldOf("stack").forGetter(Drop::stack)
        ).apply(b, Drop::new));

        boolean spawn(ServerLevel level) {
            var entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
            entity.setDefaultPickUpDelay();
            return level.addFreshEntity(entity);
        }
    }

    private static final Type<InventoryDrops> TYPE = createType("pending_inventory_drops",
            () -> new InventoryDrops(List.of()), Drop.CODEC.listOf().fieldOf("drops").codec()
                    .xmap(InventoryDrops::new, data -> List.copyOf(data.pending)));
    private final ArrayDeque<Drop> pending;

    private InventoryDrops(List<Drop> drops) {
        pending = new ArrayDeque<>(drops);
    }

    /** Takes ownership of a stack already removed from its source. */
    public static void release(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) return;
        var drop = new Drop(pos.immutable(), stack);
        if (!drop.spawn(level)) {
            InventoryDrops data = TYPE.get(level);
            data.pending.addLast(drop);
            data.setDirty();
        }
    }

    //? if neoforge {
    @SubscribeEvent
    public static void afterTick(ServerTickEvent.Post event) {
        event.getServer().getAllLevels().forEach(InventoryDrops::tick);
    }
    //?}

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 20 != 0) return;
        InventoryDrops data = TYPE.get(level);
        int budget = Math.min(16, data.pending.size());
        for (int i = 0; i < budget; i++) {
            var drop = data.pending.removeFirst();
            if (level.hasChunkAt(drop.pos()) && drop.spawn(level)) data.setDirty();
            else data.pending.addLast(drop);
        }
    }
}
