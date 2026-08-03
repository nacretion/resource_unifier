package org.resourceunifier.recipes.core;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.resourceunifier.unification.ReplacementMap;

import java.util.Optional;

public final class RecipeItemRewriter {
    private RecipeItemRewriter() {
    }

    public static ItemStack canonicalizeOutput(ItemStack stack, ReplacementMap map) {
        if (stack.isEmpty()) {
            return stack;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Optional<ResourceLocation> canonicalId = map.canonicalItemId(id);
        if (canonicalId.isEmpty() || canonicalId.get().equals(id)) {
            return stack;
        }
        Item canonical = BuiltInRegistries.ITEM.get(canonicalId.get());
        if (canonical == null || canonical == net.minecraft.world.item.Items.AIR) {
            return stack;
        }
        ItemStack rewritten = new ItemStack(canonical, stack.getCount());
        rewritten.applyComponents(stack.getComponentsPatch());
        return rewritten;
    }

    public static boolean isForeignMapped(ItemStack stack, ReplacementMap map) {
        if (stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Optional<ResourceLocation> canonicalId = map.canonicalItemId(id);
        return canonicalId.isPresent() && !canonicalId.get().equals(id);
    }

    public static boolean ingredientContainsForeignExact(Ingredient ingredient, ReplacementMap map) {
        for (ItemStack stack : ingredient.getItems()) {
            if (isForeignMapped(stack, map)) {
                return true;
            }
        }
        return false;
    }
}
