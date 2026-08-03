package org.resourceunifier.migration.core;

import java.util.ArrayList;
import java.util.List;

public final class MigrationCounters {
    private long blocksExamined;
    private long blocksReplaced;
    private long blocksSkipped;
    private long itemStacksExamined;
    private long itemStacksReplaced;
    private long itemStacksSkipped;
    private long playersMigrated;
    private long entitiesMigrated;
    private long chunksProcessed;
    private long chunksSkipped;
    private long unexpectedGeneratedChunks;
    private final List<UnsupportedStorageRecord> unsupported = new ArrayList<>();

    public void addBlocksExamined(long count) {
        blocksExamined += count;
    }

    public void addBlocksReplaced(long count) {
        blocksReplaced += count;
    }

    public void addBlocksSkipped(long count) {
        blocksSkipped += count;
    }

    public void addItemStacksExamined(long count) {
        itemStacksExamined += count;
    }

    public void addItemStacksReplaced(long count) {
        itemStacksReplaced += count;
    }

    public void addItemStacksSkipped(long count) {
        itemStacksSkipped += count;
    }

    public void incrementPlayersMigrated() {
        playersMigrated++;
    }

    public void incrementEntitiesMigrated() {
        entitiesMigrated++;
    }

    public void incrementChunksProcessed() {
        chunksProcessed++;
    }

    public void incrementChunksSkipped() {
        chunksSkipped++;
    }

    public void incrementUnexpectedGeneratedChunks() {
        unexpectedGeneratedChunks++;
    }

    public void addUnsupported(UnsupportedStorageRecord record) {
        unsupported.add(record);
    }

    public long blocksExamined() {
        return blocksExamined;
    }

    public long blocksReplaced() {
        return blocksReplaced;
    }

    public long blocksSkipped() {
        return blocksSkipped;
    }

    public long itemStacksExamined() {
        return itemStacksExamined;
    }

    public long itemStacksReplaced() {
        return itemStacksReplaced;
    }

    public long itemStacksSkipped() {
        return itemStacksSkipped;
    }

    public long playersMigrated() {
        return playersMigrated;
    }

    public long entitiesMigrated() {
        return entitiesMigrated;
    }

    public long chunksProcessed() {
        return chunksProcessed;
    }

    public long chunksSkipped() {
        return chunksSkipped;
    }

    public long unexpectedGeneratedChunks() {
        return unexpectedGeneratedChunks;
    }

    public List<UnsupportedStorageRecord> unsupported() {
        return List.copyOf(unsupported);
    }

    public MigrationCounters copy() {
        MigrationCounters copy = new MigrationCounters();
        copy.blocksExamined = blocksExamined;
        copy.blocksReplaced = blocksReplaced;
        copy.blocksSkipped = blocksSkipped;
        copy.itemStacksExamined = itemStacksExamined;
        copy.itemStacksReplaced = itemStacksReplaced;
        copy.itemStacksSkipped = itemStacksSkipped;
        copy.playersMigrated = playersMigrated;
        copy.entitiesMigrated = entitiesMigrated;
        copy.chunksProcessed = chunksProcessed;
        copy.chunksSkipped = chunksSkipped;
        copy.unexpectedGeneratedChunks = unexpectedGeneratedChunks;
        copy.unsupported.addAll(unsupported);
        return copy;
    }
}
