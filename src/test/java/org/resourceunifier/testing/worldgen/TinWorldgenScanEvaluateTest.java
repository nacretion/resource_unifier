package org.resourceunifier.testing.worldgen;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TinWorldgenScanEvaluateTest {
    @Test
    void passWhenCanonicalPresentAndForeignAbsent() {
        Map<String, Long> counts = base();
        counts.put("resource_unifier:tin_ore", 10L);
        counts.put("resource_unifier:deepslate_tin_ore", 8L);
        assertEquals("PASS", TinWorldgenScanRunner.evaluate(counts));
    }

    @Test
    void failWhenCanonicalMissing() {
        Map<String, Long> counts = base();
        counts.put("resource_unifier:tin_ore", 5L);
        assertEquals("FAIL_NO_CANONICAL_TIN", TinWorldgenScanRunner.evaluate(counts));
    }

    @Test
    void failWhenForeignPresent() {
        Map<String, Long> counts = base();
        counts.put("resource_unifier:tin_ore", 5L);
        counts.put("resource_unifier:deepslate_tin_ore", 5L);
        counts.put("mekanism:tin_ore", 1L);
        assertEquals("FAIL_FOREIGN_TIN_PRESENT", TinWorldgenScanRunner.evaluate(counts));
    }

    private static Map<String, Long> base() {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("resource_unifier:tin_ore", 0L);
        counts.put("resource_unifier:deepslate_tin_ore", 0L);
        counts.put("mekanism:tin_ore", 0L);
        counts.put("mekanism:deepslate_tin_ore", 0L);
        counts.put("modern_industrialization:tin_ore", 0L);
        counts.put("modern_industrialization:deepslate_tin_ore", 0L);
        return counts;
    }
}
