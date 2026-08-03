package org.resourceunifier.recipes.vanilla;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.resourceunifier.recipes.core.CodecRecipeRewriter;
import org.resourceunifier.recipes.core.RecipeUnificationAdapter;
import org.resourceunifier.unification.ReplacementMap;

import java.util.Optional;

public final class VanillaRecipeUnificationAdapter implements RecipeUnificationAdapter {
    @Override
    public String id() {
        return "vanilla";
    }

    @Override
    public boolean supports(RecipeHolder<?> holder) {
        Object recipe = holder.value();
        return recipe instanceof CraftingRecipe
                || recipe instanceof AbstractCookingRecipe
                || recipe instanceof StonecutterRecipe
                || recipe instanceof SmithingRecipe
                || recipe instanceof SmeltingRecipe
                || recipe instanceof BlastingRecipe
                || recipe instanceof SmokingRecipe
                || recipe instanceof CampfireCookingRecipe
                || recipe instanceof ShapedRecipe
                || recipe instanceof ShapelessRecipe;
    }

    @Override
    public Optional<RecipeHolder<?>> rewrite(RecipeHolder<?> holder, ReplacementMap map, MinecraftServer server) {
        return CodecRecipeRewriter.rewrite(holder, map, server, true);
    }
}
