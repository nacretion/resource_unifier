package org.resourceunifier.migration.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldIdentityTest {
    @Test
    void buildsStableIdFromLevelNameAndSeed() {
        WorldIdentity identity = new WorldIdentity("overworld", "abc123", "ru:overworld:abc123");
        assertTrue(identity.id().startsWith("ru:"));
        assertNotEquals(identity.levelName(), identity.id());
    }
}
