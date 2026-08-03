package org.resourceunifier.recipes;

import net.minecraft.resources.ResourceLocation;
import org.resourceunifier.ResourceUnifierMod;

/**
 * Stable recipe identifiers for canonical tin crafting / cooking.
 */
public final class TinRecipeIds {
    public static final ResourceLocation NUGGETS_TO_INGOT = id("tin_ingot_from_nuggets");
    public static final ResourceLocation INGOT_TO_NUGGETS = id("tin_nugget_from_ingot");
    public static final ResourceLocation INGOTS_TO_BLOCK = id("tin_block_from_ingots");
    public static final ResourceLocation BLOCK_TO_INGOTS = id("tin_ingot_from_block");
    public static final ResourceLocation RAW_TO_BLOCK = id("raw_tin_block_from_raw");
    public static final ResourceLocation BLOCK_TO_RAW = id("raw_tin_from_block");

    public static final ResourceLocation SMELTING_ORE = id("tin_ingot_from_ore_smelting");
    public static final ResourceLocation BLASTING_ORE = id("tin_ingot_from_ore_blasting");
    public static final ResourceLocation SMELTING_DEEPSLATE_ORE = id("tin_ingot_from_deepslate_ore_smelting");
    public static final ResourceLocation BLASTING_DEEPSLATE_ORE = id("tin_ingot_from_deepslate_ore_blasting");
    public static final ResourceLocation SMELTING_RAW = id("tin_ingot_from_raw_smelting");
    public static final ResourceLocation BLASTING_RAW = id("tin_ingot_from_raw_blasting");
    public static final ResourceLocation SMELTING_DUST = id("tin_ingot_from_dust_smelting");
    public static final ResourceLocation BLASTING_DUST = id("tin_ingot_from_dust_blasting");

    /** Ore / raw cooking XP aligned with Mekanism tin (0.6). */
    public static final float ORE_COOKING_EXPERIENCE = 0.6F;
    /** Dust cooking XP aligned with Mekanism tin dust (0.3). */
    public static final float DUST_COOKING_EXPERIENCE = 0.3F;
    public static final int SMELTING_TIME = 200;
    public static final int BLASTING_TIME = 100;

    private TinRecipeIds() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ResourceUnifierMod.MOD_ID, path);
    }
}
