package net.j40climb.florafauna.common.block.mobtransport;

import com.mojang.serialization.Codec;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.j40climb.florafauna.Config;
import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.common.util.LevelSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
//? if neoforge {
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
//?}

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.*;

/**
 * Sole owner of captured mobs in a dimension. A mob UUID identifies exactly one pending transfer.
 * A handoff changes only the station index, never copying or removing the snapshot.
 */
//? if neoforge {
@EventBusSubscriber(modid = FloraFauna.MOD_ID)
//?}
public final class MobTransferData extends LevelSavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int OUTPUT_CAPACITY = 32;
    // At most 2 MiB of serialized tickets per output and 1.25 MiB per configured input.
    private static final int MAX_TICKET_BYTES = 64 * 1024;
    private static final int RECOVERY_BUDGET = 8;

    record Station(UUID id, BlockPos pos) {
        static final Codec<Station> CODEC = RecordCodecBuilder.create(b -> b.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Station::id),
                BlockPos.CODEC.fieldOf("pos").forGetter(Station::pos)
        ).apply(b, Station::new));
    }

    private record Transfer(Station holder, Optional<UUID> outputId, CapturedMobTicket ticket) {
        static final Codec<Transfer> CODEC = RecordCodecBuilder.create(b -> b.group(
                Station.CODEC.fieldOf("holder").forGetter(Transfer::holder),
                UUIDUtil.CODEC.optionalFieldOf("output").forGetter(Transfer::outputId),
                CapturedMobTicket.CODEC.fieldOf("ticket").forGetter(Transfer::ticket)
        ).apply(b, Transfer::new));

        boolean targets(ServerLevel level, Station output) {
            return outputId.map(output.id()::equals).orElse(true)
                    && output.pos().equals(ticket.destinationPos())
                    && level.dimension().equals(ticket.destinationDim());
        }
    }

    private static final Codec<MobTransferData> CODEC = RecordCodecBuilder.create(b -> b.group(
            Transfer.CODEC.listOf().fieldOf("transfers").forGetter(data -> List.copyOf(data.transfers.values())),
            Transfer.CODEC.listOf().optionalFieldOf("quarantine", List.of()).forGetter(data -> data.quarantine)
    ).apply(b, MobTransferData::new));
    private static final Type<MobTransferData> TYPE = createType("mob_transfers", MobTransferData::new, CODEC);

    private final LinkedHashMap<UUID, Transfer> transfers = new LinkedHashMap<>();
    private final Map<Station, Deque<UUID>> queues = new HashMap<>();
    private final Set<UUID> releasing = new HashSet<>();
    private final Set<UUID> reported = new HashSet<>();
    // Conflicting legacy records are retained for inspection but never authorize a second payout.
    private final List<Transfer> quarantine = new ArrayList<>();

    private MobTransferData() {}

    private MobTransferData(List<Transfer> saved, List<Transfer> quarantined) {
        quarantine.addAll(quarantined);
        saved.forEach(this::importTransfer);
    }

    private void importTransfer(Transfer transfer) {
        if (register(transfer)) return;
        if (!quarantine.contains(transfer) && !transfers.containsValue(transfer)) {
            LOGGER.warn("Quarantining transport record at {} for {} with missing or conflicting UUID",
                    transfer.holder(), transfer.ticket().entityTypeId());
            quarantine.add(transfer);
        }
    }

    public static MobTransferData get(ServerLevel level) {
        return TYPE.get(level);
    }

    public int size() {
        return transfers.size();
    }

    public boolean contains(UUID id) {
        return transfers.containsKey(id);
    }

    int size(Station station) {
        var queue = queues.get(station);
        return queue == null ? 0 : queue.size();
    }

    List<CapturedMobTicket> tickets(Station station) {
        var queue = queues.get(station);
        if (queue == null) return List.of();
        return queue.stream().map(id -> transfers.get(id).ticket()).toList();
    }

    boolean bindRoute(ServerLevel level, Station input, Station output) {
        var queue = queues.get(input);
        if (queue == null) return true;
        if (!queue.stream().allMatch(id -> transfers.get(id).targets(level, output))) return false;
        // A legacy route knew only coordinates. Pin its first validated output across future unlinks.
        for (UUID id : queue) {
            Transfer transfer = transfers.get(id);
            if (transfer.outputId().isEmpty()) {
                transfers.put(id, new Transfer(input, Optional.of(output.id()), transfer.ticket()));
                setDirty();
            }
        }
        return true;
    }

    private void enqueue(Station station, UUID id) {
        queues.computeIfAbsent(station, ignored -> new ArrayDeque<>()).addLast(id);
    }

    private void dequeue(Station station, UUID id) {
        var queue = queues.get(station);
        queue.remove(id);
        if (queue.isEmpty()) queues.remove(station);
    }

    private boolean register(Transfer transfer) {
        var uuid = transfer.ticket().entityNbt().get("UUID");
        if (uuid == null) return false;
        UUID id = UUIDUtil.CODEC.parse(NbtOps.INSTANCE, uuid).result().orElse(null);
        if (id == null || transfers.putIfAbsent(id, transfer) != null) return false;
        enqueue(transfer.holder(), id);
        return true;
    }

    boolean store(Station station, UUID outputId, CapturedMobTicket ticket, int limit) {
        if (size(station) >= limit) return false;
        try (var sink = new DataOutputStream(OutputStream.nullOutputStream())) {
            NbtIo.writeAnyTag(CapturedMobTicket.CODEC.encodeStart(NbtOps.INSTANCE, ticket).getOrThrow(), sink);
            if (sink.size() > MAX_TICKET_BYTES) return false;
        } catch (IOException | IllegalStateException invalid) {
            return false;
        }
        if (!register(new Transfer(station, Optional.ofNullable(outputId), ticket))) return false;
        setDirty();
        return true;
    }

    // Older saves may exceed today's limits. Never truncate an existing queue during upgrade.
    void migrate(Station station, UUID outputId, CapturedMobTicket ticket) {
        importTransfer(new Transfer(station, Optional.ofNullable(outputId), ticket));
        setDirty();
    }

    boolean handoff(ServerLevel level, Station input, Station output, CapturedMobTicket ticket) {
        if (!queues.containsKey(input) || size(output) >= OUTPUT_CAPACITY) return false;
        for (UUID id : queues.get(input)) {
            Transfer transfer = transfers.get(id);
            if (transfer.ticket() != ticket) continue;
            if (releasing.contains(id) || !transfer.targets(level, output)) return false;
            dequeue(input, id);
            enqueue(output, id);
            transfers.put(id, new Transfer(output, Optional.of(output.id()), ticket));
            setDirty();
            return true;
        }
        return false;
    }

    // One bounded attempt per interval. A veto or a future deadline goes to the back of the line.
    boolean releaseNext(ServerLevel level, Station station, boolean emergency) {
        var queue = queues.get(station);
        if (queue == null) return false;
        UUID id = queue.removeFirst();
        queue.addLast(id);
        Transfer transfer = transfers.get(id);
        if (!emergency && !transfer.ticket().isReady(level.getGameTime())) return false;
        return release(level, id, transfer);
    }

    private boolean release(ServerLevel level, UUID id, Transfer transfer) {
        if (!releasing.add(id)) return false;
        try {
            // A portal or a mismatched save may leave the original alive in another level.
            for (ServerLevel world : level.getServer().getAllLevels()) {
                if (world.getEntity(id) != null) {
                    if (reported.add(id)) LOGGER.warn("Holding passenger {} at {} because its UUID is live in {}",
                            id, transfer.holder(), world.dimension());
                    return false;
                }
            }
            if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .getOptional(transfer.ticket().entityTypeId()).isEmpty()) {
                if (reported.add(id)) LOGGER.warn("Holding passenger {} at {} until entity type {} is available",
                        id, transfer.holder(), transfer.ticket().entityTypeId());
                return false;
            }
            if (!transfer.ticket().release(level, transfer.holder().pos(), id)) return false;
            reported.remove(id);
            dequeue(transfer.holder(), id);
            transfers.remove(id);
            setDirty();
            return true;
        } finally {
            releasing.remove(id);
        }
    }

    boolean releaseForRemoval(ServerLevel level, Station station) {
        int attempts = Math.min(size(station), OUTPUT_CAPACITY);
        for (int i = 0; i < attempts; i++) releaseNext(level, station, true);
        return size(station) == 0;
    }

    //? if neoforge {
    @SubscribeEvent
    public static void afterLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) tick(level);
    }
    //?}

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % Math.max(1, Config.releaseCheckIntervalTicks) == 0) {
            get(level).recoverOrphans(level);
        }
    }

    /** Direct terrain destruction bypasses player and explosion hooks. Never force a chunk to load. */
    public void recoverOrphans(ServerLevel level) {
        int budget = Math.min(RECOVERY_BUDGET, transfers.size());
        while (budget-- > 0 && !transfers.isEmpty()) {
            var entry = transfers.firstEntry();
            UUID id = entry.getKey();
            Transfer transfer = entry.getValue();
            transfers.putLast(id, transfer);
            Station owner = transfer.holder();
            if (!level.hasChunkAt(owner.pos())) continue;
            var block = level.getBlockEntity(owner.pos());
            if (block instanceof MobStationBlockEntity station && owner.equals(station.station())) continue;
            release(level, id, transfer);
        }
    }
}
