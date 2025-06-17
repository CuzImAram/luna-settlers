package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.controller.ingame.components.HudComponent;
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
import javafx.scene.canvas.Canvas;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;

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

    @Test
    public void leaveGameTest() {
        Platform.runLater(() -> {
            BurgerMenuComponent burger = inGameController.overlayPane.getChildren().stream()
                .filter(c -> c instanceof BurgerMenuComponent)
                .map(c -> (BurgerMenuComponent) c)
                .findAny().orElseThrow();
            burger.prepareFriendList();
            burger.menuButton.fire();
            burger.leaveMatchButton.fire();
        });
        waitForFxEvents();

        // verify that mainLobby is shown
        // Not that leaving the game on the Server is not possible once the game has started
        verify(app).show(eq("/login/mainLobby"));
    }

    @Test
    public void allComponentsShowTest() {
        assertTrue(inGameController.playersList.isVisible());
        assertFalse(inGameController.playersList.getItems().isEmpty());
        assertInstanceOf(Canvas.class, inGameController.boardPane.getChildren().getFirst());
        Platform.runLater(() -> {
            assertTrue(inGameController.overlayPane.getChildren().stream()
                .anyMatch(c -> c instanceof BurgerMenuComponent));
            assertTrue(inGameController.fullScreenVbox.getChildren().stream()
                .anyMatch(c -> c instanceof HudComponent));
        });
        //TODO: Add check for Eventlog
    }
}
