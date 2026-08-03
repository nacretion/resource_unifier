package org.resourceunifier.migration.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MigrationStateMachineTest {
    @Test
    void allowsIdleToPlanned() {
        MigrationStateMachine.validateTransition(MigrationJobState.IDLE, MigrationJobState.PLANNED);
    }

    @Test
    void rejectsResumeFromCompletedViaPausedOnly() {
        assertThrows(IllegalStateException.class, () ->
                MigrationStateMachine.validateTransition(MigrationJobState.COMPLETED, MigrationJobState.PAUSED));
    }

    @Test
    void allowsApplyAfterCompletedDryRun() {
        MigrationStateMachine.validateTransition(MigrationJobState.COMPLETED, MigrationJobState.APPLY_RUNNING);
    }

    @Test
    void runningRequiresActiveState() {
        assertTrue(MigrationJobState.APPLY_RUNNING.isRunning());
        assertFalse(MigrationJobState.PAUSED.isRunning());
    }
}
