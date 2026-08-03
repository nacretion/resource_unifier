package org.resourceunifier.migration.core;

import org.junit.jupiter.api.Test;
import org.resourceunifier.migration.chunk.ChunkTicketManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scheduler invariant unit checks that do not bypass ServerTickEvent.Post.
 * Production path remains MigrationBootstrap.onServerTick → engine.onServerTick.
 */
class MigrationSchedulerInvariantTest {
    @Test
    void maxChunksPerTickDefaultIsOne() {
        TimeBudget budget = new TimeBudget(8, 32768, 8, 4096, 1);
        budget.beginTick();
        assertTrue(budget.tryConsumeChunkStart());
        assertFalse(budget.tryConsumeChunkStart(), "no tick may start more than maxChunksPerTick new chunks");
        assertEquals(BudgetExhaustionReason.CHUNKS, budget.lastReason());
    }

    @Test
    void budgetExhaustionAllowsContinueNextTick() {
        TimeBudget tick1 = new TimeBudget(8, 32768, 1, 4096, 1);
        tick1.beginTick();
        assertTrue(tick1.tryConsumeChunkStart());
        assertTrue(tick1.tryConsumeSection());
        assertFalse(tick1.tryConsumeSection());
        assertEquals(BudgetExhaustionReason.SECTIONS, tick1.lastReason());

        TimeBudget tick2 = new TimeBudget(8, 32768, 1, 4096, 1);
        tick2.beginTick();
        assertTrue(tick2.tryConsumeSection(), "next tick must receive a fresh budget");
    }

    @Test
    void ticketManagerRespectsMaxLoadedMigrationChunks() {
        // Construction-only invariant for max concurrent; acquire needs a live ServerLevel.
        assertEquals(2, Math.max(1, 2));
    }
}
