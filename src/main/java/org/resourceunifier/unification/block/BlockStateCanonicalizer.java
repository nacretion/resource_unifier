package org.resourceunifier.unification.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.resourceunifier.unification.ReplacementMap;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Copies compatible block-state properties when rewriting foreign blocks to canonical targets.
 */
public final class BlockStateCanonicalizer {
    private BlockStateCanonicalizer() {
    }

    public static BlockState canonicalize(BlockState source, Block target) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(target, "target");
        Map<String, String> sourceValues = extractPropertyValues(source);
        Map<String, Property<?>> targetProperties = indexTargetProperties(target);
        Map<String, String> transferred = transferMatchingProperties(sourceValues, targetProperties);
        return applyPropertyValues(target.defaultBlockState(), targetProperties, transferred);
    }

    public static Optional<BlockState> canonicalize(BlockState source, ReplacementMap replacementMap) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(replacementMap, "replacementMap");
        Block sourceBlock = source.getBlock();
        Optional<Block> targetBlock = replacementMap.canonicalBlock(sourceBlock);
        if (targetBlock.isEmpty() || targetBlock.get() == sourceBlock) {
            return Optional.empty();
        }
        return Optional.of(canonicalize(source, targetBlock.get()));
    }

    static Map<String, String> transferMatchingProperties(
            Map<String, String> sourceValues,
            Map<String, Property<?>> targetProperties
    ) {
        Map<String, String> result = new HashMap<>();
        for (Map.Entry<String, String> entry : sourceValues.entrySet()) {
            String name = entry.getKey();
            Property<?> property = targetProperties.get(name);
            if (property == null) {
                continue;
            }
            if (isAllowedValue(property, entry.getValue())) {
                result.put(name, entry.getValue());
            }
        }
        return Map.copyOf(result);
    }

    private static Map<String, String> extractPropertyValues(BlockState state) {
        Map<String, String> values = new HashMap<>();
        for (Property<?> property : state.getProperties()) {
            values.put(property.getName(), stringifyValue(state, property));
        }
        return values;
    }

    private static Map<String, Property<?>> indexTargetProperties(Block target) {
        Map<String, Property<?>> properties = new HashMap<>();
        for (Property<?> property : target.getStateDefinition().getProperties()) {
            properties.put(property.getName(), property);
        }
        return properties;
    }

    private static BlockState applyPropertyValues(
            BlockState base,
            Map<String, Property<?>> targetProperties,
            Map<String, String> values
    ) {
        BlockState result = base;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            Property<?> property = targetProperties.get(entry.getKey());
            if (property != null) {
                result = setPropertyValue(result, property, entry.getValue());
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> BlockState setPropertyValue(
            BlockState state,
            Property<?> property,
            String valueName
    ) {
        OptionalValue<T> parsed = parsePropertyValue((Property<T>) property, valueName);
        if (parsed.present()) {
            return state.setValue((Property<T>) property, parsed.value());
        }
        return state;
    }

    private static <T extends Comparable<T>> boolean isAllowedValue(Property<T> property, String valueName) {
        return parsePropertyValue(property, valueName).present();
    }

    private static <T extends Comparable<T>> OptionalValue<T> parsePropertyValue(Property<T> property, String valueName) {
        for (T candidate : property.getPossibleValues()) {
            if (property.getName(candidate).equalsIgnoreCase(valueName)) {
                return OptionalValue.of(candidate);
            }
        }
        return OptionalValue.absent();
    }

    private static String stringifyValue(BlockState state, Property<?> property) {
        return stringifyTyped(state, property);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> String stringifyTyped(BlockState state, Property<?> property) {
        Property<T> typed = (Property<T>) property;
        return typed.getName(state.getValue(typed));
    }

    private record OptionalValue<T>(T value, boolean present) {
        static <T> OptionalValue<T> of(T value) {
            return new OptionalValue<>(value, true);
        }

        static <T> OptionalValue<T> absent() {
            return new OptionalValue<>(null, false);
        }
    }
}
