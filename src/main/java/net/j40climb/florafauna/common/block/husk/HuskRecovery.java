package net.j40climb.florafauna.common.block.husk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Private server data. The player's inventory and its unclaimed remainders save together. */
public record HuskRecovery(List<Death> deaths, Optional<UUID> active) {
    public static final HuskRecovery EMPTY = new HuskRecovery(List.of(), Optional.empty());

    public record Death(UUID id, UUID owner, GlobalPos marker, boolean restoration, List<ItemStack> items) {
        static final Codec<Death> CODEC = RecordCodecBuilder.create(b -> b.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Death::id),
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Death::owner),
                GlobalPos.CODEC.fieldOf("marker").forGetter(Death::marker),
                Codec.BOOL.fieldOf("restoration").forGetter(Death::restoration),
                ItemStack.OPTIONAL_CODEC.listOf(HuskBlockEntity.TOTAL_SLOTS, HuskBlockEntity.TOTAL_SLOTS)
                        .fieldOf("items").forGetter(Death::items)
        ).apply(b, Death::new));

        Death at(GlobalPos destination) {
            return new Death(id, owner, destination, restoration, items);
        }
    }

    public static final Codec<HuskRecovery> CODEC = RecordCodecBuilder.create(b -> b.group(
            Death.CODEC.listOf().fieldOf("deaths").forGetter(HuskRecovery::deaths),
            UUIDUtil.CODEC.optionalFieldOf("active").forGetter(HuskRecovery::active)
    ).apply(b, HuskRecovery::new));
}
