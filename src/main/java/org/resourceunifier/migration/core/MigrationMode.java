package org.resourceunifier.migration.core;

public enum MigrationMode {
    DRY_RUN,
    APPLY;

    public boolean isDryRun() {
        return this == DRY_RUN;
    }
}
