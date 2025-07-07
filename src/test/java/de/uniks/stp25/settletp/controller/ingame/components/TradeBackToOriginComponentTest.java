package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.ActiveGameService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Region;
import javafx.scene.Node;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.testfx.util.WaitForAsyncUtils.*;

import java.util.Collections;
import java.util.Map;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;


public class TradeBackToOriginComponentTest extends InGameControllerTest {

    private TradeBackToOriginComponent component;
    private ActiveGameService activeGameService;
    private ActiveGameCache activeGameCache;
    private StackPane ingamePane;
    private StackPane centerPane;

    @BeforeEach
    public void setUp() {
        // mocks & component
        activeGameService = mock(ActiveGameService.class);
        activeGameCache = mock(ActiveGameCache.class);
        component = new TradeBackToOriginComponent();
        component.activeGameService = activeGameService;
        component.activeGameCache = activeGameCache;

        // manually instantiate all @FXML fields
        component.revokeTradeButton = new Button();
        component.acceptTradeButton = new Button();
        component.resourceCountFood = new Label();
        component.resourceCountBiofiber = new Label();
        component.resourceCountCarbonfiber = new Label();
        component.resourceCountAlloys = new Label();
        component.resourceCountHelium = new Label();
        component.tradeStatusList = new ListView<>();

        // set up ingamePane → centerPane lookup
        ingamePane = new StackPane();
        centerPane = new StackPane();
        centerPane.setId("centerPane");
        ingamePane.getChildren().add(centerPane);
        component.ingamePane = ingamePane;

        // dummy nixieClock for render()
        StackPane nixieClock = new StackPane();
        nixieClock.setId("nixieClock");
        centerPane.getChildren().add(nixieClock);

        // stub players list so renderStatusList won't early-return
        ObservableList<Player> players = FXCollections.observableArrayList();
        when(activeGameCache.getPlayers()).thenReturn(players);
        when(activeGameCache.getUsers()).thenReturn(FXCollections.observableHashMap());
        when(activeGameCache.getCurrentPlayerProperty())
            .thenReturn(new javafx.beans.property.SimpleObjectProperty<>());
    }

    /**
     * Wires action handlers for revoke and accept trade buttons on render.
     */
    @Test
    public void testPrepareButtons_wiresHandlers() {
        component.prepareButtons();
        assertNotNull(component.revokeTradeButton.getOnAction());
        assertNotNull(component.acceptTradeButton.getOnAction());
    }

    /**
     * Ensures render() adds component beneath nixieClock and applies correct alignment/margins.
     */
    @Test
    public void testRender_addsToCenterPane_and_positions() {
        Platform.runLater(component::render);
        waitForFxEvents();

        assertTrue(centerPane.getChildren().contains(component));
        assertEquals(Pos.TOP_RIGHT, StackPane.getAlignment(component));
        Insets margin = StackPane.getMargin(component);
        assertNotNull(margin);
        assertEquals(10, margin.getRight());
        assertEquals(Region.USE_PREF_SIZE, component.getMaxHeight());
    }

    /**
     * Cancelling trade removes component from pane and calls cancelTradeAsOrigin().
     */
    @Test
    public void testHandleRevoke_callsCancelAndDestroys() {
        // render so it's in the pane
        Platform.runLater(() -> {
            component.render();
            component.prepareButtons();
            component.revokeTradeButton.fire();
        });
        waitForFxEvents();

        verify(activeGameService).cancelTradeAsOrigin();
        // should have removed itself
        assertFalse(centerPane.getChildren().contains(component));
        // handlers should be cleared
        assertNull(component.revokeTradeButton.getOnAction());
    }

    /**
     * Accepting trade invokes acceptOfferAsOrigin() and removes component from pane.
     */
    @Test
    public void testHandleAccept_callsAcceptAndDestroys() {
        // set a dummy partner
        Player p = new Player(
            "game1",
            "user1",
            "red",
            false,
            0,
            Collections.emptyMap(),
            Collections.emptyMap(),
            0,
            0,
            Collections.emptyMap()
        );
        component.selectedPartner = p;

        Platform.runLater(() -> {
            component.render();
            component.prepareButtons();
            component.acceptTradeButton.setDisable(false); // unlock manually
            component.acceptTradeButton.fire();
        });
        waitForFxEvents();

        verify(activeGameService).acceptOfferAsOrigin(p);
        assertFalse(centerPane.getChildren().contains(component));
        assertNull(component.acceptTradeButton.getOnAction());
    }
}