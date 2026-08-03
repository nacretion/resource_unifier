package org.resourceunifier.materials;

import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.unification.ReplacementMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Holds enabled material definitions after startup load.
 */
public final class MaterialRegistry {
    private final Map<MaterialId, MaterialDefinition> definitions;

    public MaterialRegistry(List<MaterialDefinition> definitions) {
        Map<MaterialId, MaterialDefinition> map = new LinkedHashMap<>();
        for (MaterialDefinition definition : definitions) {
            if (map.put(definition.id(), definition) != null) {
                throw new MaterialDefinitionException("Duplicate material id: " + definition.id());
            }
        }
        this.definitions = Collections.unmodifiableMap(map);
    }

    public Optional<MaterialDefinition> get(MaterialId id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public List<MaterialDefinition> all() {
        return List.copyOf(definitions.values());
    }

    public List<MaterialDefinition> enabled() {
        List<MaterialDefinition> enabled = new ArrayList<>();
        for (MaterialDefinition definition : definitions.values()) {
            if (definition.enabled() && isMaterialEnabledInConfig(definition.id())) {
                enabled.add(definition);
            }
        }
        return List.copyOf(enabled);
    }

    private static boolean isMaterialEnabledInConfig(MaterialId id) {
        if ("tin".equals(id.value())) {
            // Config is not available during datagen / early mod construction.
            if (!ResourceUnifierConfig.SPEC.isLoaded()) {
                return true;
            }
            return ResourceUnifierConfig.ENABLE_TIN.getAsBoolean();
        }
        return true;
    }

    public ReplacementMap buildReplacementMap() {
        return ReplacementMap.buildDeclarative(enabled());
    }
}
