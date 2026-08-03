package org.resourceunifier.unification.item;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Classifies data components by registry id for canonicalization safety policy.
 */
public final class ComponentClassifier {
    private static final Set<String> SAFE = Set.of(
            "custom_name",
            "lore",
            "enchantments",
            "custom_model_data",
            "rarity",
            "repair_cost",
            "enchantment_glint_override",
            "hide_tooltip",
            "hide_additional_tooltip",
            "dyed_color"
    );

    private static final Set<String> CONDITIONAL = Set.of(
            "damage",
            "max_damage",
            "unbreakable",
            "attribute_modifiers",
            "can_place_on",
            "can_break",
            "custom_data"
    );

    private static final Set<String> FORBIDDEN = Set.of(
            "container",
            "container_loot",
            "bundle_contents",
            "charged_projectiles",
            "writable_book_content",
            "written_book_content",
            "entity_data",
            "bucket_entity_data",
            "block_entity_data",
            "bees",
            "lock",
            "profile",
            "instrument",
            "map_id",
            "map_decorations",
            "map_color",
            "map_post_processing",
            "potions",
            "suspicious_stew_effects",
            "trim",
            "debug_stick_state",
            "fireworks",
            "firework_explosion",
            "lodestone_tracker",
            "recipes",
            "banner_patterns",
            "base_color",
            "pot_decorations",
            "ominous_bottle_amplifier",
            "jukebox_playable",
            "food",
            "tool",
            "stored_enchantments",
            "block_state",
            "note_block_sound",
            "intangible_projectile",
            "creative_slot_lock",
            "fire_resistant"
    );

    private ComponentClassifier() {
    }

    public static ComponentSafety classify(DataComponentType<?> type) {
        Objects.requireNonNull(type, "type");
        ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
        if (id == null) {
            return ComponentSafety.FORBIDDEN;
        }
        return classify(id);
    }

    public static ComponentSafety classify(ResourceLocation id) {
        Objects.requireNonNull(id, "id");
        return classifyPath(id.getPath());
    }

    static ComponentSafety classifyPath(String path) {
        String normalized = path.toLowerCase(Locale.ROOT);
        if (SAFE.contains(normalized)) {
            return ComponentSafety.SAFE;
        }
        if (FORBIDDEN.contains(normalized)) {
            return ComponentSafety.FORBIDDEN;
        }
        if (CONDITIONAL.contains(normalized)) {
            return ComponentSafety.CONDITIONAL;
        }
        return ComponentSafety.FORBIDDEN;
    }

    public static List<ResourceLocation> listForbiddenPresent(DataComponentPatch patch) {
        Objects.requireNonNull(patch, "patch");
        List<ResourceLocation> forbidden = new ArrayList<>();
        for (Map.Entry<DataComponentType<?>, Optional<?>> entry : patch.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(entry.getKey());
            if (id != null && classify(id) == ComponentSafety.FORBIDDEN) {
                forbidden.add(id);
            }
        }
        return List.copyOf(forbidden);
    }

    public static boolean isTransferable(
            ResourceLocation componentId,
            ComponentPolicyMode policy,
            boolean targetDamageable
    ) {
        return switch (classify(componentId)) {
            case SAFE -> true;
            case FORBIDDEN -> false;
            case CONDITIONAL -> isConditionalTransferable(componentId.getPath(), policy, targetDamageable);
        };
    }

    static boolean isConditionalTransferable(String path, ComponentPolicyMode policy, boolean targetDamageable) {
        String normalized = path.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "damage", "max_damage", "unbreakable" -> targetDamageable;
            case "custom_data" -> policy == ComponentPolicyMode.BEST_EFFORT;
            case "attribute_modifiers", "can_place_on", "can_break" -> true;
            default -> false;
        };
    }
}
