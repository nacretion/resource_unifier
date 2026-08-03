package org.resourceunifier.unification.block;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockStateCanonicalizerTest {

    private static final BooleanProperty POWERED = BooleanProperty.create("powered");
    private static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 15);

    @Test
    void transferMatchingPropertiesCopiesCompatibleValues() {
        Map<String, String> source = Map.of(
                "powered", "true",
                "level", "7",
                "unknown", "x"
        );
        Map<String, net.minecraft.world.level.block.state.properties.Property<?>> target = Map.of(
                "powered", POWERED,
                "level", LEVEL
        );

        Map<String, String> transferred = BlockStateCanonicalizer.transferMatchingProperties(source, target);

        assertEquals("true", transferred.get("powered"));
        assertEquals("7", transferred.get("level"));
        assertTrue(transferred.containsKey("powered"));
        assertEquals(2, transferred.size());
    }

    @Test
    void transferIgnoresInvalidValues() {
        Map<String, String> source = Map.of(
                "level", "99"
        );
        Map<String, net.minecraft.world.level.block.state.properties.Property<?>> target = Map.of(
                "level", LEVEL
        );

        Map<String, String> transferred = BlockStateCanonicalizer.transferMatchingProperties(source, target);

        assertTrue(transferred.isEmpty());
    }
}
