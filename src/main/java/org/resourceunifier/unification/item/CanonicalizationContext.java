package org.resourceunifier.unification.item;

import java.util.Objects;

/**
 * Per-inventory canonicalization options.
 */
public record CanonicalizationContext(
        ComponentPolicyMode policy,
        boolean dryRun,
        boolean applyWrites
) {
    public CanonicalizationContext {
        Objects.requireNonNull(policy, "policy");
    }

    public static CanonicalizationContext defaults(ComponentPolicyMode policy) {
        return new CanonicalizationContext(policy, false, true);
    }

    public static CanonicalizationContext of(ComponentPolicyMode policy, boolean dryRun) {
        return new CanonicalizationContext(policy, dryRun, !dryRun);
    }
}
