package org.resourceunifier.migration.core;

/**
 * Per-tick migration budget. {@link #exhausted()} is time-only so that consuming a chunk
 * allowance does not prevent section/block work inside that chunk.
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
    }

    public boolean tryConsumeBlock() {
        if (timeExhausted() || blocksConsumed >= maxBlocks) {
            return false;
        }
        blocksConsumed++;
        return true;
    }

    public boolean tryConsumeSection() {
        if (timeExhausted() || sectionsConsumed >= maxSections) {
            return false;
        }
        sectionsConsumed++;
        return true;
    }

    public boolean tryConsumeItemStack() {
        if (timeExhausted() || itemStacksConsumed >= maxItemStacks) {
            return false;
        }
        itemStacksConsumed++;
        return true;
    }

    public boolean tryConsumeChunk() {
        if (timeExhausted() || chunksConsumed >= maxChunks) {
            return false;
        }
        chunksConsumed++;
        return true;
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
}
