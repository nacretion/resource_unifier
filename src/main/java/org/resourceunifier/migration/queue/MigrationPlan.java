package org.resourceunifier.migration.queue;

import net.minecraft.resources.ResourceLocation;
import org.resourceunifier.migration.core.WorldIdentity;

import java.time.Instant;
import java.util.List;

public record MigrationPlan(
        int mappingVersion,
        String mappingHash,
        int schemaVersion,
        List<ResourceLocation> dimensions,
        List<ChunkCoord> chunks,
        Instant createdAt,
        WorldIdentity worldIdentity,
        String seedFingerprint,
        int orderingVersion
) {
    public int chunkCount() {
        return chunks.size();
    }
}
