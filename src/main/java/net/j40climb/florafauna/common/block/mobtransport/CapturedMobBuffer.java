package net.j40climb.florafauna.common.block.mobtransport;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A station views its saved transfers. Only standalone buffers own an in-memory list. */
public final class CapturedMobBuffer {
    private final MobInputBlockEntity input;
    private final List<CapturedMobTicket> detached;
    private final int maxSize;

    public CapturedMobBuffer(int maxSize) {
        this(null, maxSize);
    }

    CapturedMobBuffer(MobInputBlockEntity input, int maxSize) {
        this.input = input;
        this.maxSize = maxSize;
        detached = input == null ? new ArrayList<>() : List.of();
    }

    public int size() {
        return input == null ? detached.size() : input.count();
    }

    public int getMaxSize() {
        return maxSize;
    }

    public boolean canAccept() {
        return size() < maxSize;
    }

    public boolean isFull() {
        return !canAccept();
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    public boolean add(CapturedMobTicket ticket) {
        if (!canAccept()) return false;
        return input == null ? detached.add(ticket) : input.store(ticket);
    }

    public List<CapturedMobTicket> getTickets() {
        return input == null ? List.copyOf(detached) : input.transfers().tickets(input.station());
    }

    public Optional<CapturedMobTicket> getReadyTicket(long currentTick) {
        return getTickets().stream().filter(ticket -> ticket.isReady(currentTick)).findFirst();
    }

    public Optional<CapturedMobTicket> pollReadyTicket(long currentTick) {
        if (input != null) throw new IllegalStateException("Station tickets must be handed off or released");
        var ready = getReadyTicket(currentTick);
        ready.ifPresent(detached::remove);
        return ready;
    }
}
