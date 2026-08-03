package org.resourceunifier.materials;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import org.resourceunifier.ResourceUnifierMod;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Loads material JSON definitions.
 * <p>
 * JSON uses an explicit {@code foreign.blocks}/{@code foreign.items} split so
 * block vs item validation is typed rather than inferred from names.
 * Targets remain full {@link ResourceLocation}s matching the M0 audit.
 */
public final class MaterialDefinitionLoader {
    private MaterialDefinitionLoader() {
    }

    public static MaterialDefinition loadFromClasspath(String classpathLocation) {
        ClassLoader classLoader = MaterialDefinitionLoader.class.getClassLoader();
        try (InputStream stream = classLoader.getResourceAsStream(classpathLocation)) {
            if (stream == null) {
                throw new MaterialDefinitionException("Missing bundled material definition: " + classpathLocation);
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return parse(JsonParser.parseReader(reader), classpathLocation);
            }
        } catch (IOException e) {
            throw new MaterialDefinitionException("Failed to read material definition: " + classpathLocation, e);
        }
    }

    public static MaterialDefinition parse(String json) {
        return parse(JsonParser.parseString(json), "<inline>");
    }

    public static MaterialDefinition parse(JsonElement root, String sourceName) {
        if (!root.isJsonObject()) {
            throw new MaterialDefinitionException(sourceName + ": root must be a JSON object");
        }
        JsonObject object = root.getAsJsonObject();

        int schemaVersion = requireInt(object, "schema_version", sourceName);
        int mappingVersion = requireInt(object, "mapping_version", sourceName);
        if (!object.has("id") || !object.get("id").isJsonPrimitive()) {
            throw new MaterialDefinitionException(sourceName + ": missing string field 'id'");
        }
        MaterialId id;
        try {
            id = MaterialId.of(object.get("id").getAsString());
        } catch (IllegalArgumentException e) {
            throw new MaterialDefinitionException(sourceName + ": " + e.getMessage(), e);
        }

        boolean enabled = !object.has("enabled") || object.get("enabled").getAsBoolean();

        if (!object.has("canonical") || !object.get("canonical").isJsonObject()) {
            throw new MaterialDefinitionException(sourceName + ": missing object field 'canonical'");
        }
        Map<MaterialForm, CanonicalResource> canonical = parseCanonical(object.getAsJsonObject("canonical"), sourceName);

        List<ForeignResourceMapping> foreign = new ArrayList<>();
        if (object.has("foreign")) {
            if (!object.get("foreign").isJsonObject()) {
                throw new MaterialDefinitionException(sourceName + ": 'foreign' must be an object");
            }
            foreign.addAll(parseForeign(object.getAsJsonObject("foreign"), canonical, sourceName));
        }

        MaterialDefinition definition = new MaterialDefinition(
                schemaVersion,
                mappingVersion,
                id,
                enabled,
                canonical,
                foreign
        );
        MaterialDefinitionValidator.validate(definition, sourceName);
        return definition;
    }

    private static Map<MaterialForm, CanonicalResource> parseCanonical(JsonObject canonical, String sourceName) {
        Map<MaterialForm, CanonicalResource> result = new EnumMap<>(MaterialForm.class);
        for (String key : canonical.keySet()) {
            MaterialForm form = MaterialForm.fromKey(key)
                    .orElseThrow(() -> new MaterialDefinitionException(sourceName + ": unknown canonical form '" + key + "'"));
            ResourceLocation id = parseId(canonical.get(key).getAsString(), sourceName + ": canonical." + key);
            result.put(form, new CanonicalResource(form, id));
        }
        return result;
    }

    private static List<ForeignResourceMapping> parseForeign(
            JsonObject foreign,
            Map<MaterialForm, CanonicalResource> canonical,
            String sourceName
    ) {
        List<ForeignResourceMapping> result = new ArrayList<>();
        if (foreign.has("blocks")) {
            result.addAll(parseForeignSection(
                    foreign.getAsJsonObject("blocks"),
                    ForeignResourceMapping.Kind.BLOCK,
                    canonical,
                    sourceName + ": foreign.blocks"
            ));
        }
        if (foreign.has("items")) {
            result.addAll(parseForeignSection(
                    foreign.getAsJsonObject("items"),
                    ForeignResourceMapping.Kind.ITEM,
                    canonical,
                    sourceName + ": foreign.items"
            ));
        }
        // Flat map compatibility: {"mod:id": "resource_unifier:..."} is rejected in favour of typed sections.
        for (String key : foreign.keySet()) {
            if (!key.equals("blocks") && !key.equals("items")) {
                throw new MaterialDefinitionException(
                        sourceName + ": unsupported foreign key '" + key + "'; use foreign.blocks / foreign.items"
                );
            }
        }
        return result;
    }

    private static List<ForeignResourceMapping> parseForeignSection(
            JsonObject section,
            ForeignResourceMapping.Kind kind,
            Map<MaterialForm, CanonicalResource> canonical,
            String sourceName
    ) {
        List<ForeignResourceMapping> result = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : section.entrySet()) {
            ResourceLocation source = parseId(entry.getKey(), sourceName + " source");
            ResourceLocation target = parseId(entry.getValue().getAsString(), sourceName + " target for " + entry.getKey());

            MaterialForm form = resolveFormForTarget(target, canonical, sourceName, entry.getKey());
            result.add(new ForeignResourceMapping(source, target, form, kind));
        }
        return result;
    }

    private static MaterialForm resolveFormForTarget(
            ResourceLocation target,
            Map<MaterialForm, CanonicalResource> canonical,
            String sourceName,
            String sourceKey
    ) {
        for (Map.Entry<MaterialForm, CanonicalResource> entry : canonical.entrySet()) {
            if (entry.getValue().id().equals(target)) {
                return entry.getKey();
            }
        }
        throw new MaterialDefinitionException(
                sourceName + ": mapping '" + sourceKey + "' → '" + target + "' does not match any canonical form"
        );
    }

    private static ResourceLocation parseId(String raw, String context) {
        Objects.requireNonNull(raw, context);
        ResourceLocation id = ResourceLocation.tryParse(raw.trim().toLowerCase(Locale.ROOT));
        if (id == null) {
            throw new MaterialDefinitionException(context + ": invalid ResourceLocation '" + raw + "'");
        }
        return id;
    }

    private static int requireInt(JsonObject object, String field, String sourceName) {
        if (!object.has(field) || !object.get(field).isJsonPrimitive()) {
            throw new MaterialDefinitionException(sourceName + ": missing int field '" + field + "'");
        }
        try {
            return object.get(field).getAsInt();
        } catch (RuntimeException e) {
            throw new MaterialDefinitionException(sourceName + ": field '" + field + "' must be an integer", e);
        }
    }

    public static String bundledPath(MaterialId id) {
        return "data/" + ResourceUnifierMod.MOD_ID + "/materials/" + id.value() + ".json";
    }
}
