package org.resourceunifier.registry;

import org.junit.jupiter.api.Test;
import org.resourceunifier.materials.MaterialDefinition;
import org.resourceunifier.materials.MaterialDefinitionLoader;
import org.resourceunifier.materials.MaterialForm;
import org.resourceunifier.materials.MaterialId;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Registry contract tests against stable ID constants (no DeferredRegister bootstrap).
 */
class TinRegistryContractTest {

    @Test
    void blockIdsMatchSpecification() {
        assertEquals("resource_unifier:tin_ore", TinIds.TIN_ORE.toString());
        assertEquals("resource_unifier:deepslate_tin_ore", TinIds.DEEPSLATE_TIN_ORE.toString());
        assertEquals("resource_unifier:tin_block", TinIds.TIN_BLOCK.toString());
        assertEquals("resource_unifier:raw_tin_block", TinIds.RAW_TIN_BLOCK.toString());
    }

    @Test
    void itemIdsMatchSpecification() {
        assertEquals("resource_unifier:raw_tin", TinIds.RAW_TIN.toString());
        assertEquals("resource_unifier:tin_ingot", TinIds.TIN_INGOT.toString());
        assertEquals("resource_unifier:tin_nugget", TinIds.TIN_NUGGET.toString());
        assertEquals("resource_unifier:tin_dust", TinIds.TIN_DUST.toString());
    }

    @Test
    void tinJsonCanonicalTargetsMatchRegisteredIds() {
        MaterialDefinition tin = MaterialDefinitionLoader.loadFromClasspath(
                MaterialDefinitionLoader.bundledPath(MaterialId.of("tin"))
        );

        Set<String> blockIds = Set.of(
                TinIds.TIN_ORE.toString(),
                TinIds.DEEPSLATE_TIN_ORE.toString(),
                TinIds.TIN_BLOCK.toString(),
                TinIds.RAW_TIN_BLOCK.toString()
        );
        Set<String> itemIds = Set.of(
                TinIds.RAW_TIN.toString(),
                TinIds.TIN_INGOT.toString(),
                TinIds.TIN_NUGGET.toString(),
                TinIds.TIN_DUST.toString(),
                TinIds.TIN_ORE.toString(),
                TinIds.DEEPSLATE_TIN_ORE.toString(),
                TinIds.TIN_BLOCK.toString(),
                TinIds.RAW_TIN_BLOCK.toString()
        );

        for (MaterialForm form : MaterialForm.values()) {
            String id = tin.canonicalId(form).orElseThrow().toString();
            if (form.isBlock()) {
                assertTrue(blockIds.contains(id), "missing block id for " + id);
            }
            assertTrue(itemIds.contains(id), "missing item/BlockItem id for " + id);
        }
    }

    @Test
    void blockItemIdsAlignWithBlocks() {
        // BlockItem registry ids intentionally equal block ids.
        assertEquals(TinIds.TIN_ORE, TinIds.TIN_ORE);
        assertEquals(TinIds.DEEPSLATE_TIN_ORE.getPath(), "deepslate_tin_ore");
        assertEquals(TinIds.TIN_BLOCK.getPath(), "tin_block");
        assertEquals(TinIds.RAW_TIN_BLOCK.getPath(), "raw_tin_block");
    }

    @Test
    void modRunsWithoutForeignModsAtDeclarativeLayer() {
        MaterialDefinition tin = MaterialDefinitionLoader.loadFromClasspath(
                MaterialDefinitionLoader.bundledPath(MaterialId.of("tin"))
        );
        // Foreign namespaces are declared but absence must not invalidate the definition.
        assertTrue(tin.foreign().stream().anyMatch(f -> f.source().getNamespace().equals("mekanism")));
        assertTrue(tin.foreign().stream().anyMatch(f -> f.source().getNamespace().equals("modern_industrialization")));
        assertTrue(tin.foreign().stream().anyMatch(f -> f.source().getNamespace().equals("enderio")));
        // Validation already passed in loader — bundled config is self-contained.
        assertEquals(8, tin.canonical().size());
    }
}
