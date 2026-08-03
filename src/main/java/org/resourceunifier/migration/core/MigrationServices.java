package org.resourceunifier.migration.core;

import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.migration.storage.StorageAdapterRegistry;
import org.resourceunifier.unification.ReplacementMap;
import org.resourceunifier.unification.item.ComponentPolicyMode;
import org.resourceunifier.unification.item.DefaultItemCanonicalizer;

import java.util.Objects;

/**
 * Process-wide migration service accessors.
 */
public final class MigrationServices {
    private static DefaultItemCanonicalizer itemCanonicalizer;
    private static StorageAdapterRegistry adapterRegistry;
    private static MigrationEngine engine;

    private MigrationServices() {
    }

    public static DefaultItemCanonicalizer createDefaultItemCanonicalizer(ReplacementMap replacementMap) {
        Objects.requireNonNull(replacementMap, "replacementMap");
        return new DefaultItemCanonicalizer(
                replacementMap,
                ResourceUnifierConfig.migrationComponentPolicy(),
                ResourceUnifierConfig.MIGRATION_REPORT_SAMPLE_LIMIT.get()
        );
    }

    public static synchronized void initialize(
            DefaultItemCanonicalizer canonicalizer,
            StorageAdapterRegistry registry
    ) {
        itemCanonicalizer = Objects.requireNonNull(canonicalizer, "canonicalizer");
        adapterRegistry = Objects.requireNonNull(registry, "registry");
        engine = new MigrationEngine();
    }

    public static synchronized DefaultItemCanonicalizer itemCanonicalizer() {
        if (itemCanonicalizer == null) {
            throw new IllegalStateException("MigrationServices not initialized");
        }
        return itemCanonicalizer;
    }

    public static synchronized StorageAdapterRegistry adapterRegistry() {
        if (adapterRegistry == null) {
            throw new IllegalStateException("MigrationServices not initialized");
        }
        return adapterRegistry;
    }

    public static synchronized MigrationEngine engine() {
        if (engine == null) {
            throw new IllegalStateException("MigrationServices not initialized");
        }
        return engine;
    }

    public static synchronized void updateComponentPolicy(ComponentPolicyMode policy) {
        if (itemCanonicalizer == null) {
            throw new IllegalStateException("MigrationServices not initialized");
        }
        itemCanonicalizer = new DefaultItemCanonicalizer(
                itemCanonicalizer.replacementMap(),
                policy,
                ResourceUnifierConfig.MIGRATION_REPORT_SAMPLE_LIMIT.get()
        );
    }
}
