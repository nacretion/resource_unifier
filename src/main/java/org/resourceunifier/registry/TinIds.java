package org.resourceunifier.registry;

import net.minecraft.resources.ResourceLocation;
import org.resourceunifier.ResourceUnifierMod;

/**
 * Canonical tin registry IDs. Safe to reference in unit tests without DeferredRegister init.
 */
public final class TinIds {
    public static final ResourceLocation TIN_ORE = id("tin_ore");
    public static final ResourceLocation DEEPSLATE_TIN_ORE = id("deepslate_tin_ore");
    public static final ResourceLocation TIN_BLOCK = id("tin_block");
    public static final ResourceLocation RAW_TIN_BLOCK = id("raw_tin_block");
    public static final ResourceLocation RAW_TIN = id("raw_tin");
    public static final ResourceLocation TIN_INGOT = id("tin_ingot");
    public static final ResourceLocation TIN_NUGGET = id("tin_nugget");
    public static final ResourceLocation TIN_DUST = id("tin_dust");

    private TinIds() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ResourceUnifierMod.MOD_ID, path);
    }
}
