package org.resourceunifier.unification.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Outcome/policy contracts that do not require Minecraft bootstrap / ItemStack.
 */
class CanonicalizationOutcomeTest {

    @Test
    void outcomesCoverRequiredStates() {
        assertEquals(6, CanonicalizationOutcome.values().length);
        assertTrue(CanonicalizationOutcome.REPLACED.name().contains("REPLACED"));
        assertTrue(CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT.name().contains("UNSAFE"));
    }

    @Test
    void policyModesParseFromConfig() {
        assertEquals(ComponentPolicyMode.STRICT, ComponentPolicyMode.fromConfig("STRICT"));
        assertEquals(ComponentPolicyMode.BEST_EFFORT, ComponentPolicyMode.fromConfig("best_effort"));
        assertEquals(ComponentPolicyMode.STRICT, ComponentPolicyMode.fromConfig("unknown"));
    }

    @Test
    void safetyEnumPresent() {
        assertEquals(ComponentSafety.SAFE, ComponentSafety.SAFE);
        assertFalse(ComponentSafety.FORBIDDEN.equals(ComponentSafety.SAFE));
    }
}
