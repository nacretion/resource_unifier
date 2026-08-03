package org.resourceunifier.compatibility.modernindustrialization.worldgen;

import net.minecraft.resources.ResourceLocation;

/**
 * Confirmed Modern Industrialization 2.5.5 tin placed-feature IDs.
 */
public final class MiWorldgenIds {
    public static final String MOD_ID = "modern_industrialization";

    public static final ResourceLocation ORE_GENERATOR_TIN = id("ore_generator_tin");
    public static final ResourceLocation DEEPSLATE_ORE_GENERATOR_TIN = id("deepslate_ore_generator_tin");

    private MiWorldgenIds() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
