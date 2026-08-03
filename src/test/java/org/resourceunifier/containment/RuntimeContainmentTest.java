package org.resourceunifier.containment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class RuntimeContainmentTest {
    @Test
    void notReenteringByDefault() {
        assertFalse(RuntimeContainment.isReentering());
    }
}
