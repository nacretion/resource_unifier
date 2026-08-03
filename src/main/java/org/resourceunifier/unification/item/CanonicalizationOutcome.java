package org.resourceunifier.unification.item;

/**
 * Result category for a single {@link net.minecraft.world.item.ItemStack} canonicalization attempt.
 */
public enum CanonicalizationOutcome {
    UNCHANGED_CANONICAL,
    UNCHANGED_UNMAPPED,
    REPLACED,
    SKIPPED_MISSING_TARGET,
    SKIPPED_UNSAFE_COMPONENT,
    ERROR
}
