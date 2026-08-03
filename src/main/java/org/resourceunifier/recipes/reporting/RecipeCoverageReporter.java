package org.resourceunifier.recipes.reporting;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.resourceunifier.recipes.core.RecipeItemRewriter;
import org.resourceunifier.recipes.core.RecipeUnificationAdapter;
import org.resourceunifier.unification.ReplacementMap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RecipeCoverageReporter {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private RecipeCoverageReporter() {
    }

    public static JsonObject inventory(
            Collection<RecipeHolder<?>> recipes,
            ReplacementMap map,
            HolderLookup.Provider registries
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("recipeCount", recipes.size());
        Map<String, Integer> byNamespace = new LinkedHashMap<>();
        Map<String, Integer> bySerializer = new LinkedHashMap<>();
        int foreignOutputs = 0;
        JsonArray samples = new JsonArray();
        for (RecipeHolder<?> holder : recipes) {
            String ns = holder.id().getNamespace();
            byNamespace.merge(ns, 1, Integer::sum);
            ResourceLocation serializer = BuiltInRegistries.RECIPE_SERIALIZER.getKey(holder.value().getSerializer());
            String ser = serializer == null ? "unknown" : serializer.toString();
            bySerializer.merge(ser, 1, Integer::sum);
            if (hasUnresolvedForeignOutput(holder, map, registries)) {
                foreignOutputs++;
                if (samples.size() < 50) {
                    JsonObject sample = new JsonObject();
                    sample.addProperty("id", holder.id().toString());
                    sample.addProperty("serializer", ser);
                    samples.add(sample);
                }
            }
        }
        root.add("byNamespace", toObject(byNamespace));
        root.add("bySerializer", toObject(bySerializer));
        root.addProperty("foreignMappedOutputs", foreignOutputs);
        root.add("foreignOutputSamples", samples);
        return root;
    }

    public static JsonObject coverage(
            int inspected,
            int changed,
            List<RecipeUnificationAdapter> adapters,
            List<JsonObject> unresolved
    ) {
        JsonObject root = new JsonObject();
        root.addProperty("inspected", inspected);
        root.addProperty("changed", changed);
        root.addProperty("unresolvedMappedForeignOutput", unresolved.size());
        JsonArray adapterIds = new JsonArray();
        adapters.forEach(a -> adapterIds.add(a.id()));
        root.add("adapters", adapterIds);
        root.addProperty("success", unresolved.isEmpty());
        return root;
    }

    public static boolean hasUnresolvedForeignOutput(
            RecipeHolder<?> holder,
            ReplacementMap map,
            HolderLookup.Provider registries
    ) {
        try {
            ItemStack result = holder.value().getResultItem(registries);
            if (!RecipeItemRewriter.isForeignMapped(result, map)) {
                return false;
            }
            // Tag-based outputs may resolve to a foreign preferred item even when the recipe
            // already uses common tags (no exact foreign item IDs). Those are not unresolved rewrites.
            return recipeJsonContainsExactForeignItem(holder, map, registries);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public static boolean recipeJsonContainsExactForeignItem(
            RecipeHolder<?> holder,
            ReplacementMap map,
            HolderLookup.Provider registries
    ) {
        try {
            var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, registries);
            var encoded = net.minecraft.world.item.crafting.Recipe.CODEC.encodeStart(ops, holder.value());
            if (encoded.isError()) {
                return true; // cannot prove cleanliness
            }
            return jsonContainsForeignItemId(encoded.getOrThrow(), map);
        } catch (RuntimeException ex) {
            return true;
        }
    }

    private static boolean jsonContainsForeignItemId(com.google.gson.JsonElement element, ReplacementMap map) {
        if (element == null || element.isJsonNull()) {
            return false;
        }
        if (element.isJsonArray()) {
            for (com.google.gson.JsonElement child : element.getAsJsonArray()) {
                if (jsonContainsForeignItemId(child, map)) {
                    return true;
                }
            }
            return false;
        }
        if (!element.isJsonObject()) {
            return false;
        }
        com.google.gson.JsonObject object = element.getAsJsonObject();
        if (object.has("item") && object.get("item").isJsonPrimitive()) {
            ResourceLocation id = ResourceLocation.tryParse(object.get("item").getAsString());
            if (id != null) {
                var canonical = map.canonicalItemId(id);
                if (canonical.isPresent() && !canonical.get().equals(id)) {
                    return true;
                }
            }
        }
        if (object.has("id") && object.get("id").isJsonPrimitive() && (object.has("count") || object.has("Count"))) {
            ResourceLocation id = ResourceLocation.tryParse(object.get("id").getAsString());
            if (id != null) {
                var canonical = map.canonicalItemId(id);
                if (canonical.isPresent() && !canonical.get().equals(id)) {
                    return true;
                }
            }
        }
        for (var entry : object.entrySet()) {
            if (jsonContainsForeignItemId(entry.getValue(), map)) {
                return true;
            }
        }
        return false;
    }

    public static void write(Path path, JsonObject json) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(json));
    }

    private static JsonObject toObject(Map<String, Integer> map) {
        JsonObject obj = new JsonObject();
        map.forEach(obj::addProperty);
        return obj;
    }
}
