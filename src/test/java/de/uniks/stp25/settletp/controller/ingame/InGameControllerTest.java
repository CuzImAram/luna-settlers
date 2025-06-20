package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER_UPDATED;
import static de.uniks.stp25.settletp.controller.TestConstants.SETTLEMENT_1;
import static de.uniks.stp25.settletp.controller.TestConstants.STREET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.controller.ingame.components.EventMessageComponent;
import de.uniks.stp25.settletp.controller.ingame.components.PlayerComponent;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import java.util.List;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.skin.VirtualFlow;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;


// This class is used to declare variables and mocking for InGameTests
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
public class InGameControllerTest extends ControllerTest {

    protected InGameController inGameController;


    public Subject<Event<Game>> gameSubject = BehaviorSubject.create();
    public Subject<Event<Member>> membersSubject = BehaviorSubject.create();
    public Subject<Event<Message>> messagesSubject = BehaviorSubject.create();
    public Subject<Event<List<User>>> usersSubject = BehaviorSubject.create();
    public Subject<Event<List<Friend>>> friendsSubject = BehaviorSubject.create();
    public Subject<Event<Message>> groupMessageSubject = BehaviorSubject.create();
    public Subject<Event<User>> ownUserSubject = BehaviorSubject.create();
    public Subject<Event<Player>> ownPlayerSubject = BehaviorSubject.create();
    public Subject<Event<Building>> buildingSubject = BehaviorSubject.create();
    public Subject<Event<Map>> mapSubject = BehaviorSubject.create();
    public Subject<Event<State>> stateSubject = BehaviorSubject.create();
    public Subject<Event<Move>> moveSubject = BehaviorSubject.create();
    public ObjectProperty<User> mockCurrentUserProperty = new SimpleObjectProperty<>(OWN_USER);

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        this.inGameController = testComponent.inGameController().get();
        inGameController.game = GAME_2;

        doReturn(mockCurrentUserProperty).when(testComponent.tokenProvider()).currentUserProperty();

        // MOCK WEBSOCKET BUS for member and chat message events
        doReturn(membersSubject)
            .when(testComponent.webSocketBus())
            .memberEvents(any(Predicate.class));
        doReturn(messagesSubject)
            .when(testComponent.webSocketBus())
            .gameMessageEvents(any(Predicate.class));
        doReturn(ownPlayerSubject)
            .when(testComponent.webSocketBus())
            .playerEvents(any(Predicate.class));
        doReturn(stateSubject).when(testComponent.webSocketBus())
            .stateEvents(any(Predicate.class));
        doReturn(mapSubject)
            .when(testComponent.webSocketBus())
            .mapEvents(any(Predicate.class));
        doReturn(buildingSubject)
            .when(testComponent.webSocketBus())
            .buildingEvents(any(Predicate.class));
        doReturn(moveSubject)
            .when(testComponent.webSocketBus())
            .moveEvents(any(Predicate.class));
        // MOCK WEBSOCKET BUS for game cache update events
        doReturn(gameSubject).when(testComponent.webSocketBus())
            .gameEvents(any(Predicate.class));

        // MOCK WEBSOCKET BUS for member and chat message events
        doReturn(membersSubject).when(testComponent.webSocketBus())
            .memberEvents(any(Predicate.class));
        doReturn(messagesSubject).when(testComponent.webSocketBus())
            .gameMessageEvents(any(Predicate.class));

        doReturn(null)
            .when(app).show(any());

        doReturn(OWN_USER).when(testComponent.tokenProvider()).getCurrentUser();
        app.show(this.inGameController);

        lenient().doReturn(null).when(app).show(any(String.class));
    }

    /*
     * ---------------------------------------------------------------------
     *  Additional tests for InGameController event handling
     * ---------------------------------------------------------------------
     */

    /**
     * Verify that a founding roll event triggers a dice roll via the ActiveGameService.
     */
    @Test
    public void testHandleFoundingRoll_callsService() throws Exception {
        // Spy on the injected ActiveGameService so we can verify interactions.
        var spyService = org.mockito.Mockito.spy(inGameController.activeGameService);
        inGameController.activeGameService = spyService;

        java.util.Map<String, Object> event = java.util.Map.of();

        // Invoke the private event handler on the JavaFX thread.
        javafx.application.Platform.runLater(() -> {
            try {
                var method = InGameController.class.getDeclaredMethod("handleFoundingRoll", java.util.Map.class);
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
     * Verify that a regular roll event triggers a dice roll via the ActiveGameService and updates
     * the turn label accordingly.
     */
    @Test
    public void testHandleRoll_updatesLabelAndCallsService() throws Exception {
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
        org.junit.jupiter.api.Assertions.assertEquals("Tester's Turn: Rolling...", inGameController.turnLabel.getText());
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
        java.lang.reflect.Field roadPreviewField = InGameController.class.getDeclaredField("roadPreviewActive");
        java.lang.reflect.Field settlementPreviewField = InGameController.class.getDeclaredField("settlementPreviewActive");
        java.lang.reflect.Field cityPreviewField = InGameController.class.getDeclaredField("cityPreviewActive");
        roadPreviewField.setAccessible(true);
        settlementPreviewField.setAccessible(true);
        cityPreviewField.setAccessible(true);
        roadPreviewField.setBoolean(inGameController, true);
        settlementPreviewField.setBoolean(inGameController, true);
        cityPreviewField.setBoolean(inGameController, true);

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
        org.junit.jupiter.api.Assertions.assertFalse(roadPreviewField.getBoolean(inGameController));
        org.junit.jupiter.api.Assertions.assertFalse(settlementPreviewField.getBoolean(inGameController));
        org.junit.jupiter.api.Assertions.assertFalse(cityPreviewField.getBoolean(inGameController));

        // Check the label text
        org.junit.jupiter.api.Assertions.assertEquals(
            "Tester's Turn: Founding First Outpost",
            inGameController.turnLabel.getText()
        );
    }
}
