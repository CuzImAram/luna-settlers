package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_1;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_2;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_3;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_4;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_5;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_6;
import static de.uniks.stp25.settletp.controller.TestConstants.STREET;
import static de.uniks.stp25.settletp.services.BoardService.canonicalRoadKey;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameController;
import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.services.BoardService;
import de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import de.uniks.stp25.settletp.util.HexTopologyUtil.VertexKey;
import java.util.List;
import javafx.geometry.VerticalDirection;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.transform.Transform;
import org.junit.jupiter.api.Test;

public class BoardRendererComponentTest extends InGameControllerTest {


    @Test
    public void updateBuildingsTest() {
        // get initial building count
        int size = inGameController.activeGameCache.getBuildings().size();
        // fire ws events to add new buildings
        List<Event<Building>> events = List.of(
            new Event<>(
                "games." + GAME_2._id() + ".buildings." + SETTLEMENT_1.gameId() + ".created",
                SETTLEMENT_1),
            new Event<>(
                "games." + GAME_2._id() + ".buildings." + SETTLEMENT_2.gameId() + ".created",
                SETTLEMENT_2),
            new Event<>(
                "games." + GAME_2._id() + ".buildings." + SETTLEMENT_3.gameId() + ".created",
                SETTLEMENT_3),
            new Event<>(
                "games." + GAME_2._id() + ".buildings." + SETTLEMENT_4.gameId() + ".created",
                SETTLEMENT_4),
            new Event<>(
                "games." + GAME_2._id() + ".buildings." + SETTLEMENT_5.gameId() + ".created",
                SETTLEMENT_5),
            new Event<>(
                "games." + GAME_2._id() + ".buildings." + SETTLEMENT_6.gameId() + ".created",
                SETTLEMENT_6),
            new Event<>("games." + GAME_2._id() + ".buildings." + STREET.gameId() + ".created",
                STREET)
        );
        events.forEach(e -> buildingSubject.onNext(e));
        waitForFxEvents();
        // check that buildings are in cache list
        assertEquals(size + events.size(), inGameController.activeGameCache.getBuildings().size());
    }

    /*
     * ---------------------------------------------------------------------
     *  Additional tests for InGameController event handling
     * ---------------------------------------------------------------------
     */

    /**
     * Verify that a founding roll event triggers a die roll via the ActiveGameService.
     */
    @Test
    public void testHandleFoundingRoll_callsService() {
        // Spy on the injected ActiveGameService so we can verify interactions.
        var spyService = org.mockito.Mockito.spy(inGameController.activeGameService);
        inGameController.activeGameService = spyService;

        java.util.Map<String, Object> event = java.util.Map.of();

        // Invoke the private event handler on the JavaFX thread.
        javafx.application.Platform.runLater(() -> {
            try {
                var method = InGameController.class.getDeclaredMethod("handleFoundingRoll",
                    java.util.Map.class);
                method.setAccessible(true);
                method.invoke(inGameController, event);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        // Wait until all FX events have been processed before verification.
        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        // Ensure the ActiveGameService.rollDiceForFounding was called.
        org.mockito.Mockito.verify(spyService).rollDiceForFounding();
    }

    /**
     * Verify that a regular roll event triggers a die roll via the ActiveGameService and updates
     * the turn label accordingly.
     */
    @Test
    public void testHandleRoll_updatesLabelAndCallsService() {
        // Spy service
        var spyService = org.mockito.Mockito.spy(inGameController.activeGameService);
        inGameController.activeGameService = spyService;

        // Stub game state label that the controller will request.
        java.util.Map<String, String> stateLabel = java.util.Map.of(
            "name", "Tester",
            "action", "roll"
        );
        org.mockito.Mockito.doReturn(stateLabel).when(spyService).getGameStateLabel();

        // Invoke handler in FX thread.
        javafx.application.Platform.runLater(() -> {
            try {
                var method = InGameController.class.getDeclaredMethod("handleRoll");
                method.setAccessible(true);
                method.invoke(inGameController);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        // Verify service interaction and UI update
        org.mockito.Mockito.verify(spyService).rollDice();
        org.junit.jupiter.api.Assertions.assertEquals("Tester's Turn: Rolling...",
            inGameController.turnLabel.getText());
    }

    /**
     * Ensure that the not-my-turn event updates the label based on the expected action and clears
     * any active previews.
     */
    @Test
    public void testHandleNotMyTurn_resetsPreviewsAndUpdatesLabel() throws Exception {
        // Spy service
        var spyService = org.mockito.Mockito.spy(inGameController.activeGameService);
        inGameController.activeGameService = spyService;

        java.util.Map<String, String> stateLabel = java.util.Map.of(
            "name", "Tester",
            "action", "founding-settlement-1"
        );
        org.mockito.Mockito.doReturn(stateLabel).when(spyService).getGameStateLabel();

        // Enable preview flags so we can check that they are reset.
        java.lang.reflect.Field roadPreviewField = BoardService.class.getDeclaredField(
            "roadPreviewActive");
        java.lang.reflect.Field settlementPreviewField = BoardService.class.getDeclaredField(
            "settlementPreviewActive");
        java.lang.reflect.Field cityPreviewField = BoardService.class.getDeclaredField(
            "cityPreviewActive");
        roadPreviewField.setAccessible(true);
        settlementPreviewField.setAccessible(true);
        cityPreviewField.setAccessible(true);
        roadPreviewField.setBoolean(inGameController.boardService, true);
        settlementPreviewField.setBoolean(inGameController.boardService, true);
        cityPreviewField.setBoolean(inGameController.boardService, true);

        // Invoke handler
        javafx.application.Platform.runLater(() -> {
            try {
                var method = InGameController.class.getDeclaredMethod("handleNotMyTurn");
                method.setAccessible(true);
                method.invoke(inGameController);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        org.testfx.util.WaitForAsyncUtils.waitForFxEvents();

        // Check that previews were disabled
        org.junit.jupiter.api.Assertions.assertFalse(
            roadPreviewField.getBoolean(inGameController.boardService));
        org.junit.jupiter.api.Assertions.assertFalse(
            settlementPreviewField.getBoolean(inGameController.boardService));
        org.junit.jupiter.api.Assertions.assertFalse(
            cityPreviewField.getBoolean(inGameController.boardService));

        // Check the label text
        org.junit.jupiter.api.Assertions.assertEquals(
            "Tester's Turn: Founding First Outpost",
            inGameController.turnLabel.getText()
        );
    }

    @Test
    public void testCtrlScrollAndDrag() {
        // Move to the canvas
        moveTo(inGameController.boardPane);

        // Press Ctrl and scroll up (positive for zoom in)
        double scale = inGameController.boardPane.getLocalToParentTransform().getMxx();
        press(KeyCode.CONTROL);
        scroll(5, VerticalDirection.DOWN); // Zoom in
        // check that scale is larger now
        assertTrue(scale < inGameController.boardPane.getLocalToParentTransform().getMxx());
        scale = inGameController.boardPane.getLocalToParentTransform().getMxx();
        scroll(3, VerticalDirection.UP); // Zoom out
        // check that scale is lower now
        assertTrue(scale > inGameController.boardPane.getLocalToParentTransform().getMxx());
        release(KeyCode.CONTROL);

        // Simulate dragging
        Transform oldT = inGameController.boardPane.getLocalToParentTransform();
        moveTo(inGameController.boardPane).press(MouseButton.PRIMARY);
        moveBy(50, 30); // Drag by 50 pixels diagonally
        Transform newT = inGameController.boardPane.getLocalToParentTransform();
        // check that board moved
        assertEquals(50.0, newT.getTx() - oldT.getTx());
        assertEquals(30.0, newT.getTy() - oldT.getTy());
        release(MouseButton.PRIMARY);
    }

    @Test
    public void testCornerPreview() {
        interact(() -> inGameController.boardService.activateSettlementPreview());
        VertexKey vk = new VertexKey(0, 0, 0, 0);
        String key = vk.x() + "," + vk.y() + "," + vk.z() + "|" + vk.side();
        // Check that Preview exists
        assertNotNull(inGameController.boardService.vertexComponentsByKey.get(key));

        moveTo(inGameController.boardService.vertexComponentsByKey.get(key));
        waitForFxEvents();

        interact(() -> {
            inGameController.activeGameCache.getBuildings().add(SETTLEMENT_1);
            inGameController.boardService.activateRoadPreview();
        });
        RoadKey rk = new RoadKey(0, 0, 0, 11);
        key = canonicalRoadKey(rk);
        // Check that Preview exists
        assertNotNull(inGameController.boardService.roadComponentsByKey.get(key));

        moveTo(inGameController.boardService.roadComponentsByKey.get(key));
        waitForFxEvents();
    }
}
