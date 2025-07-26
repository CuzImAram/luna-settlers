package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER;
import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER_2;
import static de.uniks.stp25.settletp.controller.TestConstants.RESOURCES;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.enums.Resources;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.Test;


public class TradeBackToOriginComponentTest extends InGameControllerTest {

    protected TradeBackToOriginComponent tradeBackToOriginComponent;

    @Override
    public void start(javafx.stage.Stage stage) throws Exception {
        super.start(stage);

        // Initialize the component through the app like other tests
        tradeBackToOriginComponent = testComponent.inGameController().get().hudComponentProvider.
            get().tradeOfferComponentProvider.get().tradeBackToOriginComponentProvider.get();

        // Set up the ingame pane for the component
        StackPane centerPane = new StackPane();
        centerPane.setId("centerPane");

        // Add a nixie clock for positioning
        StackPane nixieClock = new StackPane();
        nixieClock.setId("nixieClock");
        centerPane.getChildren().add(nixieClock);

        inGameController.overlayPane.getChildren().add(centerPane);

        // Ensure current player is set so renderStatusList() can filter correctly
        inGameController.activeGameCache.getCurrentPlayerProperty().set(PLAYER);
        inGameController.activeGameCache.setCurrentTradeOffer(RESOURCES);

        // Initialize the component with the ingame pane
        app.initAndRender(tradeBackToOriginComponent,
            java.util.Map.of("ingamePane", inGameController.centerPane));
    }

    /**
     * Wires action handlers for revoke and accept trade buttons on render.
     */
    @Test
    public void testPrepareButtons_wiresHandlers() {
        Platform.runLater(() -> tradeBackToOriginComponent.prepareButtons());
        waitForFxEvents();

        assertNotNull(tradeBackToOriginComponent.revokeTradeButton.getOnAction());
        assertNotNull(tradeBackToOriginComponent.acceptTradeButton.getOnAction());
        assertTrue(
            tradeBackToOriginComponent.acceptTradeButton.isDisabled()); // Should be disabled by default
    }

    /**
     * Ensures render() adds component beneath nixieClock and applies correct alignment/margins.
     */
    @Test
    public void testRender_addsToCenterPane_and_positions() {
        // The component was already rendered in start()
        waitForFxEvents();

        StackPane centerPane = (StackPane) inGameController.overlayPane.lookup("#centerPane");
        assertTrue(centerPane.getChildren().contains(tradeBackToOriginComponent));
        assertEquals(Pos.TOP_RIGHT, StackPane.getAlignment(tradeBackToOriginComponent));

        Insets margin = StackPane.getMargin(tradeBackToOriginComponent);
        assertNotNull(margin);
        assertEquals(10, margin.getRight());
        assertEquals(Region.USE_PREF_SIZE, tradeBackToOriginComponent.getMaxHeight());
    }

    /**
     * Cancelling trade removes component from pane and calls cancelTradeAsOrigin().
     */
    @Test
    public void testHandleRevoke_callsCancelAndDestroys() {
        Platform.runLater(() -> {
            tradeBackToOriginComponent.prepareButtons();
            tradeBackToOriginComponent.revokeTradeButton.fire();
        });
        waitForFxEvents();

        Platform.runLater(() -> {
            StackPane centerPane = (StackPane) inGameController.overlayPane.lookup("#centerPane");
            assertFalse(centerPane.getChildren().contains(tradeBackToOriginComponent));
            assertNull(tradeBackToOriginComponent.revokeTradeButton.getOnAction());
        });
        waitForFxEvents();
    }

    /**
     * Accepting trade invokes acceptOfferAsOrigin() and removes component from pane.
     */
    @Test
    public void testHandleAccept_callsAcceptAndDestroys() {
        // Set a partner for the trade
        tradeBackToOriginComponent.selectedPartner = PLAYER_2;

        Platform.runLater(() -> {
            tradeBackToOriginComponent.prepareButtons();
            tradeBackToOriginComponent.acceptTradeButton.setDisable(false); // Enable for test
            tradeBackToOriginComponent.acceptTradeButton.fire();
        });
        waitForFxEvents();

        Platform.runLater(() -> {
            StackPane centerPane = (StackPane) inGameController.overlayPane.lookup("#centerPane");
            assertFalse(centerPane.getChildren().contains(tradeBackToOriginComponent));
            assertNull(tradeBackToOriginComponent.acceptTradeButton.getOnAction());
        });
        waitForFxEvents();
    }

    /**
     * Tests whether the player list is correctly rendered and updates state on interaction.
     */
    @Test
    public void testRenderStatusList_rendersPlayers_and_handlesSelection() {
        // Create a player with a trade offer using TestConstants pattern
        Player playerWithOffer = new Player(
            GAME_2._id(),
            USER_2._id(),
            "blue",
            false,
            0,
            java.util.Collections.emptyMap(),
            java.util.Collections.emptyMap(),
            0,
            0, false, false,
            java.util.Map.of(Resources.GRAIN, 2, Resources.WOOL, -1), // Trade offer
            null,
            2 // Trade status 2 = offer available
        );

        Platform.runLater(() -> {
            // Set up the active game cache with players
            inGameController.activeGameCache.getPlayers().clear();
            inGameController.activeGameCache.getPlayers()
                .addAll(java.util.List.of(PLAYER, playerWithOffer));

            // Set up users in cache
            inGameController.activeGameCache.getUsers().put(OWN_USER._id(), OWN_USER);
            inGameController.activeGameCache.getUsers().put(USER_2._id(), USER_2);

            // Set current player
            inGameController.activeGameCache.getCurrentPlayerProperty().set(PLAYER);

            // Render the status list
            tradeBackToOriginComponent.renderStatusList();
        });
        waitForFxEvents();

        Platform.runLater(() -> {
            // Check that the ListView is populated (should exclude current player)
            assertEquals(1, tradeBackToOriginComponent.tradeStatusList.getItems().size());
            assertEquals(playerWithOffer,
                tradeBackToOriginComponent.tradeStatusList.getItems().getFirst());
            assertFalse(tradeBackToOriginComponent.tradeStatusList.getItems()
                .contains(PLAYER)); // Current player should be filtered out
        });
        waitForFxEvents();

        Platform.runLater(() -> {
            // Fire the playerBox click handler to simulate user selection
            TradeStatusComponent tsc = tradeBackToOriginComponent.getRenderedStatusComponents()
                .get(1);
            javafx.scene.input.MouseEvent evt = new javafx.scene.input.MouseEvent(
                javafx.scene.input.MouseEvent.MOUSE_CLICKED,
                0, 0, 0, 0,
                javafx.scene.input.MouseButton.PRIMARY, 1,
                false, false, false, false,
                false, false, false, false, false, false, null
            );
            tsc.playerBox.getOnMouseClicked().handle(evt);
        });
        waitForFxEvents();

        // Verify the selection worked
        assertEquals(playerWithOffer, tradeBackToOriginComponent.selectedPartner);

        // Verify resource labels show inverted offer (GRAIN: 2 becomes -2, WOOL: -1 becomes +1)
        assertEquals("2", tradeBackToOriginComponent.resourceCountFood.getText());
        assertEquals("1", tradeBackToOriginComponent.resourceCountBiofiber.getText());
    }
}