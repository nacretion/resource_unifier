package org.resourceunifier.materials;

import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.unification.ReplacementMap;

import java.util.ArrayList;
import java.util.List;

/**
 * Startup bootstrap for bundled material JSON.
 */
public final class MaterialBootstrap {
    private static final List<String> BUNDLED_MATERIALS = List.of(
            "tin",
            "lead",
            "uranium",
            "nickel",
            "aluminum",
            "silver",
            "steel",
            "bronze",
            "electrum"
    );

    private MaterialBootstrap() {
    }

    public static void loadBundledDefinitions() {
        try {
            List<MaterialDefinition> definitions = new ArrayList<>();
            for (String id : BUNDLED_MATERIALS) {
                definitions.add(MaterialDefinitionLoader.loadFromClasspath(
                        MaterialDefinitionLoader.bundledPath(MaterialId.of(id))
                ));
            }
            MaterialRegistry registry = new MaterialRegistry(definitions);
            ReplacementMap declarative = registry.buildReplacementMap();
            MaterialServices.initialize(registry, declarative);
            ResourceUnifierMod.LOGGER.info(
                    "Loaded {} material definition(s); itemMappings={}, blockMappings={}",
                    registry.all().size(),
                    declarative.itemMappingCount(),
                    declarative.blockMappingCount()
            );
        } catch (MaterialDefinitionException e) {
            ResourceUnifierMod.LOGGER.error("Bundled material definition failed validation", e);
            throw e;
        }
    }
}
