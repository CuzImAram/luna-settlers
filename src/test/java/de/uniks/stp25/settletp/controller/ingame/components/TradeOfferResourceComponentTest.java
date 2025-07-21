package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import java.util.EnumMap;
import java.util.Map;
import javafx.embed.swing.JFXPanel;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TradeOfferResourceComponentTest {

    @BeforeAll
    static void initJfx() {
        new JFXPanel();
    }

    private static TradeOfferResourceComponent prepareComponent(Resources res, int resourceCount,
        int playerHas) {
        TradeOfferResourceComponent comp = new TradeOfferResourceComponent();

        // minimal ActiveGameCache with current player
        ActiveGameCache cache = new ActiveGameCache();
        Map<Resources, Integer> resMap = new EnumMap<>(Resources.class);
        resMap.put(res, playerHas);
        Player player = new Player(
            "g",
            "u",
            "#fff",
            true,
            0,
            resMap,
            new EnumMap<>(BuildingEnum.class),
            0,
            0, false, false,
            Map.of(),
            null,
            0);
        cache.getCurrentPlayerProperty().set(player);

        // reflection injections
        try {
            java.lang.reflect.Field fCache = TradeOfferResourceComponent.class.getDeclaredField(
                "activeGameCache");
            fCache.setAccessible(true);
            fCache.set(comp, cache);

            java.lang.reflect.Field fResource = TradeOfferResourceComponent.class.getDeclaredField(
                "resource");
            fResource.setAccessible(true);
            fResource.set(comp, res);

            java.lang.reflect.Field fCount = TradeOfferResourceComponent.class.getDeclaredField(
                "resourceCount");
            fCount.setAccessible(true);
            fCount.setInt(comp, resourceCount);

            // GUI fields
            Button subtractBtn = new Button();
            java.lang.reflect.Field fSub = TradeOfferResourceComponent.class.getDeclaredField(
                "subtractButton");
            fSub.setAccessible(true);
            fSub.set(comp, subtractBtn);

            Label ratioLbl = new Label();
            java.lang.reflect.Field fRatio = TradeOfferResourceComponent.class.getDeclaredField(
                "ratioLabel");
            fRatio.setAccessible(true);
            fRatio.set(comp, ratioLbl);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return comp;
    }

    @Nested
    @DisplayName("updateSubtractButtonState")
    class SubtractButtonState {

        @Test
        @DisplayName("no current player disables subtract button")
        void disablesWhenNoPlayer() throws Exception {
            TradeOfferResourceComponent comp = new TradeOfferResourceComponent();
            Button subBtn = new Button();
            // inject button and empty cache without player
            ActiveGameCache cache = new ActiveGameCache();
            inject(comp, "subtractButton", subBtn);
            inject(comp, "activeGameCache", cache);

            invokePrivate(comp, "updateSubtractButtonState");
            assertTrue(subBtn.isDisable());
        }

        @Test
        @DisplayName("positive offer enables subtract button independent of stock")
        void positiveOfferEnables() throws Exception {
            TradeOfferResourceComponent comp = prepareComponent(Resources.GRAIN, 1, 0);
            invokePrivate(comp, "updateSubtractButtonState");
            Button btn = (Button) getField(comp, "subtractButton");
            assertFalse(btn.isDisable());
        }

        @Test
        @DisplayName("requesting more than available disables button")
        void tooManyRequestedDisables() throws Exception {
            // resourceCount = -3, playerHas = 2 => should disable
            TradeOfferResourceComponent comp = prepareComponent(Resources.WOOL, -3, 2);
            invokePrivate(comp, "updateSubtractButtonState");
            Button btn = (Button) getField(comp, "subtractButton");
            assertTrue(btn.isDisable());
        }

        @Test
        @DisplayName("requesting less than available enables button")
        void stillHasResourcesEnables() throws Exception {
            TradeOfferResourceComponent comp = prepareComponent(Resources.WOOL, -1, 5);
            invokePrivate(comp, "updateSubtractButtonState");
            assertFalse(((Button) getField(comp, "subtractButton")).isDisable());
        }
    }

    @Test
    @DisplayName("initRatioLabel sets visible text according to trade ratio")
    void initRatioLabelSetsText() throws Exception {
        TradeOfferResourceComponent comp = prepareComponent(Resources.BRICK, 0, 0);
        ActiveGameCache cache = (ActiveGameCache) getField(comp, "activeGameCache");
        cache.getTradeRatios().put(Resources.BRICK, 3);

        invokePrivate(comp, "initRatioLabel");
        Label label = (Label) getField(comp, "ratioLabel");
        assertEquals("3:1", label.getText());
        assertTrue(label.isVisible());

        // hide ratio
        inject(comp, "showRatio", Boolean.FALSE);
        invokePrivate(comp, "initRatioLabel");
        assertFalse(label.isVisible());
    }

    // reflection helpers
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

    private static void invokePrivate(Object target, String method) throws Exception {
        java.lang.reflect.Method m = target.getClass().getDeclaredMethod(method);
        m.setAccessible(true);
        m.invoke(target);
    }
}
