package org.resourceunifier.materials;

import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Immutable material definition loaded from bundled JSON.
 */
public final class MaterialDefinition {
    public static final int SUPPORTED_SCHEMA_VERSION = 1;

    private final int schemaVersion;
    private final int mappingVersion;
    private final MaterialId id;
    private final boolean enabled;
    private final Map<MaterialForm, CanonicalResource> canonical;
    private final List<ForeignResourceMapping> foreign;

    public MaterialDefinition(
            int schemaVersion,
            int mappingVersion,
            MaterialId id,
            boolean enabled,
            Map<MaterialForm, CanonicalResource> canonical,
            List<ForeignResourceMapping> foreign
    ) {
        this.schemaVersion = schemaVersion;
        this.mappingVersion = mappingVersion;
        this.id = Objects.requireNonNull(id, "id");
        this.enabled = enabled;
        this.canonical = Collections.unmodifiableMap(new EnumMap<>(canonical));
        this.foreign = List.copyOf(foreign);
    }

    public int schemaVersion() {
        return schemaVersion;
    }

    public int mappingVersion() {
        return mappingVersion;
    }

    public MaterialId id() {
        return id;
    }

    public boolean enabled() {
        return enabled;
    }

    public Map<MaterialForm, CanonicalResource> canonical() {
        return canonical;
    }

    public List<ForeignResourceMapping> foreign() {
        return foreign;
    }

    public Optional<CanonicalResource> canonical(MaterialForm form) {
        return Optional.ofNullable(canonical.get(form));
    }

    public Optional<ResourceLocation> canonicalId(MaterialForm form) {
        return canonical(form).map(CanonicalResource::id);
    }
}
