package org.resourceunifier.materials;

import net.minecraft.resources.ResourceLocation;

/**
 * Declarative foreign → canonical mapping.
 * {@link Kind#BLOCK} entries also produce a BlockItem item mapping at build time.
 */
public record ForeignResourceMapping(
        ResourceLocation source,
        ResourceLocation target,
        MaterialForm form,
        Kind kind
) {
    public enum Kind {
        ITEM,
        BLOCK
    }

    public ForeignResourceMapping {
        if (source == null || target == null || form == null || kind == null) {
            throw new IllegalArgumentException("ForeignResourceMapping fields must not be null");
        }
    }
}
