package de.uniks.stp25.settletp.model.enums;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ResourcesTest {

    @Test
    void fromJsonIsCaseInsensitiveAndHandlesUnknown() {
        assertEquals(Resources.GRAIN, Resources.fromJson("GrAiN"));
        assertEquals(Resources.UNKNOWN, Resources.fromJson("notAResource"));
        assertEquals(Resources.UNKNOWN, Resources.fromJson(null));
    }

    @Test
    void invertNegatesValuesAndHandlesNull() {
        Map<Resources, Integer> original = Map.of(Resources.WOOL, 3, Resources.BRICK, -2);
        Map<Resources, Integer> inverted = Resources.invert(original);
        assertEquals(-3, inverted.get(Resources.WOOL));
        assertEquals(2, inverted.get(Resources.BRICK));

        // Null map should return empty map
        assertTrue(Resources.invert(null).isEmpty());
    }
}

