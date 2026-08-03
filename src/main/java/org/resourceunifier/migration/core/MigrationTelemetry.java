package org.resourceunifier.migration.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Aggregate migration telemetry. Per-tick details are retained for tests; normal logging is aggregate-only.
 */
public final class MigrationTelemetry {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final AtomicLong ticks = new AtomicLong();
    private final AtomicLong workUnits = new AtomicLong();
    private final AtomicLong chunksStarted = new AtomicLong();
    private final AtomicLong chunksCompleted = new AtomicLong();
    private final AtomicLong sectionsScanned = new AtomicLong();
    private final AtomicLong blocksScanned = new AtomicLong();
    private final AtomicLong itemsScanned = new AtomicLong();
    private final AtomicLong elapsedNanos = new AtomicLong();
    private final AtomicLong peakActiveTickets = new AtomicLong();
    private final Map<BudgetExhaustionReason, AtomicLong> exhaustionCounts = new EnumMap<>(BudgetExhaustionReason.class);
    private volatile TickSnapshot lastTick = TickSnapshot.EMPTY;
    private final boolean captureEveryTick;

    public MigrationTelemetry() {
        this(Boolean.getBoolean("resource_unifier.migration.telemetry.everyTick"));
    }

    public MigrationTelemetry(boolean captureEveryTick) {
        this.captureEveryTick = captureEveryTick;
        for (BudgetExhaustionReason reason : BudgetExhaustionReason.values()) {
            exhaustionCounts.put(reason, new AtomicLong());
        }
    }

    public void recordTick(TickSnapshot snapshot) {
        ticks.incrementAndGet();
        workUnits.addAndGet(snapshot.workUnits());
        chunksStarted.addAndGet(snapshot.chunksStarted());
        chunksCompleted.addAndGet(snapshot.chunksCompleted());
        sectionsScanned.addAndGet(snapshot.sectionsScanned());
        blocksScanned.addAndGet(snapshot.blocksScanned());
        itemsScanned.addAndGet(snapshot.itemsScanned());
        elapsedNanos.addAndGet(snapshot.elapsedNanos());
        peakActiveTickets.updateAndGet(prev -> Math.max(prev, snapshot.activeMigrationTickets()));
        exhaustionCounts.get(snapshot.budgetExhaustedReason()).incrementAndGet();
        if (captureEveryTick) {
            lastTick = snapshot;
        } else if (snapshot.chunksStarted() > 0 || snapshot.chunksCompleted() > 0) {
            lastTick = snapshot;
        }
    }

    public void logAggregateIfDue(long everyTicks) {
        long count = ticks.get();
        if (everyTicks <= 0 || count % everyTicks != 0) {
            return;
        }
        LOGGER.info(
                "[resource_unifier] migration telemetry ticks={} workUnits={} chunksStarted={} chunksCompleted={} sections={} blocks={} items={} elapsedMs={} peakTickets={} lastReason={}",
                count,
                workUnits.get(),
                chunksStarted.get(),
                chunksCompleted.get(),
                sectionsScanned.get(),
                blocksScanned.get(),
                itemsScanned.get(),
                elapsedNanos.get() / 1_000_000L,
                peakActiveTickets.get(),
                lastTick.budgetExhaustedReason()
        );
    }

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("ticks", ticks.get());
        root.addProperty("workUnits", workUnits.get());
        root.addProperty("chunksStarted", chunksStarted.get());
        root.addProperty("chunksCompleted", chunksCompleted.get());
        root.addProperty("sectionsScanned", sectionsScanned.get());
        root.addProperty("blocksScanned", blocksScanned.get());
        root.addProperty("itemsScanned", itemsScanned.get());
        root.addProperty("elapsedNanos", elapsedNanos.get());
        root.addProperty("peakActiveMigrationTickets", peakActiveTickets.get());
        JsonObject reasons = new JsonObject();
        exhaustionCounts.forEach((reason, count) -> reasons.addProperty(reason.name(), count.get()));
        root.add("budgetExhaustionReasons", reasons);
        root.add("lastTick", lastTick.toJson());
        return root;
    }

    public void writeReport(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(toJson()));
    }

    public TickSnapshot lastTick() {
        return lastTick;
    }

    public long ticks() {
        return ticks.get();
    }

    public long chunksStarted() {
        return chunksStarted.get();
    }

    public long chunksCompleted() {
        return chunksCompleted.get();
    }

    public long peakActiveTickets() {
        return peakActiveTickets.get();
    }

    public long exhaustionCount(BudgetExhaustionReason reason) {
        return exhaustionCounts.get(reason).get();
    }

    public void reset() {
        ticks.set(0);
        workUnits.set(0);
        chunksStarted.set(0);
        chunksCompleted.set(0);
        sectionsScanned.set(0);
        blocksScanned.set(0);
        itemsScanned.set(0);
        elapsedNanos.set(0);
        peakActiveTickets.set(0);
        exhaustionCounts.values().forEach(v -> v.set(0));
        lastTick = TickSnapshot.EMPTY;
    }

    public record TickSnapshot(
            long tickNumber,
            long workUnits,
            int chunksStarted,
            int chunksCompleted,
            int sectionsScanned,
            int blocksScanned,
            int itemsScanned,
            long elapsedNanos,
            int activeMigrationTickets,
            BudgetExhaustionReason budgetExhaustedReason
    ) {
        public static final TickSnapshot EMPTY = new TickSnapshot(
                0, 0, 0, 0, 0, 0, 0, 0, 0, BudgetExhaustionReason.NONE
        );

        public JsonObject toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("tickNumber", tickNumber);
            json.addProperty("workUnits", workUnits);
            json.addProperty("chunksStarted", chunksStarted);
            json.addProperty("chunksCompleted", chunksCompleted);
            json.addProperty("sectionsScanned", sectionsScanned);
            json.addProperty("blocksScanned", blocksScanned);
            json.addProperty("itemsScanned", itemsScanned);
            json.addProperty("elapsedNanos", elapsedNanos);
            json.addProperty("activeMigrationTickets", activeMigrationTickets);
            json.addProperty("budgetExhaustedReason", budgetExhaustedReason.name());
            return json;
        }
    }
}
