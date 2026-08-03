package org.resourceunifier.compatibility.mekanism.worldgen;

import net.minecraft.resources.ResourceLocation;

/**
 * Confirmed Mekanism 10.7.19 tin placed-feature IDs (not blocks / configured-only IDs).
 */
public final class MekanismWorldgenIds {
    public static final String MOD_ID = "mekanism";

    public static final ResourceLocation ORE_TIN_SMALL = id("ore_tin_small");
    public static final ResourceLocation ORE_TIN_LARGE = id("ore_tin_large");
    public static final ResourceLocation BIOME_MODIFIER_TIN = id("tin");
    public static final ResourceLocation SPAWN_ORES_BIOME_TAG = ResourceLocation.fromNamespaceAndPath(MOD_ID, "spawn_ores");

    private MekanismWorldgenIds() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
