package org.resourceunifier.recipes.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.resourceunifier.unification.ReplacementMap;

import java.util.Optional;

/**
 * Adapter that can rewrite a single recipe holder to use canonical outputs / tag inputs.
 */
public interface RecipeUnificationAdapter {
    String id();

    boolean supports(RecipeHolder<?> holder);

    /**
     * @return rewritten holder, or empty if this adapter does not change the recipe
     */
    Optional<RecipeHolder<?>> rewrite(RecipeHolder<?> holder, ReplacementMap map, MinecraftServer server);
}
