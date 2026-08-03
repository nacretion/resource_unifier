package org.resourceunifier.materials;

import org.resourceunifier.unification.ReplacementMap;
import org.resourceunifier.unification.RegistryLookup;

/**
 * Process-wide accessors for M1 services after bootstrap.
 */
public final class MaterialServices {
    private static MaterialRegistry materialRegistry;
    private static ReplacementMap replacementMap;

    private MaterialServices() {
    }

    public static synchronized void initialize(MaterialRegistry registry, ReplacementMap map) {
        materialRegistry = registry;
        replacementMap = map;
    }

    public static synchronized void resolveRuntime(RegistryLookup lookup) {
        if (replacementMap == null) {
            throw new IllegalStateException("MaterialServices not initialized");
        }
        replacementMap = replacementMap.resolveRuntime(lookup);
    }

    public static MaterialRegistry materialRegistry() {
        if (materialRegistry == null) {
            throw new IllegalStateException("MaterialServices not initialized");
        }
        return materialRegistry;
    }

    public static ReplacementMap replacementMap() {
        if (replacementMap == null) {
            throw new IllegalStateException("MaterialServices not initialized");
        }
        return replacementMap;
    }
}
