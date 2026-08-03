package org.resourceunifier.migration.storage;

import org.junit.jupiter.api.Test;
import org.resourceunifier.migration.storage.MigrationTarget.PlayerTarget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageAdapterRegistryTest {
    @Test
    void lowerPriorityWinsExclusively() {
        StorageAdapterRegistry registry = new StorageAdapterRegistry();
        registry.register(new PlayerInventoryMigrationAdapter());
        registry.register(new VanillaContainerMigrationAdapter());

        MigrationTarget target = new PlayerTarget(
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("overworld"),
                null
        );
        assertTrue(registry.findAdapter(target).isPresent());
        assertEquals(PlayerInventoryMigrationAdapter.ID, registry.findAdapter(target).get().id());
    }
}
