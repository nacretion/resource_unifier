package org.resourceunifier.migration.core;

/**
 * Why a migration tick stopped consuming further work.
 */
public enum BudgetExhaustionReason {
    NONE,
    TIME,
    CHUNKS,
    SECTIONS,
    BLOCKS,
    ITEM_STACKS,
    TICKETS,
    NOT_RUNNING
}
