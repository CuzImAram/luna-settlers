package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.model.enums.Resources;
import java.util.List;
import javafx.embed.swing.JFXPanel;
import javafx.scene.control.Button;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Focused unit tests for the purely algorithmic parts of {@link TradeOfferComponent}. UI rendering
 * or dependency-heavy behaviour is intentionally left out – we only validate the logic that
 * decides whether the “trade with players” button should be enabled.
 */
class TradeOfferComponentTest {

    private static class DummyResourceComponent extends TradeOfferResourceComponent {
        private final Resources res;
        private final int count;

        DummyResourceComponent(Resources res, int count) {
            this.res = res;
            this.count = count;
        }

        @Override
        public Resources getResource() {
            return res;
        }

        @Override
        public int getResourceCount() {
            return count;
        }
    }

    @BeforeAll
    static void initJfx() {
        new JFXPanel();
    }

    private static TradeOfferComponent freshComponent(List<TradeOfferResourceComponent> resourceComponents) {
        TradeOfferComponent comp = new TradeOfferComponent();
        // attach a dummy button – its disable flag is what we assert later
        Button playersBtn = new Button();
        try {
            java.lang.reflect.Field btnField = TradeOfferComponent.class.getDeclaredField("tradePlayersButton");
            btnField.setAccessible(true);
            btnField.set(comp, playersBtn);

            // access the private final list and populate it with our dummy components
            java.lang.reflect.Field listField = TradeOfferComponent.class.getDeclaredField("tradeOfferResourceComponents");
            listField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<TradeOfferResourceComponent> list = (List<TradeOfferResourceComponent>) listField.get(comp);
            list.clear();
            list.addAll(resourceComponents);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return comp;
    }

    @Test
    @DisplayName("empty offer disables player trade button")
    void emptyOfferDisablesButton() {
        TradeOfferComponent comp = freshComponent(List.of(
            new DummyResourceComponent(Resources.GRAIN, 0),
            new DummyResourceComponent(Resources.WOOL, 0)
        ));
        comp.updatePlayersButtonState();

        Button btn = getPlayersButton(comp);
        assertTrue(btn.isDisable());
    }

    @Test
    @DisplayName("purely negative (gift) disables button")
    void purelyNegativeDisablesButton() {
        TradeOfferComponent comp = freshComponent(List.of(
            new DummyResourceComponent(Resources.GRAIN, -1),
            new DummyResourceComponent(Resources.WOOL, -2)
        ));
        comp.updatePlayersButtonState();
        assertTrue(getPlayersButton(comp).isDisable());
    }

    @Test
    @DisplayName("purely positive (beg) disables button")
    void purelyPositiveDisablesButton() {
        TradeOfferComponent comp = freshComponent(List.of(
            new DummyResourceComponent(Resources.GRAIN, 1),
            new DummyResourceComponent(Resources.WOOL, 2)
        ));
        comp.updatePlayersButtonState();
        assertTrue(getPlayersButton(comp).isDisable());
    }

    @Test
    @DisplayName("mixed positive/negative enables button")
    void mixedOfferEnablesButton() {
        TradeOfferComponent comp = freshComponent(List.of(
            new DummyResourceComponent(Resources.GRAIN, -2),
            new DummyResourceComponent(Resources.WOOL, 1)
        ));
        comp.updatePlayersButtonState();
        assertFalse(getPlayersButton(comp).isDisable());
    }

    private static Button getPlayersButton(TradeOfferComponent comp) {
        try {
            java.lang.reflect.Field btnField = TradeOfferComponent.class.getDeclaredField("tradePlayersButton");
            btnField.setAccessible(true);
            return (Button) btnField.get(comp);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}

