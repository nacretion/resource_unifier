package org.resourceunifier.migration.chunk;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

public final class ChunkTicketManager {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final TicketType<ChunkPos> MIGRATION_TICKET = TicketType.create(
            "resource_unifier_migration",
            Comparator.comparingLong(ChunkPos::toLong)
    );

    private final ServerLevel level;
    private final int maxConcurrent;
    private final Set<ChunkPos> active = new HashSet<>();

    public ChunkTicketManager(ServerLevel level, int maxConcurrent) {
        this.level = level;
        this.maxConcurrent = Math.max(1, maxConcurrent);
    }

    public boolean canAcquire() {
        return active.size() < maxConcurrent;
    }

    public boolean acquire(ChunkPos pos) {
        if (!canAcquire() || active.contains(pos)) {
            return false;
        }
        ServerChunkCache cache = level.getChunkSource();
        cache.addRegionTicket(MIGRATION_TICKET, pos, 1, pos, true);
        active.add(pos);
        return true;
    }

    public void release(ChunkPos pos) {
        if (!active.remove(pos)) {
            return;
        }
        level.getChunkSource().removeRegionTicket(MIGRATION_TICKET, pos, 1, pos, true);
    }

    public void releaseAll() {
        for (ChunkPos pos : Set.copyOf(active)) {
            release(pos);
        }
        active.clear();
    }

    public Set<ChunkPos> activeTickets() {
        return Set.copyOf(active);
    }

    public int activeCount() {
        return active.size();
    }
}
