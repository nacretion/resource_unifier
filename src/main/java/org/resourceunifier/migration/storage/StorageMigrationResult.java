package org.resourceunifier.migration.storage;

public record StorageMigrationResult(
        String adapterId,
        int slotsExamined,
        int slotsReplaced,
        int slotsSkipped,
        boolean mutated
) {
    public static StorageMigrationResult none(String adapterId) {
        return new StorageMigrationResult(adapterId, 0, 0, 0, false);
    }
}
