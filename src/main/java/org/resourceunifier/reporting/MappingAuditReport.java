package org.resourceunifier.reporting;

import org.resourceunifier.config.ResourceUnifierConfig;
import org.resourceunifier.materials.CanonicalResource;
import org.resourceunifier.materials.MaterialDefinition;
import org.resourceunifier.materials.MaterialRegistry;
import org.resourceunifier.unification.ReplacementMap;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Structured diagnostics for loaded materials and mappings.
 */
public final class MappingAuditReport {
    private final List<String> lines;

    private MappingAuditReport(List<String> lines) {
        this.lines = List.copyOf(lines);
    }

    public static MappingAuditReport from(MaterialRegistry registry, ReplacementMap map) {
        List<String> lines = new ArrayList<>();
        lines.add("=== resource_unifier mapping audit ===");
        for (MaterialDefinition definition : registry.enabled()) {
            lines.add("material=" + definition.id().value()
                    + " schema=" + definition.schemaVersion()
                    + " mapping_version=" + definition.mappingVersion()
                    + " enabled=" + definition.enabled());
            String forms = definition.canonical().values().stream()
                    .map(CanonicalResource::id)
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            lines.add("  canonical_forms=[" + forms + "]");
        }

        lines.add("item_mappings=" + map.itemMappingCount());
        lines.add("block_mappings=" + map.blockMappingCount());
        lines.add("resolved_items=" + map.resolvedItemCount());
        lines.add("resolved_blocks=" + map.resolvedBlockCount());

        List<ReplacementMap.MissingForeignEntry> missing = map.missingForeign();
        lines.add("missing_foreign=" + missing.size());
        for (ReplacementMap.MissingForeignEntry entry : missing) {
            lines.add("  MISSING " + entry.kind() + " " + entry.source() + " -> " + entry.target());
        }

        List<String> found = new ArrayList<>();
        map.itemIdMappings().forEach((source, target) -> {
            boolean absent = missing.stream().anyMatch(m -> m.source().equals(source));
            if (!absent) {
                found.add(source + " -> " + target);
            }
        });
        lines.add("declared_item_mappings=" + map.itemIdMappings().size());
        lines.add("=== end audit ===");
        return new MappingAuditReport(lines);
    }

    public List<String> lines() {
        return lines;
    }

    public void logTo(Logger logger) {
        boolean logMissing = !ResourceUnifierConfig.SPEC.isLoaded()
                || ResourceUnifierConfig.LOG_MISSING_FOREIGN_ENTRIES.getAsBoolean();
        for (String line : lines) {
            if (line.contains("MISSING")) {
                if (logMissing) {
                    logger.warn(line);
                }
            } else {
                logger.info(line);
            }
        }
    }

    public String asText() {
        return String.join("\n", lines);
    }
}
