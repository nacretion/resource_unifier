package org.resourceunifier.migration.core;

import org.junit.jupiter.api.Test;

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
    }
}
