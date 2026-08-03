package org.resourceunifier.migration.core;

import net.minecraft.resources.ResourceLocation;

public record UnsupportedStorageRecord(
        ResourceLocation dimension,
        String positionOrEntityId,
        String modId,
        String className,
        String reason
) {
}
