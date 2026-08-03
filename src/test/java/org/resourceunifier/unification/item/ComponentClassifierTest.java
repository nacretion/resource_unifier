package org.resourceunifier.unification.item;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentClassifierTest {

    @Test
    void classifiesKnownSafeComponents() {
        assertEquals(ComponentSafety.SAFE, ComponentClassifier.classify(rl("minecraft:custom_name")));
        assertEquals(ComponentSafety.SAFE, ComponentClassifier.classify(rl("minecraft:lore")));
        assertEquals(ComponentSafety.SAFE, ComponentClassifier.classify(rl("minecraft:enchantments")));
        assertEquals(ComponentSafety.SAFE, ComponentClassifier.classify(rl("minecraft:dyed_color")));
    }

    @Test
    void classifiesKnownConditionalComponents() {
        assertEquals(ComponentSafety.CONDITIONAL, ComponentClassifier.classify(rl("minecraft:damage")));
        assertEquals(ComponentSafety.CONDITIONAL, ComponentClassifier.classify(rl("minecraft:custom_data")));
        assertEquals(ComponentSafety.CONDITIONAL, ComponentClassifier.classify(rl("minecraft:attribute_modifiers")));
    }

    @Test
    void classifiesKnownForbiddenComponents() {
        assertEquals(ComponentSafety.FORBIDDEN, ComponentClassifier.classify(rl("minecraft:container")));
        assertEquals(ComponentSafety.FORBIDDEN, ComponentClassifier.classify(rl("minecraft:bundle_contents")));
        assertEquals(ComponentSafety.FORBIDDEN, ComponentClassifier.classify(rl("minecraft:food")));
    }

    @Test
    void unknownComponentsAreForbidden() {
        assertEquals(ComponentSafety.FORBIDDEN, ComponentClassifier.classify(rl("minecraft:unknown_component")));
    }

    @Test
    void transferRulesRespectPolicyAndDamageability() {
        ResourceLocation damage = rl("minecraft:damage");
        ResourceLocation customData = rl("minecraft:custom_data");
        ResourceLocation lore = rl("minecraft:lore");

        assertTrue(ComponentClassifier.isTransferable(lore, ComponentPolicyMode.STRICT, false));
        assertFalse(ComponentClassifier.isTransferable(damage, ComponentPolicyMode.STRICT, false));
        assertTrue(ComponentClassifier.isTransferable(damage, ComponentPolicyMode.STRICT, true));
        assertFalse(ComponentClassifier.isTransferable(customData, ComponentPolicyMode.STRICT, true));
        assertTrue(ComponentClassifier.isTransferable(customData, ComponentPolicyMode.BEST_EFFORT, false));
    }

    private static ResourceLocation rl(String id) {
        return ResourceLocation.parse(id);
    }
}
