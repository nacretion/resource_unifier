package org.resourceunifier.migration.storage;

public record StorageMigrationPlan(String adapterId, int slotsToMigrate, int slotsSkipped) {
    public static StorageMigrationPlan empty(String adapterId) {
        return new StorageMigrationPlan(adapterId, 0, 0);
    }
}
