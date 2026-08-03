package org.resourceunifier.materials;

import net.minecraft.resources.ResourceLocation;

import java.util.Locale;
import java.util.Objects;

/**
 * Stable material identifier (e.g. {@code tin}).
 */
public final class MaterialId {
    private final String value;

    private MaterialId(String value) {
        this.value = value;
    }

    public static MaterialId of(String value) {
        Objects.requireNonNull(value, "value");
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || !ResourceLocation.isValidPath(normalized)) {
            throw new IllegalArgumentException("Invalid material id: " + value);
        }
        return new MaterialId(normalized);
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MaterialId other && value.equals(other.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}
