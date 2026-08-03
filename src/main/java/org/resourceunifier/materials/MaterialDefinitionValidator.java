package org.resourceunifier.materials;

import net.minecraft.resources.ResourceLocation;
import org.resourceunifier.ResourceUnifierMod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validates declarative material definitions before ReplacementMap construction.
 */
public final class MaterialDefinitionValidator {
    private static final Set<MaterialForm> FULL_ORE_SET = EnumSet.allOf(MaterialForm.class);
    private static final Set<MaterialForm> PRODUCT_MIN_SET = EnumSet.of(
            MaterialForm.INGOT,
            MaterialForm.NUGGET,
            MaterialForm.DUST,
            MaterialForm.STORAGE_BLOCK
    );

    private MaterialDefinitionValidator() {
    }

    public static void validate(MaterialDefinition definition, String sourceName) {
        List<String> errors = new ArrayList<>();

        if (definition.schemaVersion() != MaterialDefinition.SUPPORTED_SCHEMA_VERSION) {
            errors.add("unsupported schema_version " + definition.schemaVersion()
                    + " (supported: " + MaterialDefinition.SUPPORTED_SCHEMA_VERSION + ")");
        }
        if (definition.mappingVersion() <= 0) {
            errors.add("mapping_version must be positive, got " + definition.mappingVersion());
        }

        boolean hasOre = definition.canonical().containsKey(MaterialForm.ORE);
        Set<MaterialForm> required = hasOre ? FULL_ORE_SET : PRODUCT_MIN_SET;
        for (MaterialForm req : required) {
            if (!definition.canonical().containsKey(req)) {
                errors.add("missing required canonical form '" + req.key() + "'");
            }
        }
        // Product-only materials must not declare ore forms partially.
        if (!hasOre) {
            for (MaterialForm oreForm : EnumSet.of(
                    MaterialForm.ORE,
                    MaterialForm.DEEPSLATE_ORE,
                    MaterialForm.RAW_MATERIAL,
                    MaterialForm.RAW_STORAGE_BLOCK
            )) {
                if (definition.canonical().containsKey(oreForm)) {
                    errors.add("product-only material must not declare ore form '" + oreForm.key() + "' without ore");
                }
            }
        }

        Set<ResourceLocation> canonicalIds = new HashSet<>();
        for (CanonicalResource resource : definition.canonical().values()) {
            if (!ResourceUnifierMod.MOD_ID.equals(resource.id().getNamespace())) {
                errors.add("canonical target outside resource_unifier namespace: " + resource.id());
            }
            if (!canonicalIds.add(resource.id())) {
                errors.add("duplicate canonical id: " + resource.id());
            }
        }

        Map<ResourceLocation, ResourceLocation> itemSources = new HashMap<>();
        Map<ResourceLocation, ResourceLocation> blockSources = new HashMap<>();

        for (ForeignResourceMapping mapping : definition.foreign()) {
            validateForeign(mapping, definition, itemSources, blockSources, errors);
        }

        detectCycles(itemSources, "item", errors);
        detectCycles(blockSources, "block", errors);

        if (!errors.isEmpty()) {
            throw new MaterialDefinitionException(
                    sourceName + " validation failed:\n - " + String.join("\n - ", errors)
            );
        }
    }

    private static void validateForeign(
            ForeignResourceMapping mapping,
            MaterialDefinition definition,
            Map<ResourceLocation, ResourceLocation> itemSources,
            Map<ResourceLocation, ResourceLocation> blockSources,
            List<String> errors
    ) {
        if (mapping.source().equals(mapping.target())) {
            errors.add("foreign source equals target: " + mapping.source());
        }
        if (!ResourceUnifierMod.MOD_ID.equals(mapping.target().getNamespace())) {
            errors.add("foreign target outside resource_unifier namespace: " + mapping.target());
        }

        boolean knownCanonical = definition.canonical().values().stream()
                .anyMatch(c -> c.id().equals(mapping.target()));
        if (!knownCanonical) {
            errors.add("foreign mapping target is not a canonical object: " + mapping.target());
        }

        if (mapping.kind() == ForeignResourceMapping.Kind.BLOCK) {
            if (!mapping.form().isBlock()) {
                errors.add("block mapping '" + mapping.source() + "' points to item-only form '" + mapping.form().key() + "'");
            }
            ResourceLocation previous = blockSources.put(mapping.source(), mapping.target());
            if (previous != null && !previous.equals(mapping.target())) {
                errors.add("duplicate block source with different targets: " + mapping.source()
                        + " → " + previous + " and " + mapping.target());
            }
        } else {
            if (!mapping.form().isItem()) {
                errors.add("item mapping '" + mapping.source() + "' points to non-item form '" + mapping.form().key() + "'");
            }
            ResourceLocation previous = itemSources.put(mapping.source(), mapping.target());
            if (previous != null && !previous.equals(mapping.target())) {
                errors.add("duplicate item source with different targets: " + mapping.source()
                        + " → " + previous + " and " + mapping.target());
            }
        }
    }

    private static void detectCycles(Map<ResourceLocation, ResourceLocation> edges, String label, List<String> errors) {
        for (ResourceLocation start : edges.keySet()) {
            Set<ResourceLocation> visited = new HashSet<>();
            ResourceLocation current = start;
            while (current != null) {
                if (!visited.add(current)) {
                    errors.add(label + " replacement cycle involving " + start);
                    break;
                }
                current = edges.get(current);
            }
        }
    }
}
