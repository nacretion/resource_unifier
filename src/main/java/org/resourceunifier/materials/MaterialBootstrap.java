package org.resourceunifier.materials;

import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.unification.ReplacementMap;

import java.util.List;

/**
 * Startup bootstrap for bundled material JSON.
 */
public final class MaterialBootstrap {
    private MaterialBootstrap() {
    }

    public static void loadBundledDefinitions() {
        try {
            MaterialDefinition tin = MaterialDefinitionLoader.loadFromClasspath(
                    MaterialDefinitionLoader.bundledPath(MaterialId.of("tin"))
            );
            MaterialRegistry registry = new MaterialRegistry(List.of(tin));
            ReplacementMap declarative = registry.buildReplacementMap();
            MaterialServices.initialize(registry, declarative);
            ResourceUnifierMod.LOGGER.info(
                    "Loaded {} material definition(s); tin mapping_version={}, itemMappings={}, blockMappings={}",
                    registry.all().size(),
                    tin.mappingVersion(),
                    declarative.itemMappingCount(),
                    declarative.blockMappingCount()
            );
        } catch (MaterialDefinitionException e) {
            // Bundled definitions are part of the mod jar; strict mode (default true) always fails fast.
            ResourceUnifierMod.LOGGER.error("Bundled material definition failed validation", e);
            throw e;
        }
    }
}
