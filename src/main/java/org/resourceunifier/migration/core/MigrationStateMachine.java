package org.resourceunifier.migration.core;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class MigrationStateMachine {
    private static final Map<MigrationJobState, Set<MigrationJobState>> ALLOWED = Map.ofEntries(
            Map.entry(MigrationJobState.IDLE, EnumSet.of(MigrationJobState.PLANNED)),
            Map.entry(MigrationJobState.PLANNED, EnumSet.of(
                    MigrationJobState.DRY_RUN_RUNNING,
                    MigrationJobState.APPLY_RUNNING,
                    MigrationJobState.CANCELLED
            )),
            Map.entry(MigrationJobState.DRY_RUN_RUNNING, EnumSet.of(
                    MigrationJobState.PAUSED,
                    MigrationJobState.CANCELLED,
                    MigrationJobState.FAILED,
                    MigrationJobState.COMPLETED
            )),
            Map.entry(MigrationJobState.APPLY_RUNNING, EnumSet.of(
                    MigrationJobState.PAUSED,
                    MigrationJobState.CANCELLED,
                    MigrationJobState.FAILED,
                    MigrationJobState.COMPLETED
            )),
            Map.entry(MigrationJobState.PAUSED, EnumSet.of(
                    MigrationJobState.DRY_RUN_RUNNING,
                    MigrationJobState.APPLY_RUNNING,
                    MigrationJobState.CANCELLED,
                    MigrationJobState.FAILED
            )),
            Map.entry(MigrationJobState.COMPLETED, EnumSet.of(
                    MigrationJobState.VERIFIED,
                    MigrationJobState.PLANNED,
                    MigrationJobState.DRY_RUN_RUNNING,
                    MigrationJobState.APPLY_RUNNING
            )),
            Map.entry(MigrationJobState.CANCELLED, EnumSet.of(MigrationJobState.PLANNED, MigrationJobState.IDLE)),
            Map.entry(MigrationJobState.FAILED, EnumSet.of(MigrationJobState.PLANNED, MigrationJobState.IDLE)),
            Map.entry(MigrationJobState.VERIFIED, EnumSet.of(
                    MigrationJobState.PLANNED,
                    MigrationJobState.IDLE,
                    MigrationJobState.DRY_RUN_RUNNING,
                    MigrationJobState.APPLY_RUNNING
            ))
    );

    private MigrationStateMachine() {
    }

    public static void validateTransition(MigrationJobState from, MigrationJobState to) {
        if (from == to) {
            return;
        }
        Set<MigrationJobState> allowed = ALLOWED.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new IllegalStateException("Illegal migration transition: " + from + " -> " + to);
        }
    }

    public static void requirePlanPresent(MigrationJobState state) {
        if (state == MigrationJobState.IDLE) {
            throw new IllegalStateException(
                    "Migration plan required. Run /resourceunifier migrate plan loaded|radius <blocks>|dimension <id>|all first."
            );
        }
    }

    public static void requireNotRunning(MigrationJobState state) {
        if (state.isRunning()) {
            throw new IllegalStateException("Migration job is running");
        }
    }

    public static void requireRunning(MigrationJobState state) {
        if (!state.isRunning()) {
            throw new IllegalStateException("Migration job is not running");
        }
    }
}
