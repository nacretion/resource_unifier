package org.resourceunifier.recipes.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.resourceunifier.materials.MaterialDefinition;
import org.resourceunifier.materials.MaterialForm;
import org.resourceunifier.materials.MaterialServices;
import org.resourceunifier.unification.ReplacementMap;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Serializer-agnostic recipe rewrite via public {@link Recipe#CODEC}.
 * Replaces foreign mapped item IDs; prefers common tags for ingredient item fields.
 */
public final class CodecRecipeRewriter {
    private CodecRecipeRewriter() {
    }

    public static Optional<RecipeHolder<?>> rewrite(
            RecipeHolder<?> holder,
            ReplacementMap map,
            MinecraftServer server,
            boolean preferTagsForInputs
    ) {
        HolderLookup.Provider registries = server.registryAccess();
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        var encode = Recipe.CODEC.encodeStart(ops, holder.value());
        if (encode.isError()) {
            return Optional.empty();
        }
        JsonElement json = encode.getOrThrow();
        RewriteStats stats = new RewriteStats();
        JsonElement rewritten = rewriteElement(json, map, preferTagsForInputs, true, stats);
        if (!stats.changed) {
            return Optional.empty();
        }
        var decode = Recipe.CODEC.parse(ops, rewritten);
        if (decode.isError()) {
            return Optional.empty();
        }
        Recipe<?> recipe = decode.getOrThrow();
        return Optional.of(new RecipeHolder<>(holder.id(), recipe));
    }

    private static JsonElement rewriteElement(
            JsonElement element,
            ReplacementMap map,
            boolean preferTagsForInputs,
            boolean allowTagRewrite,
            RewriteStats stats
    ) {
        if (element == null || element.isJsonNull()) {
            return element;
        }
        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            JsonArray out = new JsonArray();
            for (JsonElement child : array) {
                out.add(rewriteElement(child, map, preferTagsForInputs, allowTagRewrite, stats));
            }
            return out;
        }
        if (!element.isJsonObject()) {
            return element;
        }

        JsonObject object = element.getAsJsonObject();
        JsonObject out = new JsonObject();

        // Exact item object: {"item":"mod:id"} optionally with count
        if (object.has("item") && object.get("item").isJsonPrimitive()) {
            String raw = object.get("item").getAsString();
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id != null) {
                Optional<ResourceLocation> canonical = map.canonicalItemId(id);
                if (canonical.isPresent() && !canonical.get().equals(id)) {
                    if (preferTagsForInputs && allowTagRewrite && looksLikeIngredientObject(object)) {
                        Optional<String> tag = commonTagForCanonical(canonical.get());
                        if (tag.isPresent()) {
                            out.addProperty("tag", tag.get());
                            // preserve non-item fields except item
                            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                                if (!entry.getKey().equals("item")) {
                                    out.add(entry.getKey(), rewriteElement(entry.getValue(), map, preferTagsForInputs, false, stats));
                                }
                            }
                            stats.changed = true;
                            return out;
                        }
                    }
                    out.addProperty("item", canonical.get().toString());
                    for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                        if (!entry.getKey().equals("item")) {
                            out.add(entry.getKey(), rewriteElement(entry.getValue(), map, preferTagsForInputs, false, stats));
                        }
                    }
                    stats.changed = true;
                    return out;
                }
            }
        }

        // Result-style id field used by some serializers
        if (object.has("id") && object.get("id").isJsonPrimitive() && isItemLikeObject(object)) {
            String raw = object.get("id").getAsString();
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id != null) {
                Optional<ResourceLocation> canonical = map.canonicalItemId(id);
                if (canonical.isPresent() && !canonical.get().equals(id)) {
                    out.addProperty("id", canonical.get().toString());
                    for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                        if (!entry.getKey().equals("id")) {
                            out.add(entry.getKey(), rewriteElement(entry.getValue(), map, preferTagsForInputs, false, stats));
                        }
                    }
                    stats.changed = true;
                    return out;
                }
            }
        }

        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String key = entry.getKey().toLowerCase(Locale.ROOT);
            boolean childAllowTags = allowTagRewrite && isIngredientKey(key);
            boolean childForceExact = isOutputKey(key);
            out.add(
                    entry.getKey(),
                    rewriteElement(
                            entry.getValue(),
                            map,
                            preferTagsForInputs,
                            childForceExact ? false : childAllowTags,
                            stats
                    )
            );
        }
        return out;
    }

    private static boolean looksLikeIngredientObject(JsonObject object) {
        // Ingredient item refs usually lack components / have only item(+count rarely).
        return !object.has("components") && !object.has("count");
    }

    private static boolean isItemLikeObject(JsonObject object) {
        return object.has("Count") || object.has("count") || object.has("components") || object.size() <= 3;
    }

    private static boolean isIngredientKey(String key) {
        return key.contains("ingredient")
                || key.equals("ingredients")
                || key.equals("input")
                || key.equals("inputs")
                || key.equals("item_input")
                || key.equals("item_inputs")
                || key.equals("catalyst");
    }

    private static boolean isOutputKey(String key) {
        return key.contains("result")
                || key.equals("output")
                || key.equals("outputs")
                || key.equals("item_output")
                || key.equals("item_outputs")
                || key.equals("main_output");
    }

    private static Optional<String> commonTagForCanonical(ResourceLocation canonical) {
        for (MaterialDefinition definition : MaterialServices.materialRegistry().enabled()) {
            for (Map.Entry<MaterialForm, org.resourceunifier.materials.CanonicalResource> entry : definition.canonical().entrySet()) {
                if (!entry.getValue().id().equals(canonical)) {
                    continue;
                }
                String material = definition.id().value();
                return switch (entry.getKey()) {
                    case INGOT -> Optional.of("c:ingots/" + material);
                    case NUGGET -> Optional.of("c:nuggets/" + material);
                    case DUST -> Optional.of("c:dusts/" + material);
                    case RAW_MATERIAL -> Optional.of("c:raw_materials/" + material);
                    case ORE -> Optional.of("c:ores/" + material);
                    case STORAGE_BLOCK -> Optional.of("c:storage_blocks/" + material);
                    case RAW_STORAGE_BLOCK -> Optional.of("c:storage_blocks/raw_" + material);
                    case DEEPSLATE_ORE -> Optional.of("c:ores/" + material);
                };
            }
        }
        return Optional.empty();
    }

    private static final class RewriteStats {
        private boolean changed;
    }
}
