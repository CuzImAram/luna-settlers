package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import java.util.EnumMap;
import java.util.Map;
import javafx.embed.swing.JFXPanel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ActiveGameService#evaluateBankTradeValid(Map)}.
 */
class ActiveGameServiceTest {

    private static ActiveGameService service;

    @BeforeAll
    static void setUp() {
        // ensure JavaFX runtime is initialized for classes that might touch it indirectly
        new JFXPanel();

        service = new ActiveGameService();
        // inject minimal cache with configurable trade ratios
        ActiveGameCache cache = new ActiveGameCache();
        // Default Catan ratio is 4:1 for every resource unless specified otherwise
        Map<Resources, Integer> ratios = cache.getTradeRatios();
        for (Resources r : Resources.values()) {
            ratios.put(r, 4);
        }
        // Wire the cache into the service using reflection because we cannot modify source code
        try {
            java.lang.reflect.Field field = ActiveGameService.class.getDeclaredField("activeGameCache");
            field.setAccessible(true);
            field.set(service, cache);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Nested
    @DisplayName("evaluateBankTradeValid – positive cases")
    class PositiveCases {

        @Test
        @DisplayName("exact negative ratio and one positive resource => valid trade")
        void validTradeWithDefaultRatio() {
            Map<Resources, Integer> offer = new EnumMap<>(Resources.class);
            offer.put(Resources.GRAIN, -4); // give 4 grain
            offer.put(Resources.WOOL, 1);  // receive 1 wool

            assertTrue(service.evaluateBankTradeValid(offer));
        }

        @Test
        @DisplayName("custom harbor ratio 2:1 is respected")
        void validTradeWithHarborRatio() {
            // change grain ratio to 2:1
            ActiveGameCache cache = getCache();
            cache.getTradeRatios().put(Resources.LUMBER, 2);

            Map<Resources, Integer> offer = new EnumMap<>(Resources.class);
            offer.put(Resources.LUMBER, -2); // give 2 lumber (2:1 harbor)
            offer.put(Resources.BRICK, 1);   // receive 1 brick

            assertTrue(service.evaluateBankTradeValid(offer));
        }
    }

    @Nested
    @DisplayName("evaluateBankTradeValid – negative cases")
    class NegativeCases {

        @Test
        @DisplayName("no negative resources -> invalid")
        void noNegativeResource() {
            Map<Resources, Integer> offer = Map.of(Resources.ORE, 1);
            assertFalse(service.evaluateBankTradeValid(offer));
        }

        @Test
        @DisplayName("more than one negative resource -> invalid")
        void multipleNegativeResources() {
            Map<Resources, Integer> offer = new EnumMap<>(Resources.class);
            offer.put(Resources.GRAIN, -4);
            offer.put(Resources.WOOL, -4);
            offer.put(Resources.BRICK, 1);
            assertFalse(service.evaluateBankTradeValid(offer));
        }

        @Test
        @DisplayName("wrong negative amount (does not match ratio) -> invalid")
        void wrongNegativeAmount() {
            Map<Resources, Integer> offer = new EnumMap<>(Resources.class);
            offer.put(Resources.GRAIN, -3); // should be -4
            offer.put(Resources.BRICK, 1);
            assertFalse(service.evaluateBankTradeValid(offer));
        }

        @Test
        @DisplayName("more than one positive resource -> invalid")
        void multiplePositiveResources() {
            Map<Resources, Integer> offer = new EnumMap<>(Resources.class);
            offer.put(Resources.GRAIN, -4);
            offer.put(Resources.WOOL, 1);
            offer.put(Resources.BRICK, 1);
            assertFalse(service.evaluateBankTradeValid(offer));
        }
    }

    /* helper to retrieve the injected cache */
    private static ActiveGameCache getCache() {
        try {
            java.lang.reflect.Field field = ActiveGameService.class.getDeclaredField("activeGameCache");
            field.setAccessible(true);
            return (ActiveGameCache) field.get(service);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

