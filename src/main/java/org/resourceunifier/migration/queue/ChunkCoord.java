package org.resourceunifier.migration.queue;

import net.minecraft.resources.ResourceLocation;

import java.util.Comparator;

public record ChunkCoord(ResourceLocation dimension, int chunkX, int chunkZ) implements Comparable<ChunkCoord> {
    private static final Comparator<ChunkCoord> ORDER = Comparator
            .comparing(ChunkCoord::dimension)
            .thenComparingInt(ChunkCoord::regionX)
            .thenComparingInt(ChunkCoord::regionZ)
            .thenComparingInt(ChunkCoord::chunkX)
            .thenComparingInt(ChunkCoord::chunkZ);

    public int regionX() {
        return chunkX >> 5;
    }

    public int regionZ() {
        return chunkZ >> 5;
    }

    @Override
    public int compareTo(ChunkCoord other) {
        return ORDER.compare(this, other);
    }
}
