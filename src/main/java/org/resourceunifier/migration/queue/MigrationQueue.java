package org.resourceunifier.migration.queue;

import java.util.Optional;

public final class MigrationQueue {
    private final MigrationPlan plan;
    private int index;

    public MigrationQueue(MigrationPlan plan) {
        this(plan, 0);
    }

    public MigrationQueue(MigrationPlan plan, int index) {
        this.plan = plan;
        this.index = Math.max(0, Math.min(index, plan.chunkCount()));
    }

    public MigrationPlan plan() {
        return plan;
    }

    public int index() {
        return index;
    }

    public boolean isComplete() {
        return index >= plan.chunkCount();
    }

    public Optional<ChunkCoord> next() {
        if (isComplete()) {
            return Optional.empty();
        }
        return Optional.of(plan.chunks().get(index++));
    }

    public Optional<ChunkCoord> peek() {
        if (isComplete()) {
            return Optional.empty();
        }
        return Optional.of(plan.chunks().get(index));
    }

    public void checkpoint(int newIndex) {
        this.index = Math.max(0, Math.min(newIndex, plan.chunkCount()));
    }

    public int remaining() {
        return Math.max(0, plan.chunkCount() - index);
    }
}
