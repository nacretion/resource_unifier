package org.resourceunifier.unification;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.resourceunifier.ResourceUnifierMod;
import org.resourceunifier.materials.ForeignResourceMapping;
import org.resourceunifier.materials.MaterialDefinition;
import org.resourceunifier.materials.MaterialId;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Immutable replacement map. Declarative ID maps are always present;
 * runtime Item/Block maps are filled after registries freeze.
 */
public final class ReplacementMap {
    private final Map<ResourceLocation, ResourceLocation> itemIds;
    private final Map<ResourceLocation, ResourceLocation> blockIds;
    private final Set<ResourceLocation> canonicalIds;
    private final Set<ResourceLocation> foreignIds;
    private final Map<Item, Item> items;
    private final Map<Block, Block> blocks;
    private final List<MissingForeignEntry> missingForeign;
    private final Map<MaterialId, Integer> mappingVersions;

    private ReplacementMap(
            Map<ResourceLocation, ResourceLocation> itemIds,
            Map<ResourceLocation, ResourceLocation> blockIds,
            Set<ResourceLocation> canonicalIds,
            Set<ResourceLocation> foreignIds,
            Map<Item, Item> items,
            Map<Block, Block> blocks,
            List<MissingForeignEntry> missingForeign,
            Map<MaterialId, Integer> mappingVersions
    ) {
        this.itemIds = Map.copyOf(itemIds);
        this.blockIds = Map.copyOf(blockIds);
        this.canonicalIds = Set.copyOf(canonicalIds);
        this.foreignIds = Set.copyOf(foreignIds);
        this.items = items.isEmpty() ? Map.of() : Map.copyOf(items);
        this.blocks = blocks.isEmpty() ? Map.of() : Map.copyOf(blocks);
        this.missingForeign = List.copyOf(missingForeign);
        this.mappingVersions = Map.copyOf(mappingVersions);
    }

    public static ReplacementMap buildDeclarative(List<MaterialDefinition> definitions) {
        Map<ResourceLocation, ResourceLocation> itemIds = new LinkedHashMap<>();
        Map<ResourceLocation, ResourceLocation> blockIds = new LinkedHashMap<>();
        Set<ResourceLocation> canonicalIds = new LinkedHashSet<>();
        Set<ResourceLocation> foreignIds = new LinkedHashSet<>();
        Map<MaterialId, Integer> mappingVersions = new LinkedHashMap<>();

        for (MaterialDefinition definition : definitions) {
            if (!definition.enabled()) {
                continue;
            }
            mappingVersions.put(definition.id(), definition.mappingVersion());
            definition.canonical().values().forEach(c -> canonicalIds.add(c.id()));

            for (ForeignResourceMapping mapping : definition.foreign()) {
                foreignIds.add(mapping.source());
                if (mapping.kind() == ForeignResourceMapping.Kind.BLOCK) {
                    putUnique(blockIds, mapping.source(), mapping.target(), "block");
                    // Explicit BlockItem mapping: same registry id for block and its item.
                    putUnique(itemIds, mapping.source(), mapping.target(), "item(BlockItem)");
                } else {
                    putUnique(itemIds, mapping.source(), mapping.target(), "item");
                }
            }
        }

        return new ReplacementMap(
                itemIds,
                blockIds,
                canonicalIds,
                foreignIds,
                Map.of(),
                Map.of(),
                List.of(),
                mappingVersions
        );
    }

    public ReplacementMap resolveRuntime(RegistryLookup lookup) {
        Objects.requireNonNull(lookup, "lookup");
        Map<Item, Item> resolvedItems = new HashMap<>();
        Map<Block, Block> resolvedBlocks = new HashMap<>();
        List<MissingForeignEntry> missing = new java.util.ArrayList<>();

        for (Map.Entry<ResourceLocation, ResourceLocation> entry : blockIds.entrySet()) {
            Optional<Block> source = lookup.getBlock(entry.getKey());
            Optional<Block> target = lookup.getBlock(entry.getValue());
            if (target.isEmpty()) {
                throw new IllegalStateException("Canonical block missing from registry: " + entry.getValue());
            }
            if (source.isEmpty()) {
                missing.add(new MissingForeignEntry(entry.getKey(), entry.getValue(), MissingForeignEntry.Kind.BLOCK));
                continue;
            }
            resolvedBlocks.put(source.get(), target.get());
        }

        for (Map.Entry<ResourceLocation, ResourceLocation> entry : itemIds.entrySet()) {
            Optional<Item> source = lookup.getItem(entry.getKey());
            Optional<Item> target = lookup.getItem(entry.getValue());
            if (target.isEmpty()) {
                throw new IllegalStateException("Canonical item missing from registry: " + entry.getValue());
            }
            if (source.isEmpty()) {
                missing.add(new MissingForeignEntry(entry.getKey(), entry.getValue(), MissingForeignEntry.Kind.ITEM));
                continue;
            }
            resolvedItems.put(source.get(), target.get());
        }

        // Verify BlockItem consistency for every resolved block mapping.
        for (Map.Entry<Block, Block> entry : resolvedBlocks.entrySet()) {
            Item sourceItem = entry.getKey().asItem();
            Item targetItem = entry.getValue().asItem();
            Item mapped = resolvedItems.get(sourceItem);
            if (mapped == null) {
                throw new IllegalStateException(
                        "Block mapping without BlockItem mapping: " + lookup
                );
            }
            if (mapped != targetItem) {
                throw new IllegalStateException(
                        "BlockItem mapping mismatch for block " + entry.getKey() + ": expected "
                                + targetItem + " but map has " + mapped
                );
            }
        }

        return new ReplacementMap(
                itemIds,
                blockIds,
                canonicalIds,
                foreignIds,
                resolvedItems,
                resolvedBlocks,
                missing,
                mappingVersions
        );
    }

    private static void putUnique(
            Map<ResourceLocation, ResourceLocation> map,
            ResourceLocation source,
            ResourceLocation target,
            String label
    ) {
        ResourceLocation previous = map.put(source, target);
        if (previous != null && !previous.equals(target)) {
            throw new IllegalStateException(
                    "Conflicting " + label + " mapping for " + source + ": " + previous + " vs " + target
            );
        }
    }

    public Optional<ResourceLocation> canonicalItemId(ResourceLocation source) {
        return Optional.ofNullable(itemIds.get(source));
    }

    public Optional<ResourceLocation> canonicalBlockId(ResourceLocation source) {
        return Optional.ofNullable(blockIds.get(source));
    }

    public Optional<Item> canonicalItem(Item source) {
        return Optional.ofNullable(items.get(source));
    }

    public Optional<Block> canonicalBlock(Block source) {
        return Optional.ofNullable(blocks.get(source));
    }

    public boolean isCanonical(ResourceLocation id) {
        return canonicalIds.contains(id);
    }

    public boolean isForeign(ResourceLocation id) {
        return foreignIds.contains(id);
    }

    public boolean isCanonicalNamespace(ResourceLocation id) {
        return ResourceUnifierMod.MOD_ID.equals(id.getNamespace()) && canonicalIds.contains(id);
    }

    public Map<ResourceLocation, ResourceLocation> itemIdMappings() {
        return itemIds;
    }

    public Map<ResourceLocation, ResourceLocation> blockIdMappings() {
        return blockIds;
    }

    public Set<ResourceLocation> canonicalIds() {
        return canonicalIds;
    }

    public Set<ResourceLocation> foreignIds() {
        return foreignIds;
    }

    public List<MissingForeignEntry> missingForeign() {
        return missingForeign;
    }

    public Map<MaterialId, Integer> mappingVersions() {
        return mappingVersions;
    }

    public String mappingHash() {
        return MappingHash.compute(this);
    }

    public int itemMappingCount() {
        return itemIds.size();
    }

    public int blockMappingCount() {
        return blockIds.size();
    }

    public int resolvedItemCount() {
        return items.size();
    }

    public int resolvedBlockCount() {
        return blocks.size();
    }

    public record MissingForeignEntry(ResourceLocation source, ResourceLocation target, Kind kind) {
        public enum Kind { ITEM, BLOCK }
    }
}
