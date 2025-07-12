package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.services.RobberService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RobberServiceTest {

    @Test
    @DisplayName("initRobberToDesert selects desert or falls back to origin")
    void initRobberToDesertLogic() throws Exception {
        ActiveGameCache cache = new ActiveGameCache();
        RobberService rs = new RobberService();
        inject(rs, "activeGameCache", cache);

        // Case 1: desert present
        Tile desert = new Tile(2, -2, 0, TileType.DESERT, 0);
        cache.getTiles().setAll(List.of(desert));

        invokePrivate(rs, "initRobberToDesert");
        Point3D rob = cache.getLastRob();
        assertNotNull(rob);
        assertEquals(2, rob.x());
        assertEquals(-2, rob.y());
        assertEquals(0, rob.z());

        // Case 2: no desert present -> falls back to (0,0,0)
        cache.getTiles().clear();
        invokePrivate(rs, "initRobberToDesert");
        rob = cache.getLastRob();
        assertEquals(0, rob.x());
        assertEquals(0, rob.y());
        assertEquals(0, rob.z());
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static void invokePrivate(Object target, String method) throws Exception {
        java.lang.reflect.Method m = target.getClass().getDeclaredMethod(method);
        m.setAccessible(true);
        m.invoke(target);
    }
}

