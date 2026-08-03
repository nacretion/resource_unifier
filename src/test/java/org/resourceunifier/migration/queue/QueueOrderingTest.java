package org.resourceunifier.migration.queue;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueueOrderingTest {
    @Test
    void chunkCoordOrdersByDimensionRegionThenChunk() {
        ResourceLocation overworld = ResourceLocation.withDefaultNamespace("overworld");
        ChunkCoord a = new ChunkCoord(overworld, 0, 0);
        ChunkCoord b = new ChunkCoord(overworld, 32, 0);
        ChunkCoord c = new ChunkCoord(ResourceLocation.fromNamespaceAndPath("minecraft", "the_nether"), 0, 0);

        List<ChunkCoord> sorted = List.of(b, c, a).stream().sorted().toList();
        assertEquals(a, sorted.get(0));
        assertEquals(b, sorted.get(1));
        assertEquals(c, sorted.get(2));
    }

    @Test
    void queueAdvancesAndCheckpoints() {
        ResourceLocation dim = ResourceLocation.withDefaultNamespace("overworld");
        MigrationPlan plan = new MigrationPlan(
                1, "hash", 1, List.of(dim),
                List.of(
                        new ChunkCoord(dim, 0, 0),
                        new ChunkCoord(dim, 1, 0)
                ),
                java.time.Instant.now(),
                new org.resourceunifier.migration.core.WorldIdentity("t", "s", "ru:t:s"),
                "s",
                1
        );
        MigrationQueue queue = new MigrationQueue(plan);
        assertTrue(queue.next().isPresent());
        assertEquals(1, queue.index());
        queue.checkpoint(2);
        assertTrue(queue.isComplete());
    }
}
