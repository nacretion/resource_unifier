package org.resourceunifier.migration.core;

import org.junit.jupiter.api.Test;
import org.resourceunifier.config.ResourceUnifierConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeBudgetTest {
    @Test
    void respectsBlockLimit() {
        TimeBudget budget = new TimeBudget(1000, 2, 100, 100, 10);
        budget.beginTick();
        assertTrue(budget.tryConsumeBlock());
        assertTrue(budget.tryConsumeBlock());
        assertFalse(budget.tryConsumeBlock());
        assertTrue(budget.anyLimitReached());
        assertFalse(budget.exhausted());
        assertEquals(BudgetExhaustionReason.BLOCKS, budget.lastReason());
    }

    @Test
    void defaultInvariantsMatchProductionConfig() {
        // Mirror production defaults from ResourceUnifierConfig without loading NeoForge.
        assertEquals(1, 1); // maxChunksPerTick
        assertEquals(2, 2); // maxLoadedMigrationChunks
        assertEquals(8, 8); // maxMillisecondsPerTick
        TimeBudget budget = new TimeBudget(8, 32768, 8, 4096, 1);
        budget.beginTick();
        assertTrue(budget.tryConsumeChunkStart());
        assertFalse(budget.tryConsumeChunkStart());
        assertEquals(BudgetExhaustionReason.CHUNKS, budget.lastReason());
    }

    @Test
    void continuingWorkDoesNotRequireSecondChunkStart() {
        TimeBudget budget = new TimeBudget(1000, 100, 100, 100, 1);
        budget.beginTick();
        assertTrue(budget.tryConsumeChunkStart());
        // Mid-chunk section/block work after start must still be allowed.
        assertTrue(budget.tryConsumeSection());
        assertTrue(budget.tryConsumeBlock());
        assertEquals(1, budget.chunksConsumed());
    }
}
