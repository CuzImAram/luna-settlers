package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class EventUtilTest {

    @Test
    void testKeyValuePairsAreStored() {
        EventUtil util = new EventUtil("myType", "a", 1, "b", "two");

        Map<String, Object> map = util.getEvent();
        assertEquals("myType", map.get("type"));
        assertEquals(1, map.get("a"));
        assertEquals("two", map.get("b"));

        // uneven length array – last key without value should be ignored
        EventUtil util2 = new EventUtil("t", "x");
        assertFalse(util2.getEvent().containsKey("x"));
    }
}

