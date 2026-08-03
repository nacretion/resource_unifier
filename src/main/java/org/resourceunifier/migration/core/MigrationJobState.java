package org.resourceunifier.migration.core;

public enum MigrationJobState {
    IDLE,
    PLANNED,
    DRY_RUN_RUNNING,
    APPLY_RUNNING,
    PAUSED,
    CANCELLED,
    FAILED,
    COMPLETED,
    VERIFIED;

    public boolean isRunning() {
        return this == DRY_RUN_RUNNING || this == APPLY_RUNNING;
    }

    public boolean isTerminal() {
        return this == CANCELLED || this == FAILED || this == COMPLETED || this == VERIFIED;
    }
}
