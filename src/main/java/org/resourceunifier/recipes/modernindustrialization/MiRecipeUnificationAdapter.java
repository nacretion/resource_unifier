package org.resourceunifier.recipes.modernindustrialization;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.resourceunifier.recipes.core.CodecRecipeRewriter;
import org.resourceunifier.recipes.core.RecipeUnificationAdapter;
import org.resourceunifier.unification.ReplacementMap;

import java.util.Optional;

public final class MiRecipeUnificationAdapter implements RecipeUnificationAdapter {
    @Override
    public String id() {
        return "modern_industrialization";
    }

    @Override
    public boolean supports(RecipeHolder<?> holder) {
        ResourceLocation serializer = BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer());
        return serializer != null && "modern_industrialization".equals(serializer.getNamespace());
    }

    @Override
    public Optional<RecipeHolder<?>> rewrite(RecipeHolder<?> holder, ReplacementMap map, MinecraftServer server) {
        return CodecRecipeRewriter.rewrite(holder, map, server, true);
    }
}
