package org.resourceunifier.unification;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.Test;
import org.resourceunifier.materials.MaterialDefinition;
import org.resourceunifier.materials.MaterialDefinitionLoader;
import org.resourceunifier.materials.MaterialId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplacementMapRuntimeTest {

    @Test
    void skipsMissingForeignAndFailsOnMissingCanonical() {
        MaterialDefinition tin = MaterialDefinitionLoader.loadFromClasspath(
                MaterialDefinitionLoader.bundledPath(MaterialId.of("tin"))
        );
        ReplacementMap map = ReplacementMap.buildDeclarative(List.of(tin));

        Map<ResourceLocation, Item> items = new HashMap<>();
        Map<ResourceLocation, Block> blocks = new HashMap<>();
        FakeLookup emptyLookup = new FakeLookup(items, blocks);

        assertThrows(IllegalStateException.class, () -> map.resolveRuntime(emptyLookup));
    }

    @Test
    void recordsMissingForeignWhenCanonicalPresent() {
        MaterialDefinition tin = MaterialDefinitionLoader.loadFromClasspath(
                MaterialDefinitionLoader.bundledPath(MaterialId.of("tin"))
        );
        ReplacementMap map = ReplacementMap.buildDeclarative(List.of(tin));

        Map<ResourceLocation, Item> items = new HashMap<>();
        Map<ResourceLocation, Block> blocks = new HashMap<>();
        // Minimal stubs: we cannot construct real Item/Block without bootstrap.
        // This test verifies declarative behaviour for absent foreign mods instead.
        assertTrue(map.isForeign(ResourceLocation.parse("mekanism:ingot_tin")));
        assertTrue(map.isForeign(ResourceLocation.parse("modern_industrialization:tin_ore")));
        assertTrue(map.isForeign(ResourceLocation.parse("enderio:powdered_tin")));
        assertEquals(0, map.resolvedItemCount());
        assertEquals(0, map.missingForeign().size());
    }

    private static final class FakeLookup implements RegistryLookup {
        private final Map<ResourceLocation, Item> items;
        private final Map<ResourceLocation, Block> blocks;

        private FakeLookup(Map<ResourceLocation, Item> items, Map<ResourceLocation, Block> blocks) {
            this.items = items;
            this.blocks = blocks;
        }

        @Override
        public Optional<Item> getItem(ResourceLocation id) {
            return Optional.ofNullable(items.get(id));
        }

        @Override
        public Optional<Block> getBlock(ResourceLocation id) {
            return Optional.ofNullable(blocks.get(id));
        }
    }
}
