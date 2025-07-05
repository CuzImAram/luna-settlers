package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.testfx.util.WaitForAsyncUtils;
import java.util.Map;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.HBox;
import javafx.scene.control.Button;

import de.uniks.stp25.settletp.services.ActiveGameService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import java.util.Collections;
import java.lang.reflect.Method;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;

import org.junit.jupiter.api.Test;

import de.uniks.stp25.settletp.model.enums.Resources;

public class TradeOfferComponentTest extends InGameControllerTest {

    private TradeOfferComponent component;
    private ActiveGameService activeGameService;

    @BeforeEach
    public void setUp() throws Exception {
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

    @Test
    public void testRenderResourceControls() throws Exception {
        Platform.runLater(() -> component.renderResourceControls());
        waitForFxEvents();
        int expected = Resources.values().length - 1;
        assertEquals(expected, component.resourceContainer.getChildren().size());
        assertTrue(component.resourceContainer.getChildren()
            .get(0) instanceof TradeOfferResourceComponent);
    }

    @Test
    public void testUpdateBankButtonState() throws Exception {
        when(activeGameService.evaluateBankTradeValid(anyMap())).thenReturn(true);
        Platform.runLater(() -> component.prepareButtons());
        waitForFxEvents();
        assertFalse(component.tradeBankButton.isDisabled());

        when(activeGameService.evaluateBankTradeValid(anyMap())).thenReturn(false);
        Platform.runLater(() -> component.prepareButtons());
        waitForFxEvents();
        assertTrue(component.tradeBankButton.isDisabled());
    }

    @Test
    public void testHandleCancelButtonCloses() throws Exception {
        Platform.runLater(() -> {
            component.ingamePane.getChildren().add(component);
            component.handleCancelButton(new ActionEvent());
        });
        waitForFxEvents();
        assertFalse(component.ingamePane.getChildren().contains(component));
    }

    @Test
    public void testHandleNotMyTurnCloses() throws Exception {
        Platform.runLater(() -> {
            component.ingamePane.getChildren().add(component);
            component.handleNotMyTurn();
        });
        waitForFxEvents();
        assertFalse(component.ingamePane.getChildren().contains(component));
    }

    @Test
    public void testHandleTradeBankButtonCallsService() throws Exception {
        when(activeGameService.evaluateBankTradeValid(anyMap())).thenReturn(true);
        Platform.runLater(() -> {
            component.renderResourceControls();
            component.prepareButtons();
            component.tradeBankButton.fire();
        });
        waitForFxEvents();
        verify(activeGameService).bankTrade(anyMap(), any(), any());
    }

    @Test
    public void testHandleTradePlayersButtonCallsService() throws Exception {
        Platform.runLater(() -> {
            component.renderResourceControls();
            component.prepareButtons();
            component.tradePlayersButton.fire();
        });
        waitForFxEvents();
        verify(activeGameService).startTrade(anyMap(), any(), any());
    }

    @Test
    public void testHandleTradeButtonRepositionsAndRerenders() throws Exception {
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
}