package org.resourceunifier.migration.core;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MigrationTelemetryTest {
    @Test
    void aggregatesWithoutRequiringPerTickLogs() {
        MigrationTelemetry telemetry = new MigrationTelemetry(true);
        telemetry.recordTick(new MigrationTelemetry.TickSnapshot(
                1, 5, 1, 0, 2, 10, 3, 1_000_000L, 1, BudgetExhaustionReason.SECTIONS
        ));
        telemetry.recordTick(new MigrationTelemetry.TickSnapshot(
                2, 4, 0, 1, 1, 5, 0, 500_000L, 1, BudgetExhaustionReason.NONE
        ));

        assertEquals(2, telemetry.ticks());
        assertEquals(1, telemetry.chunksStarted());
        assertEquals(1, telemetry.chunksCompleted());
        assertEquals(1, telemetry.peakActiveTickets());
        assertEquals(1, telemetry.exhaustionCount(BudgetExhaustionReason.SECTIONS));

        JsonObject json = telemetry.toJson();
        assertTrue(json.has("budgetExhaustionReasons"));
        assertEquals(1, json.getAsJsonObject("lastTick").get("chunksCompleted").getAsInt());
    }
}
