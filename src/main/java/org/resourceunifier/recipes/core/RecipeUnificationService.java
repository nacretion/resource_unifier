package org.resourceunifier.recipes.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.materials.MaterialServices;
import org.resourceunifier.recipes.reporting.RecipeCoverageReporter;
import org.resourceunifier.unification.ReplacementMap;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Reload-safe, deterministic, idempotent recipe unification orchestrator.
 */
public final class RecipeUnificationService {
    private final List<RecipeUnificationAdapter> adapters;
    private JsonObject lastInventoryBefore = new JsonObject();
    private JsonObject lastInventoryAfter = new JsonObject();
    private JsonObject lastCoverage = new JsonObject();
    private JsonObject lastUnresolved = new JsonObject();
    private boolean applied;

    public RecipeUnificationService(List<RecipeUnificationAdapter> adapters) {
        this.adapters = List.copyOf(adapters);
    }

    public synchronized void unify(MinecraftServer server) {
        ReplacementMap map = MaterialServices.replacementMap();
        HolderLookup.Provider registries = server.registryAccess();
        RecipeManager manager = server.getRecipeManager();
        List<RecipeHolder<?>> original = new ArrayList<>(manager.getRecipes());
        lastInventoryBefore = RecipeCoverageReporter.inventory(original, map, registries);

        List<RecipeHolder<?>> rewritten = new ArrayList<>(original.size());
        List<JsonObject> unresolved = new ArrayList<>();
        int changed = 0;
        int inspected = 0;

        for (RecipeHolder<?> holder : original) {
            inspected++;
            RecipeHolder<?> current = holder;
            boolean modified = false;
            for (RecipeUnificationAdapter adapter : adapters) {
                if (!adapter.supports(current)) {
                    continue;
                }
                Optional<RecipeHolder<?>> maybe = adapter.rewrite(current, map, server);
                if (maybe.isPresent()) {
                    current = maybe.get();
                    modified = true;
                    break; // one successful adapter rewrite is enough; others would be idempotent
                }
            }
            if (modified) {
                changed++;
            }
            if (RecipeCoverageReporter.hasUnresolvedForeignOutput(current, map, registries)) {
                // Last-chance generic codec rewrite for any remaining serializer.
                Optional<RecipeHolder<?>> fallback = CodecRecipeRewriter.rewrite(current, map, server, true);
                if (fallback.isPresent()) {
                    current = fallback.get();
                    modified = true;
                    changed++;
                }
            }
            if (RecipeCoverageReporter.hasUnresolvedForeignOutput(current, map, registries)) {
                ResourceLocation serializerId = BuiltInRegistries.RECIPE_SERIALIZER.getKey(current.value().getSerializer());
                JsonObject entry = new JsonObject();
                entry.addProperty("recipe", current.id().toString());
                entry.addProperty("serializer", serializerId == null ? "unknown" : serializerId.toString());
                entry.addProperty("reason", "foreign_mapped_output_not_rewritten");
                unresolved.add(entry);
            }
            rewritten.add(current);
        }

        // Idempotency check
        int secondChanges = 0;
        List<RecipeHolder<?>> second = new ArrayList<>(rewritten.size());
        for (RecipeHolder<?> holder : rewritten) {
            RecipeHolder<?> current = holder;
            for (RecipeUnificationAdapter adapter : adapters) {
                if (!adapter.supports(current)) {
                    continue;
                }
                Optional<RecipeHolder<?>> maybe = adapter.rewrite(current, map, server);
                if (maybe.isPresent()) {
                    current = maybe.get();
                    secondChanges++;
                }
            }
            second.add(current);
        }
        if (secondChanges != 0) {
            ResourceUnifierMod.LOGGER.warn(
                    "Recipe unification second pass rewrote {} recipes (codec may rebuild identical logical recipes)",
                    secondChanges
            );
        }

        manager.replaceRecipes(second);
        lastInventoryAfter = RecipeCoverageReporter.inventory(second, map, registries);
        lastCoverage = RecipeCoverageReporter.coverage(inspected, changed, adapters, unresolved);
        lastUnresolved = new JsonObject();
        JsonArray arr = new JsonArray();
        unresolved.forEach(arr::add);
        lastUnresolved.add("unresolved", arr);
        lastUnresolved.addProperty("unresolvedMappedForeignOutput", unresolved.size());
        applied = true;

        ResourceUnifierMod.LOGGER.info(
                "Recipe unification complete: inspected={}, changed={}, unresolved={}",
                inspected,
                changed,
                unresolved.size()
        );

        try {
            Path reports = org.resourceunifier.reporting.ProjectPaths.reportsDir();
            RecipeCoverageReporter.write(reports.resolve("recipe_inventory_before.json"), lastInventoryBefore);
            RecipeCoverageReporter.write(reports.resolve("recipe_inventory_after.json"), lastInventoryAfter);
            RecipeCoverageReporter.write(reports.resolve("recipe_unification_coverage.json"), lastCoverage);
            RecipeCoverageReporter.write(reports.resolve("recipe_unification_unresolved.json"), lastUnresolved);
        } catch (IOException ex) {
            ResourceUnifierMod.LOGGER.warn("Failed writing recipe reports", ex);
        }
    }

    public boolean applied() {
        return applied;
    }

    public JsonObject lastUnresolved() {
        return lastUnresolved;
    }

    public int unresolvedCount() {
        if (!lastUnresolved.has("unresolvedMappedForeignOutput")) {
            return -1;
        }
        return lastUnresolved.get("unresolvedMappedForeignOutput").getAsInt();
    }
}
