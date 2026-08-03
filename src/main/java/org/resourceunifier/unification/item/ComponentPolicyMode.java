package org.resourceunifier.unification.item;

public enum ComponentPolicyMode {
    STRICT,
    BEST_EFFORT;

    public static ComponentPolicyMode fromConfig(String value) {
        if (value == null) {
            return STRICT;
        }
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return STRICT;
        }
    }
}
