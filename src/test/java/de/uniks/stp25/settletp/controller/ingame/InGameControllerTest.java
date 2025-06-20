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
    public void updatePlayerTest() {
        // get first PlayerComponent from Listview
        PlayerComponent pc = (PlayerComponent) ((VirtualFlow<?>)inGameController.playersList.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();
        int size = inGameController.playersList.getChildrenUnmodifiable().size();
        assertInstanceOf(PlayerComponent.class, pc);
        // check initial rendering
        assertEquals("4", pc.resourceCountLabel.getText());
        assertEquals("user 2", pc.playerNameLabel.getText());
        // send event
        Platform.runLater(() -> ownPlayerSubject.onNext(new Event<>("players." + PLAYER_UPDATED.userId() + ".updated", PLAYER_UPDATED)));
        waitForFxEvents();
        // get first PlayerComponent again
        pc = (PlayerComponent) ((VirtualFlow<?>)inGameController.playersList.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();
        assertInstanceOf(PlayerComponent.class, pc);
        // check that playerCard was overridden (not added) and Values have changed
        assertEquals(size, inGameController.playersList.getChildrenUnmodifiable().size());
        assertEquals("6", pc.resourceCountLabel.getText());
        assertEquals("user 2", pc.playerNameLabel.getText());
    }

    @Test
    public void updateBuildingsTest() {
        // get initial building count
        int size = inGameController.activeGameCache.getBuildings().size();
        // fire ws events to add new buildings
        List<Event<Building>> events = List.of(
            new Event<>("games." + GAME_2._id() + ".buildings." + SETTLEMENT_1.gameId() + ".created", SETTLEMENT_1),
            new Event<>("games." + GAME_2._id() + ".buildings." + STREET.gameId() + ".created", STREET)
        );
        events.forEach(e -> {
            buildingSubject.onNext(e);
        });
        waitForFxEvents();
        // check that buildings are in cache list
        assertEquals(size + events.size(), inGameController.activeGameCache.getBuildings().size());
    }

    @Test
    public void updateEventLogRollTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "roll", 6, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();
        assertEquals(OWN_USER.name() + " rolled a 6.", emc.eventLabel.getText());
        assertEquals("roll", emc.move.action());
    }

    @Test
    public void updateEventLogSettlement1Test() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "founding-settlement-1", 6, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();
        assertEquals(OWN_USER.name() + " placed their first Outpost.", emc.eventLabel.getText());
        assertEquals("founding-settlement-1", emc.move.action());
    }

    @Test
    public void updateEventLogFoundingRoadTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "founding-road-1", 6, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();
        assertEquals(OWN_USER.name() + " placed their first Hyperlane.", emc.eventLabel.getText());
        assertEquals("founding-road-1", emc.move.action());
    }

    @Test
    public void updateEventLogBuild() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "build", 6, "settlement")));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();
        assertEquals(OWN_USER.name() + " build an Outpost.", emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }
}
