package org.resourceunifier.migration.storage;

import org.resourceunifier.migration.core.MigrationContext;

public interface StorageMigrationAdapter {
    String id();

    int priority();

    boolean supports(MigrationTarget target);

    StorageMigrationPlan analyze(MigrationTarget target, MigrationContext context);

    StorageMigrationResult apply(MigrationTarget target, MigrationContext context);
}
