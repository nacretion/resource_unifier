package org.resourceunifier.unification.item;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.resourceunifier.unification.item.CanonicalizationOutcome;
import org.resourceunifier.unification.item.DefaultItemCanonicalizer;
import org.resourceunifier.unification.item.DefaultItemCanonicalizer.OutcomeDecision;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultItemCanonicalizerTest {

    @Test
    void decideOutcomeForCanonicalWithoutMapping() {
        ResourceLocation canonical = rl("resource_unifier:tin_ingot");
        OutcomeDecision decision = DefaultItemCanonicalizer.decideOutcome(
                canonical,
                Set.of(),
                ComponentPolicyMode.STRICT,
                false,
                null,
                false,
                true
        );
        assertEquals(CanonicalizationOutcome.UNCHANGED_CANONICAL, decision.outcome());
    }

    @Test
    void decideOutcomeForUnmappedForeign() {
        ResourceLocation foreign = rl("some_mod:unknown");
        OutcomeDecision decision = DefaultItemCanonicalizer.decideOutcome(
                foreign,
                Set.of(),
                ComponentPolicyMode.STRICT,
                false,
                null,
                false,
                false
        );
        assertEquals(CanonicalizationOutcome.UNCHANGED_UNMAPPED, decision.outcome());
    }

    @Test
    void decideOutcomeReplacesWhenSafe() {
        ResourceLocation source = rl("mekanism:ingot_tin");
        ResourceLocation target = rl("resource_unifier:tin_ingot");
        OutcomeDecision decision = DefaultItemCanonicalizer.decideOutcome(
                source,
                Set.of(rl("minecraft:lore"), rl("minecraft:custom_name")),
                ComponentPolicyMode.STRICT,
                true,
                target,
                false,
                false
        );
        assertEquals(CanonicalizationOutcome.REPLACED, decision.outcome());
    }

    @Test
    void decideOutcomeSkipsForbiddenComponents() {
        ResourceLocation source = rl("mekanism:ingot_tin");
        ResourceLocation target = rl("resource_unifier:tin_ingot");
        OutcomeDecision decision = DefaultItemCanonicalizer.decideOutcome(
                source,
                Set.of(rl("minecraft:container")),
                ComponentPolicyMode.STRICT,
                true,
                target,
                true,
                false
        );
        assertEquals(CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT, decision.outcome());
        assertTrue(decision.skipReason().contains("container"));
    }

    @Test
    void decideOutcomeSkipsDamageWhenTargetNotDamageable() {
        ResourceLocation source = rl("mekanism:ingot_tin");
        ResourceLocation target = rl("resource_unifier:tin_ingot");
        OutcomeDecision decision = DefaultItemCanonicalizer.decideOutcome(
                source,
                Set.of(rl("minecraft:damage")),
                ComponentPolicyMode.STRICT,
                true,
                target,
                false,
                false
        );
        assertEquals(CanonicalizationOutcome.SKIPPED_UNSAFE_COMPONENT, decision.outcome());
    }

    @Test
    void decideOutcomeAllowsCustomDataInBestEffort() {
        ResourceLocation source = rl("mekanism:ingot_tin");
        ResourceLocation target = rl("resource_unifier:tin_ingot");
        OutcomeDecision decision = DefaultItemCanonicalizer.decideOutcome(
                source,
                Set.of(rl("minecraft:custom_data")),
                ComponentPolicyMode.BEST_EFFORT,
                true,
                target,
                false,
                false
        );
        assertEquals(CanonicalizationOutcome.REPLACED, decision.outcome());
        assertFalse(decision.warnings().isEmpty());
    }

    private static ResourceLocation rl(String id) {
        return ResourceLocation.parse(id);
    }
}
