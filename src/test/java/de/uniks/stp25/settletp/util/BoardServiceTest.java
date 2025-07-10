package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BoardServiceTest {

    @Test
    @DisplayName("activateCityPreview throws when already active")
    void activateCityPreviewAlreadyActive() throws Exception {
        BoardService bs = new BoardService();
        inject(bs, "cityPreviewActive", true);
        assertThrows(IllegalStateException.class, bs::activateCityPreview);
    }

    @Test
    @DisplayName("activateCityPreview returns silently when no current player or no remaining cities")
    void activateCityPreviewEarlyReturn() throws Exception {
        BoardService bs = new BoardService();
        ActiveGameCache cache = new ActiveGameCache();
        inject(bs, "activeGameCache", cache);

        // Case 1: current player null -> should not throw
        assertDoesNotThrow(bs::activateCityPreview);

        // Case 2: player present but 0 remaining cities -> also silent
        Map<BuildingEnum, Integer> remaining = new EnumMap<>(BuildingEnum.class);
        remaining.put(BuildingEnum.CITY, 0);
        Player p = new Player("g","u","#fff",true,0,Map.of(),remaining,0,0,null);
        cache.getCurrentPlayerProperty().set(p);

        assertDoesNotThrow(bs::activateCityPreview);
        // ensure flag still false
        assertFalse((Boolean) getField(bs, "cityPreviewActive"));
    }

    private static void inject(Object target, String field, Object value) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static Object getField(Object target, String field) throws Exception {
        java.lang.reflect.Field f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        return f.get(target);
    }
}

