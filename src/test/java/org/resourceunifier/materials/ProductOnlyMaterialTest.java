package org.resourceunifier.materials;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductOnlyMaterialTest {
    @Test
    void aluminumProductOnlyValidates() {
        MaterialDefinition definition = assertDoesNotThrow(() ->
                MaterialDefinitionLoader.loadFromClasspath(
                        MaterialDefinitionLoader.bundledPath(MaterialId.of("aluminum"))
                )
        );
        assertFalse(definition.canonical().containsKey(MaterialForm.ORE));
        assertTrue(definition.canonical().containsKey(MaterialForm.INGOT));
    }

    @Test
    void steelAlloyValidates() {
        assertDoesNotThrow(() ->
                MaterialDefinitionLoader.loadFromClasspath(
                        MaterialDefinitionLoader.bundledPath(MaterialId.of("steel"))
                )
        );
    }
}
