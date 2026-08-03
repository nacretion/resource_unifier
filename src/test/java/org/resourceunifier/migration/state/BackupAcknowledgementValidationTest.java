package org.resourceunifier.migration.state;

import org.junit.jupiter.api.Test;
import org.resourceunifier.migration.core.WorldIdentity;
import org.resourceunifier.migration.queue.MigrationPlan;
import org.resourceunifier.migration.queue.ChunkCoord;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupAcknowledgementValidationTest {
    @Test
    void rejectsMissingAcknowledgement() {
        MigrationPlan plan = samplePlan("hash-a");
        var result = BackupAcknowledgementValidator.validate(
                Optional.empty(),
                plan,
                new WorldIdentity("test", "seed", "ru:test:seed"),
                "hash-a",
                24,
                false
        );
        assertFalse(result.valid());
    }

    @Test
    void acceptsMatchingAckWithBypass() {
        MigrationPlan plan = samplePlan("hash-a");
        var result = BackupAcknowledgementValidator.validate(
                Optional.empty(),
                plan,
                new WorldIdentity("test", "seed", "ru:test:seed"),
                "hash-b",
                24,
                true
        );
        assertTrue(result.valid());
    }

    private static MigrationPlan samplePlan(String hash) {
        WorldIdentity identity = new WorldIdentity("test", "seed", "ru:test:seed");
        return new MigrationPlan(
                1,
                hash,
                1,
                List.of(),
                List.of(new ChunkCoord(net.minecraft.resources.ResourceLocation.withDefaultNamespace("overworld"), 0, 0)),
                Instant.now(),
                identity,
                "seed",
                1
        );
    }
}
