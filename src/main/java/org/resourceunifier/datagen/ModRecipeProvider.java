package org.resourceunifier.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.crafting.Ingredient;
import org.resourceunifier.registry.ModBlocks;
import org.resourceunifier.registry.ModItems;
import org.resourceunifier.recipes.TinRecipeIds;
import org.resourceunifier.tags.CommonTinTags;

import java.util.concurrent.CompletableFuture;

public final class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        // Compression / decompression — tag inputs where safe; always canonical outputs.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.TIN_INGOT.get())
                .define('#', CommonTinTags.ITEM_NUGGETS_TIN)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .unlockedBy("has_tin_nugget", has(CommonTinTags.ITEM_NUGGETS_TIN))
                .save(output, TinRecipeIds.NUGGETS_TO_INGOT);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.TIN_NUGGET.get(), 9)
                .requires(CommonTinTags.ITEM_INGOTS_TIN)
                .unlockedBy("has_tin_ingot", has(CommonTinTags.ITEM_INGOTS_TIN))
                .save(output, TinRecipeIds.INGOT_TO_NUGGETS);

        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModItems.TIN_BLOCK.get())
                .define('#', CommonTinTags.ITEM_INGOTS_TIN)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .unlockedBy("has_tin_ingot", has(CommonTinTags.ITEM_INGOTS_TIN))
                .save(output, TinRecipeIds.INGOTS_TO_BLOCK);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.TIN_INGOT.get(), 9)
                .requires(CommonTinTags.ITEM_STORAGE_BLOCKS_TIN)
                .unlockedBy("has_tin_block", has(CommonTinTags.ITEM_STORAGE_BLOCKS_TIN))
                .save(output, TinRecipeIds.BLOCK_TO_INGOTS);

        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModItems.RAW_TIN_BLOCK.get())
                .define('#', CommonTinTags.ITEM_RAW_MATERIALS_TIN)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .unlockedBy("has_raw_tin", has(CommonTinTags.ITEM_RAW_MATERIALS_TIN))
                .save(output, TinRecipeIds.RAW_TO_BLOCK);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.RAW_TIN.get(), 9)
                .requires(CommonTinTags.ITEM_STORAGE_BLOCKS_RAW_TIN)
                .unlockedBy("has_raw_tin_block", has(CommonTinTags.ITEM_STORAGE_BLOCKS_RAW_TIN))
                .save(output, TinRecipeIds.BLOCK_TO_RAW);

        // Cooking — Mekanism-aligned XP/time profile .
        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(ModBlocks.TIN_ORE.get()),
                        RecipeCategory.MISC,
                        ModItems.TIN_INGOT.get(),
                        TinRecipeIds.ORE_COOKING_EXPERIENCE,
                        TinRecipeIds.SMELTING_TIME
                )
                .unlockedBy("has_tin_ore", has(ModBlocks.TIN_ORE.get()))
                .save(output, TinRecipeIds.SMELTING_ORE);

        SimpleCookingRecipeBuilder.blasting(
                        Ingredient.of(ModBlocks.TIN_ORE.get()),
                        RecipeCategory.MISC,
                        ModItems.TIN_INGOT.get(),
                        TinRecipeIds.ORE_COOKING_EXPERIENCE,
                        TinRecipeIds.BLASTING_TIME
                )
                .unlockedBy("has_tin_ore", has(ModBlocks.TIN_ORE.get()))
                .save(output, TinRecipeIds.BLASTING_ORE);

        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(ModBlocks.DEEPSLATE_TIN_ORE.get()),
                        RecipeCategory.MISC,
                        ModItems.TIN_INGOT.get(),
                        TinRecipeIds.ORE_COOKING_EXPERIENCE,
                        TinRecipeIds.SMELTING_TIME
                )
                .unlockedBy("has_deepslate_tin_ore", has(ModBlocks.DEEPSLATE_TIN_ORE.get()))
                .save(output, TinRecipeIds.SMELTING_DEEPSLATE_ORE);

        SimpleCookingRecipeBuilder.blasting(
                        Ingredient.of(ModBlocks.DEEPSLATE_TIN_ORE.get()),
                        RecipeCategory.MISC,
                        ModItems.TIN_INGOT.get(),
                        TinRecipeIds.ORE_COOKING_EXPERIENCE,
                        TinRecipeIds.BLASTING_TIME
                )
                .unlockedBy("has_deepslate_tin_ore", has(ModBlocks.DEEPSLATE_TIN_ORE.get()))
                .save(output, TinRecipeIds.BLASTING_DEEPSLATE_ORE);

        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(ModItems.RAW_TIN.get()),
                        RecipeCategory.MISC,
                        ModItems.TIN_INGOT.get(),
                        TinRecipeIds.ORE_COOKING_EXPERIENCE,
                        TinRecipeIds.SMELTING_TIME
                )
                .unlockedBy("has_raw_tin", has(ModItems.RAW_TIN.get()))
                .save(output, TinRecipeIds.SMELTING_RAW);

        SimpleCookingRecipeBuilder.blasting(
                        Ingredient.of(ModItems.RAW_TIN.get()),
                        RecipeCategory.MISC,
                        ModItems.TIN_INGOT.get(),
                        TinRecipeIds.ORE_COOKING_EXPERIENCE,
                        TinRecipeIds.BLASTING_TIME
                )
                .unlockedBy("has_raw_tin", has(ModItems.RAW_TIN.get()))
                .save(output, TinRecipeIds.BLASTING_RAW);

        // Dust → ingot via c:dusts/tin. 1:1, no machine-chain coefficient change.
        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(CommonTinTags.ITEM_DUSTS_TIN),
                        RecipeCategory.MISC,
                        ModItems.TIN_INGOT.get(),
                        TinRecipeIds.DUST_COOKING_EXPERIENCE,
                        TinRecipeIds.SMELTING_TIME
                )
                .unlockedBy("has_tin_dust", has(CommonTinTags.ITEM_DUSTS_TIN))
                .save(output, TinRecipeIds.SMELTING_DUST);

        SimpleCookingRecipeBuilder.blasting(
                        Ingredient.of(CommonTinTags.ITEM_DUSTS_TIN),
                        RecipeCategory.MISC,
                        ModItems.TIN_INGOT.get(),
                        TinRecipeIds.DUST_COOKING_EXPERIENCE,
                        TinRecipeIds.BLASTING_TIME
                )
                .unlockedBy("has_tin_dust", has(CommonTinTags.ITEM_DUSTS_TIN))
                .save(output, TinRecipeIds.BLASTING_DUST);
    }
}
