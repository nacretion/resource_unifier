package org.resourceunifier.migration.state;

import org.resourceunifier.migration.core.WorldIdentity;
import org.resourceunifier.migration.queue.MigrationPlan;
import org.resourceunifier.unification.MappingHash;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class BackupAcknowledgementValidator {
    private BackupAcknowledgementValidator() {
    }

    public record ValidationResult(boolean valid, List<String> errors) {
        public static ValidationResult ok() {
            return new ValidationResult(true, List.of());
        }

        public static ValidationResult fail(String... errors) {
            return new ValidationResult(false, List.of(errors));
        }
    }

    public static ValidationResult validate(
            Optional<MigrationSavedData.BackupAcknowledgement> acknowledgement,
            MigrationPlan plan,
            WorldIdentity worldIdentity,
            String currentMappingHash,
            int maxAgeHours,
            boolean testBypass
    ) {
        if (testBypass) {
            return ValidationResult.ok();
        }
        if (acknowledgement.isEmpty()) {
            return ValidationResult.fail("backup acknowledgement missing");
        }

        List<String> errors = new ArrayList<>();
        MigrationSavedData.BackupAcknowledgement ack = acknowledgement.get();

        if (!MappingHash.matches(ack.mappingHash(), currentMappingHash)) {
            errors.add("mapping hash mismatch");
        }
        if (!ack.worldIdentity().equals(worldIdentity.id())) {
            errors.add("world identity mismatch");
        }

        Duration age = Duration.between(ack.timestamp(), Instant.now());
        if (age.toHours() > maxAgeHours) {
            errors.add("acknowledgement expired");
        }
        // Plan may be created before acknowledgement (audit/dry-run first). Apply still requires a
        // fresh acknowledgement for the current world + mapping hash.

        if (errors.isEmpty()) {
            return ValidationResult.ok();
        }
        return new ValidationResult(false, List.copyOf(errors));
    }
}
