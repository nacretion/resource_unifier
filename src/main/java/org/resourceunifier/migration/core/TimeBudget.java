package org.resourceunifier.migration.core;

/**
 * Per-tick migration budget. {@link #exhausted()} is time-only so that consuming a chunk
 * allowance does not prevent section/block work inside that chunk.
 * Chunk starts are counted separately from continuing an in-progress chunk.
 */
public final class TimeBudget {
    private final long maxMillisecondsPerTick;
    private final int maxBlocks;
    private final int maxSections;
    private final int maxItemStacks;
    private final int maxChunks;

    private long tickStartedAt;
    private int blocksConsumed;
    private int sectionsConsumed;
    private int itemStacksConsumed;
    private int chunksConsumed;
    private BudgetExhaustionReason lastReason = BudgetExhaustionReason.NONE;

    public TimeBudget(
            long maxMillisecondsPerTick,
            int maxBlocks,
            int maxSections,
            int maxItemStacks,
            int maxChunks
    ) {
        this.maxMillisecondsPerTick = maxMillisecondsPerTick;
        this.maxBlocks = maxBlocks;
        this.maxSections = maxSections;
        this.maxItemStacks = maxItemStacks;
        this.maxChunks = maxChunks;
    }

    public void beginTick() {
        tickStartedAt = System.nanoTime();
        blocksConsumed = 0;
        sectionsConsumed = 0;
        itemStacksConsumed = 0;
        chunksConsumed = 0;
        lastReason = BudgetExhaustionReason.NONE;
    }

    public boolean tryConsumeBlock() {
        if (timeExhausted()) {
            lastReason = BudgetExhaustionReason.TIME;
            return false;
        }
        if (blocksConsumed >= maxBlocks) {
            lastReason = BudgetExhaustionReason.BLOCKS;
            return false;
        }
        blocksConsumed++;
        return true;
    }

    public boolean tryConsumeSection() {
        if (timeExhausted()) {
            lastReason = BudgetExhaustionReason.TIME;
            return false;
        }
        if (sectionsConsumed >= maxSections) {
            lastReason = BudgetExhaustionReason.SECTIONS;
            return false;
        }
        sectionsConsumed++;
        return true;
    }

    public boolean tryConsumeItemStack() {
        if (timeExhausted()) {
            lastReason = BudgetExhaustionReason.TIME;
            return false;
        }
        if (itemStacksConsumed >= maxItemStacks) {
            lastReason = BudgetExhaustionReason.ITEM_STACKS;
            return false;
        }
        itemStacksConsumed++;
        return true;
    }

    /**
     * Consumes one "new chunk start" allowance. Continuing an in-progress chunk must not call this.
     */
    public boolean tryConsumeChunkStart() {
        if (timeExhausted()) {
            lastReason = BudgetExhaustionReason.TIME;
            return false;
        }
        if (chunksConsumed >= maxChunks) {
            lastReason = BudgetExhaustionReason.CHUNKS;
            return false;
        }
        chunksConsumed++;
        return true;
    }

    /** @deprecated use {@link #tryConsumeChunkStart()} */
    @Deprecated
    public boolean tryConsumeChunk() {
        return tryConsumeChunkStart();
    }

    public boolean exhausted() {
        return timeExhausted();
    }

    public boolean anyLimitReached() {
        return timeExhausted()
                || blocksConsumed >= maxBlocks
                || sectionsConsumed >= maxSections
                || itemStacksConsumed >= maxItemStacks
                || chunksConsumed >= maxChunks;
    }

    public boolean timeExhausted() {
        long elapsedMs = (System.nanoTime() - tickStartedAt) / 1_000_000L;
        return elapsedMs >= maxMillisecondsPerTick;
    }

    public long elapsedNanos() {
        return System.nanoTime() - tickStartedAt;
    }

    public BudgetExhaustionReason lastReason() {
        if (lastReason != BudgetExhaustionReason.NONE) {
            return lastReason;
        }
        if (timeExhausted()) {
            return BudgetExhaustionReason.TIME;
        }
        if (chunksConsumed >= maxChunks) {
            return BudgetExhaustionReason.CHUNKS;
        }
        if (sectionsConsumed >= maxSections) {
            return BudgetExhaustionReason.SECTIONS;
        }
        if (blocksConsumed >= maxBlocks) {
            return BudgetExhaustionReason.BLOCKS;
        }
        if (itemStacksConsumed >= maxItemStacks) {
            return BudgetExhaustionReason.ITEM_STACKS;
        }
        return BudgetExhaustionReason.NONE;
    }

    public void markTicketsExhausted() {
        lastReason = BudgetExhaustionReason.TICKETS;
    }

    public int blocksConsumed() {
        return blocksConsumed;
    }

    public int sectionsConsumed() {
        return sectionsConsumed;
    }

    public int itemStacksConsumed() {
        return itemStacksConsumed;
    }

    public int chunksConsumed() {
        return chunksConsumed;
    }

    public int maxChunks() {
        return maxChunks;
    }

    public long maxMillisecondsPerTick() {
        return maxMillisecondsPerTick;
    }
}
