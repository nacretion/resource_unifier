package org.resourceunifier.materials;

import net.minecraft.resources.ResourceLocation;

/**
 * Canonical registry target for one material form.
 */
public record CanonicalResource(MaterialForm form, ResourceLocation id) {
    public CanonicalResource {
        if (form == null) {
            throw new IllegalArgumentException("form must not be null");
        }
        if (id == null) {
            throw new IllegalArgumentException("id must not be null");
        }
    }
}
