package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.services.*;
import java.util.*;
import java.util.Map;
import org.junit.jupiter.api.*;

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

        // Case 1: current player null → should not throw
        assertDoesNotThrow(bs::activateCityPreview);

        // Case 2: player present but 0 remaining cities → also silent
        Map<BuildingEnum, Integer> remaining = new EnumMap<>(BuildingEnum.class);
        remaining.put(BuildingEnum.CITY, 0);
        Player p = new Player(
            "g",
            "u",
            "#fff",
            true,
            0,
            Map.of(),
            remaining,
            0,
            0, false, false,
            Map.of(),
            null,
            0);
        cache.getCurrentPlayerProperty().set(p);

        assertDoesNotThrow(bs::activateCityPreview);
        // ensure flag still false
        assertFalse((Boolean) getCityPreviewActive(bs));
    }

    @Test
    @DisplayName("deactivateCityPreview does nothing when inactive")
    void deactivateCityPreviewWhenInactive() throws Exception {
        BoardService bs = new BoardService();
        // no exception, flag remains false
        assertDoesNotThrow(bs::deactivateCityPreview);
        assertFalse((Boolean) getCityPreviewActive(bs));
    }

    @Test
    @DisplayName("deactivateCityPreview resets flag when active")
    void deactivateCityPreviewResetsFlag() throws Exception {
        BoardService bs = new BoardService();
        inject(bs, "cityPreviewActive", true);
        assertDoesNotThrow(bs::deactivateCityPreview);
        assertFalse((Boolean) getCityPreviewActive(bs));
    }

    // Helpers for injection and reflection
    private static void inject(Object target, String field, Object value) throws Exception {
        var f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static Object getCityPreviewActive(Object target) throws Exception {
        var f = target.getClass().getDeclaredField("cityPreviewActive");
        f.setAccessible(true);
        return f.get(target);
    }
}
