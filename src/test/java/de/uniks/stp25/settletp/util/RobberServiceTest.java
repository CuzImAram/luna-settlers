package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.services.*;
import java.util.*;
import org.junit.jupiter.api.*;

class RobberServiceTest {

    @Disabled
    @Test
    @DisplayName("initRobberToDesert selects desert or falls back to origin")
    void initRobberToDesertLogic() throws Exception {
        ActiveGameCache cache = new ActiveGameCache();
        RobberService rs = new RobberService();
        inject(rs, cache);

        // Case 1: desert present
        Tile desert = new Tile(2, -2, 0, TileType.DESERT, 0);
        cache.getTiles().setAll(List.of(desert));

        invokePrivate(rs);
        Point3D rob = cache.getLastRob();
        assertNotNull(rob);
        assertEquals(2, rob.x());
        assertEquals(-2, rob.y());
        assertEquals(0, rob.z());

        // Case 2: no desert present -> falls back to (0,0,0)
        cache.getTiles().clear();
        invokePrivate(rs);
        rob = cache.getLastRob();
        assertEquals(0, rob.x());
        assertEquals(0, rob.y());
        assertEquals(0, rob.z());
    }

    private static void inject(Object target, Object value) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField("activeGameCache");
        f.setAccessible(true);
        f.set(target, value);
    }

    private static void invokePrivate(Object target) throws Exception {
        java.lang.reflect.Method m = target.getClass().getDeclaredMethod("initRobberToDesert");
        m.setAccessible(true);
        m.invoke(target);
    }
}

