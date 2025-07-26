package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.ActiveGameService;
import java.lang.reflect.Method;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TradeOfferComponentTest extends InGameControllerTest {

    private TradeOfferComponent component;
    private ActiveGameService activeGameService;

    @BeforeEach
    public void setUp() {
        component = inGameController.hudComponentProvider.get().tradeOfferComponentProvider.get();
        activeGameService = mock(ActiveGameService.class);
        component.activeGameService = activeGameService;
        component.ingamePane = new StackPane();
        component.resourceContainer = new HBox();
        component.tradeBankButton = new Button();
        component.tradePlayersButton = new Button();
        component.tradeButton = new Button();
        component.cancelButton = new Button();
    }

    /**
     * Renders resource controls for all resources and checks component creation.
     */
    @Test
    public void testRenderResourceControls() {
        Platform.runLater(() -> component.renderResourceControls());
        waitForFxEvents();
        int expected = Resources.values().length - 1;
        assertEquals(expected, component.resourceContainer.getChildren().size());
        assertTrue(component.resourceContainer.getChildren()
            .getFirst() instanceof TradeOfferResourceComponent);
    }

    /**
     * Toggles bank trade button enabled state based on service evaluation.
     */
    @Test
    public void testUpdateBankButtonState() {
        when(activeGameService.evaluateBankTradeValid(anyMap())).thenReturn(true);
        Platform.runLater(() -> component.prepareButtons());
        waitForFxEvents();
        assertFalse(component.tradeBankButton.isDisabled());

        when(activeGameService.evaluateBankTradeValid(anyMap())).thenReturn(false);
        Platform.runLater(() -> component.prepareButtons());
        waitForFxEvents();
        assertTrue(component.tradeBankButton.isDisabled());
    }

    /**
     * Cancelling trade removes the component from the in-game pane.
     */
    @Test
    public void testHandleCancelButtonCloses() {
        Platform.runLater(() -> {
            component.ingamePane.getChildren().add(component);
            component.handleCancelButton(new ActionEvent());
        });
        waitForFxEvents();
        assertFalse(component.ingamePane.getChildren().contains(component));
    }

    /**
     * Calling handleNotMyTurn closes the component when it's not the player's turn.
     */
    @Test
    public void testHandleNotMyTurnCloses() {
        Platform.runLater(() -> {
            component.ingamePane.getChildren().add(component);
            component.handleNotMyTurn();
        });
        waitForFxEvents();
        assertFalse(component.ingamePane.getChildren().contains(component));
    }

    /**
     * Firing the bank trade button invokes bankTrade() on the activeGameService.
     */
    @Test
    public void testHandleTradeBankButtonCallsService() {
        when(activeGameService.evaluateBankTradeValid(anyMap())).thenReturn(true);
        Platform.runLater(() -> {
            component.renderResourceControls();
            component.prepareButtons();
            component.tradeBankButton.fire();
        });
        waitForFxEvents();
        verify(activeGameService).bankTrade(anyMap(), any(), any());
    }

    /**
     * Firing the players trade button invokes startTrade() on the activeGameService.
     */
    @Test
    public void testHandleTradePlayersButtonCallsService() {
        Platform.runLater(() -> {
            component.renderResourceControls();
            component.prepareButtons();
            component.tradePlayersButton.setDisable(false); // ensure button is enabled
            component.tradePlayersButton.fire();
        });
        waitForFxEvents();
        verify(activeGameService).startTrade(anyMap(), any(), any());
    }

    /**
     * After trading with players, component resets its position and re-renders controls.
     */
    @Test
    public void testHandleTradeButtonRepositionsAndRerenders() {
        Platform.runLater(() -> {
            component.renderResourceControls();
            component.ingamePane.getChildren().add(component);
            component.setTranslateX(50);
            component.setTranslateY(50);
            component.prepareButtons();
            component.tradeButton.fire();
        });
        waitForFxEvents();
        assertEquals(0, component.getTranslateX());
        assertEquals(0, component.getTranslateY());
        assertTrue(component.ingamePane.getChildren().contains(component));
        assertEquals(Resources.values().length - 1,
            component.resourceContainer.getChildren().size());
    }

    /**
     * Hovering on trade button updates its graphic to the correct size.
     */
    @Test
    public void testHoverGraphics() throws Exception {
        Method hover = TradeOfferComponent.class.getDeclaredMethod("handleTradeButtonHover",
            MouseEvent.class);
        hover.setAccessible(true);
        Platform.runLater(() -> {
            try {
                hover.invoke(component, (MouseEvent) null);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();
        assertTrue(component.tradeButton.getGraphic() instanceof ImageView);
        ImageView hoverView = (ImageView) component.tradeButton.getGraphic();
        assertEquals(64, (int) hoverView.getFitWidth());
        assertEquals(64, (int) hoverView.getFitHeight());

        Method hoverExit = TradeOfferComponent.class.getDeclaredMethod("handleTradeButtonHoverExit",
            MouseEvent.class);
        hoverExit.setAccessible(true);
        Platform.runLater(() -> {
            try {
                hoverExit.invoke(component, (MouseEvent) null);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();
        assertTrue(component.tradeButton.getGraphic() instanceof ImageView);
        ImageView normalView = (ImageView) component.tradeButton.getGraphic();
        assertEquals(64, (int) normalView.getFitWidth());
        assertEquals(64, (int) normalView.getFitHeight());
    }

    /**
     * Clicking the add / subtract buttons on a rendered TradeOfferResourceComponent should
     * increment / decrement its internal resource count label.
     */
    @Test
    public void testResourceButtonClicksAdjustCount() {
        Platform.runLater(() -> {
            component.renderResourceControls();
            // pick first resource component (any resource is fine)
            TradeOfferResourceComponent res =
                (TradeOfferResourceComponent) component.resourceContainer.getChildren().getFirst();

            // initial 0
            assertEquals(0, res.getResourceCount());

            // click +1
            res.addButton.fire();
            assertEquals(1, res.getResourceCount());

            // click -1
            res.subtractButton.fire();
            assertEquals(0, res.getResourceCount());
        });
        waitForFxEvents();
    }

    /**
     * Scrolling up should add 1; scrolling down should subtract 1. Verifies the onScroll handler.
     */
    @Test
    public void testResourceScrollAdjustsCount() {
        Platform.runLater(() -> {
            component.renderResourceControls();
            TradeOfferResourceComponent res =
                (TradeOfferResourceComponent) component.resourceContainer.getChildren().getFirst();
            // Build scroll events (JavaFX 21)
            ScrollEvent scrollDown = new ScrollEvent(
                ScrollEvent.SCROLL,
                0, 0, 0, 0,
                false, false, false, false,
                false, false,
                0, -100,                      // deltaY negative: scroll down -> +1
                0, 0,
                ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0,
                0, null
            );
            ScrollEvent scrollUp = new ScrollEvent(
                ScrollEvent.SCROLL,
                0, 0, 0, 0,
                false, false, false, false,
                false, false,
                0, 100,                       // deltaY positive: scroll up -> -1
                0, 0,
                ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0,
                0, null
            );
            // start at 0
            assertEquals(0, res.getResourceCount());

            // Scroll up should add 1
            res.resourcePane.fireEvent(scrollUp);
            assertEquals(1, res.getResourceCount());

            // Scroll down should subtract 1
            res.resourcePane.fireEvent(scrollDown);
            assertEquals(0, res.getResourceCount());
        });
        waitForFxEvents();
    }
}