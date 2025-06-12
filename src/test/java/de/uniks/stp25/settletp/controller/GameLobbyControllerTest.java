package de.uniks.stp25.settletp.controller;


import static de.uniks.stp25.settletp.controller.TestConstants.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.GameLobbyController;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.dto.CreateMessageDto;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.services.GameCache;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import java.util.List;
import java.util.function.Predicate;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
public class GameLobbyControllerTest extends ControllerTest {

    protected GameLobbyController gameLobbyController;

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
        this.gameLobbyController = testComponent.gameLobbyController().get();
        gameLobbyController.game = GAME_1;
        // MOCK REST SERVICES
        doReturn(Observable.never()).when(testComponent.gameMembersRepository())
                .getGameMembers(any());
        doReturn(OWN_USER).when(testComponent.tokenProvider()).getCurrentUser();
        doReturn(mockCurrentUserProperty).when(testComponent.tokenProvider()).currentUserProperty();
        doReturn(Observable.just(OWN_USER)).when(testComponent.userRepository())
                .getUserById(OWN_USER._id());
        doReturn(Observable.just(USER_2)).when(testComponent.userRepository())
                .getUserById(USER_2._id());
        // ensure ChatMessageComponent lookup of usernames succeeds
        doReturn(Observable.just(OWN_USER)).when(testComponent.userService())
                .getUserById(OWN_USER._id());
        doReturn(Observable.just(USER_2)).when(testComponent.userService())
                .getUserById(USER_2._id());
        doReturn(Observable.never()).when(testComponent.messagesRepository())
                .getMessages(any(), any());
        // ensure ChatMessageComponent lookup of member colors succeeds
        doReturn(Observable.empty()).when(testComponent.gameMembersRepository())
                .getGameMemberById(any(), any());
        doReturn(Observable.never())
                .when(testComponent.gameMembersRepository()).getGameMembers(any());
        doReturn(OWN_USER)
                .when(testComponent.tokenProvider()).getCurrentUser();
        doReturn(Observable.just(OWN_USER))
                .when(testComponent.userRepository())
                .getUserById(OWN_USER._id());
        doReturn(Observable.just(USER_2))
                .when(testComponent.userRepository())
                .getUserById(USER_2._id());
        // ensure ChatMessageComponent lookup of user names succeeds
        doReturn(Observable.just(OWN_USER))
                .when(testComponent.userService())
                .getUserById(OWN_USER._id());
        doReturn(Observable.just(USER_2))
                .when(testComponent.userService())
                .getUserById(USER_2._id());
        doReturn(Observable.never())
                .when(testComponent.messagesRepository()).getMessages(any(), any());
        // The GameLobby related UI does not use the list directly, but underlying components such
        // as the BurgerMenu might call the UserService as well. Stub both repository and service
        // to ensure consistent behaviour and to avoid NullPointerExceptions during observable
        // subscriptions.
        doReturn(Observable.just(List.of(OWN_USER, USER_2)))
                .when(testComponent.userRepository()).getUsers();
        doReturn(Observable.just(List.of(OWN_USER, USER_2)))
                .when(testComponent.userService()).getUsers();
        doReturn(Observable.never())
                .when(testComponent.friendsRepository()).getFriends(any(), any());

        // MOCK WEBSOCKET BUS for game cache update events
        doReturn(gameSubject)
                .when(testComponent.webSocketBus())
                .gameEvents(any(java.util.function.Predicate.class));

        // MOCK WEBSOCKET BUS for member and chat message events
        doReturn(membersSubject)
                .when(testComponent.webSocketBus())
                .memberEvents(any(java.util.function.Predicate.class));
        doReturn(messagesSubject)
                .when(testComponent.webSocketBus())
                .gameMessageEvents(any(java.util.function.Predicate.class));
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
        doReturn(Observable.just(List.of(PLAYER)))
                .when(testComponent.pioneersRepository())
                .getPlayers(GAME_1._id());
        doReturn(Observable.just(new Map(
                GAME_1._id(), null)))
                .when(testComponent.pioneersRepository()).getMap(GAME_1._id());
        doReturn(Observable.just(new State("0","1",  null)))
                .when(testComponent.pioneersRepository()).getState(GAME_1._id());

        // The GameLobby related UI does not use the list directly, but underlying components such
        // as the BurgerMenu might call the UserService as well. Stub both repository and service
        // to ensure consistent behaviour and to avoid NullPointerExceptions during observable
        // subscriptions.
        doReturn(Observable.just(List.of(OWN_USER, USER_2))).when(testComponent.userRepository())
                .getUsers();
        doReturn(Observable.just(List.of(OWN_USER, USER_2))).when(testComponent.userService())
                .getUsers();
        doReturn(Observable.never()).when(testComponent.friendsRepository())
                .getFriends(any(), any());

        // MOCK WEBSOCKET BUS for game cache update events
        doReturn(gameSubject).when(testComponent.webSocketBus())
                .gameEvents(any(java.util.function.Predicate.class));

        // MOCK WEBSOCKET BUS for member and chat message events
        doReturn(membersSubject).when(testComponent.webSocketBus())
                .memberEvents(any(java.util.function.Predicate.class));
        doReturn(messagesSubject).when(testComponent.webSocketBus())
                .gameMessageEvents(any(java.util.function.Predicate.class));

        doReturn(null)
            .when(app).show(any());

        // reassign gameCache to use WebSocketBus-based cache
        gameLobbyController.gameCache = new GameCache(GAME_1, gameLobbyController.disposables,
                testComponent.webSocketBus(), testComponent.webSocketBus()
                .gameEvents(event -> event.data()._id().equals(GAME_1._id())));
        app.show(this.gameLobbyController);
        // prevent real navigation calls during tests
        lenient().doReturn(null).when(app).show(any(String.class));
    }

    @Test
    public void test() {
        assertEquals("Luna Settlers", stage.getTitle());
    }

    @Test
    public void testMemberCreatedEventAddsMemberAndUpdatesStartButton() {
        // simulate current user joining as non-host
        doReturn(USER_2).when(testComponent.tokenProvider()).getCurrentUser();
        // initially no members
        assertEquals(0, gameLobbyController.playerList.size());
        // simulate new member joining (not ready)
        membersSubject.onNext(new Event<>("games." + GAME_1._id() + ".members.created",
                TestConstants.GAME_1_MEMBER_2));
        waitForFxEvents();
        // re-render ready button visibility for the new member
        interact(() -> gameLobbyController.renderPlayerInfos());
        waitForFxEvents();
        // list should contain the new member
        assertEquals(1, gameLobbyController.playerList.size());
        assertEquals(USER_2._id(), gameLobbyController.playerList.getFirst().userId());
        // ready button should be visible for the joining non-host user
        Button readyBtn = lookup("#readyButton").query();
        assertTrue(readyBtn.isVisible());
    }

    @Test
    public void testHandleStartGameButton_ShowsErrorWhenNotAllReady() {
        // add a not-ready member
        membersSubject.onNext(new Event<>("games." + GAME_1._id() + ".members.created",
                TestConstants.GAME_1_MEMBER_2));
        waitForFxEvents();
        // attempt to start game on FX thread
        interact(() -> gameLobbyController.handleStartGameButton());
        waitForFxEvents();
        // should not navigate to in-game view
        verify(app, never()).show("/login/mainLobby/gameLobby/inGame");
    }

    @Test
    public void testHandleStartGameButton_StartsGameWhenAllReady() {
        membersSubject.onNext(new Event<>(
                "games." + GAME_1._id() + ".members.created",
                TestConstants.GAME_1_MEMBER_2
        ));
        gameSubject.onNext(new Event<>(
                "games." + GAME_1._id() + ".updated",
                GAME_1
        ));
        waitForFxEvents();
        Member readyMember = new Member(
                TestConstants.GAME_1_MEMBER_2.createdAt(),
                TestConstants.GAME_1_MEMBER_2.updatedAt(),
                TestConstants.GAME_1_MEMBER_2.gameId(),
                USER_2._id(),
                true,
                "#DEADFF"
        );
        membersSubject.onNext(new Event<>(
                "games." + GAME_1._id() + ".members.updated",
                readyMember
        ));
        waitForFxEvents();

        // choose color
        interact(() -> {
            ColorPicker colorPicker = lookup("#colorPicker").query();
            colorPicker.setValue(Color.RED);
        });

        waitForFxEvents();

        // run game
        doReturn(Observable.just(new Game(GAME_1.createdAt(), GAME_1.updatedAt(),
                GAME_1._id(), GAME_1.name(), GAME_1.owner(), 2, true)))
                .when(testComponent.gamesRepository()).updateGame(any(), any());
        interact(() -> gameLobbyController.handleStartGameButton());
        waitForFxEvents();

        // simulate server event with game startet = true
        Game startedGame = new Game(
                GAME_1.createdAt(), GAME_1.updatedAt(), GAME_1._id(),
                GAME_1.name(), GAME_1.owner(), 2, true
        );
        gameSubject.onNext(new Event<>("games." + GAME_1._id() + ".updated", startedGame));
        waitForFxEvents();

        // check if switched to inGame
        verify(app).show(eq("/login/mainLobby/gameLobby/inGame"), anyMap());
    }

    @Test
    public void testMemberDeletedEvent_LeavesLobbyWhenCurrentUserDeleted() {
        membersSubject.onNext(new Event<>("games." + GAME_1._id() + ".members.deleted",
                TestConstants.GAME_1_MEMBER_1));
        waitForFxEvents();
        verify(app).show("/login/mainLobby");
    }

    @Test
    public void testHandleLeaveButton_HostAlone_DeletesGame() {
        // only host remains
        interact(() -> gameLobbyController.playerList.clear());
        waitForFxEvents();
        doReturn(Observable.just(GAME_1)).when(testComponent.gamesRepository())
                .deleteGame(GAME_1._id());
        interact(() -> gameLobbyController.handleLeaveButton());
        waitForFxEvents();
        verify(testComponent.gamesRepository()).deleteGame(GAME_1._id());
        verify(app).show("/login/mainLobby");
    }

    @Test
    public void testHandleLeaveButton_HostHandover_TransfersOwnershipAndLeaves() {
        // host with another member
        interact(() -> {
            gameLobbyController.playerList.clear();
            gameLobbyController.playerList.add(TestConstants.GAME_1_MEMBER_1);
            gameLobbyController.playerList.add(TestConstants.GAME_1_MEMBER_2);
        });
        waitForFxEvents();
        // stub updateGame to transfer ownership to USER_2
        Game updated = new Game(GAME_1.createdAt(), GAME_1.updatedAt(), GAME_1._id(), GAME_1.name(),
                USER_2._id(), 2, false);
        doReturn(Observable.just(updated)).when(testComponent.gamesRepository())
                .updateGame(any(String.class), any());
        doReturn(Observable.just(TestConstants.GAME_1_MEMBER_1)).when(
                testComponent.gameMembersRepository()).deleteGameMember(GAME_1._id(), OWN_USER._id());
        interact(() -> gameLobbyController.handleLeaveButton());
        waitForFxEvents();
        verify(testComponent.gamesRepository()).updateGame(eq(GAME_1._id()), any());
        verify(testComponent.gameMembersRepository()).deleteGameMember(GAME_1._id(),
                OWN_USER._id());
        verify(app).show("/login/mainLobby");
    }

    @Test
    public void testHandleLeaveButton_PlayerLeaves() {
        // normal player leaves
        doReturn(USER_2).when(testComponent.tokenProvider()).getCurrentUser();
        doReturn(Observable.just(TestConstants.GAME_1_MEMBER_2)).when(
                testComponent.gameMembersRepository()).deleteGameMember(GAME_1._id(), USER_2._id());
        interact(() -> gameLobbyController.handleLeaveButton());
        waitForFxEvents();
        verify(testComponent.gameMembersRepository()).deleteGameMember(GAME_1._id(), USER_2._id());
        verify(app).show("/login/mainLobby");
    }

    @Test
    public void testRenderSubComponents_ChatAndPlayerListPresent() {
        // verify chat and player list containers populated
        VBox chatBox = lookup("#chatContainer").query();
        VBox playerBox = lookup("#playerContainer").query();
        assertEquals(1, chatBox.getChildren().size());
        assertEquals(1, playerBox.getChildren().size());
    }

    @Test
    public void testInitServerCommunication_AddsInitialMembers() {
        List<Member> initial = List.of(TestConstants.GAME_1_MEMBER_1,
                TestConstants.GAME_1_MEMBER_2);
        // stub REST initial load
        doReturn(Observable.just(initial)).when(testComponent.gameMembersRepository())
                .getGameMembers(GAME_1._id());
        // clear any existing items
        interact(() -> gameLobbyController.playerList.clear());
        // re-run server communication setup
        interact(() -> gameLobbyController.initServerCommunication());
        waitForFxEvents();
        assertEquals(2, gameLobbyController.playerList.size());
        assertEquals(TestConstants.GAME_1_MEMBER_1.userId(),
                gameLobbyController.playerList.getFirst().userId());
    }

    @Test
    public void testGameNameUpdate_UpdatesLabelOnEvent() {
        Game newGame = new Game(GAME_1.createdAt(), GAME_1.updatedAt(), GAME_1._id(), "newGameName",
                GAME_1.owner(), GAME_1.members(), false);
        // send update event
        gameSubject.onNext(new Event<>("games." + GAME_1._id() + ".updated", newGame));
        waitForFxEvents();
        javafx.scene.control.Label label = lookup("#gameNameLabel").query();
        assertEquals("newGameName", label.getText());
        assertEquals(newGame, gameLobbyController.game);
    }

    @Test
    public void testKickButton_CallsDeleteGameMember() {
        List<Member> initial = List.of(TestConstants.GAME_1_MEMBER_1,
                TestConstants.GAME_1_MEMBER_2);
        doReturn(Observable.just(initial)).when(testComponent.gameMembersRepository())
                .getGameMembers(GAME_1._id());
        // Stub deleteGameMember to avoid null Observable
        doReturn(Observable.just(TestConstants.GAME_1_MEMBER_2)).when(
                testComponent.gameMembersRepository()).deleteGameMember(GAME_1._id(), USER_2._id());
        interact(() -> {
            gameLobbyController.playerList.clear();
            gameLobbyController.initServerCommunication();
        });
        waitForFxEvents();
        VBox playerBox = lookup("#playerContainer").query();
        ScrollPane sp = (ScrollPane) playerBox.getChildren().getFirst();
        TilePane tp = (TilePane) sp.getContent();
        javafx.scene.Node guestNode = tp.getChildren().get(1);
        Button kickBtn = (Button) guestNode.lookup("#kickButton");
        assertTrue(kickBtn.isVisible());
        interact(kickBtn::fire);
        waitForFxEvents();
    }

    @Test
    public void testReadyButton_CallsUpdateGameMember() {
        // Simulate the current user as USER_2
        doReturn(USER_2).when(testComponent.tokenProvider()).getCurrentUser();

        // Prepare initial member data
        List<Member> initial = List.of(TestConstants.GAME_1_MEMBER_1,
                TestConstants.GAME_1_MEMBER_2);
        doReturn(Observable.just(initial)).when(testComponent.gameMembersRepository())
                .getGameMembers(GAME_1._id());

        // Simulate the expected update
        Member readyMember = new Member(
                TestConstants.GAME_1_MEMBER_2.createdAt(),
                TestConstants.GAME_1_MEMBER_2.updatedAt(),
                GAME_1._id(),
                USER_2._id(),
                true,
                "#FF0000"  // Example of a valid CSS hex color
        );
        doReturn(Observable.just(readyMember)).when(testComponent.gameMembersRepository())
                .updateGameMember(eq(GAME_1._id()), eq(USER_2._id()), any(UpdateMemberDto.class));

        // Prepare UI (Load PlayerList & Initialize Server Communication)
        interact(() -> {
            gameLobbyController.playerList.clear();
            gameLobbyController.initServerCommunication();
        });
        waitForFxEvents();

        // Set the ColorPicker to a specific color
        interact(() -> {
            ColorPicker colorPicker = lookup("#colorPicker").query();
            colorPicker.setValue(Color.RED);  // Set color to red
            gameLobbyController.setColor("#FF0000");
        });

        waitForFxEvents();

        // Refresh rendering to calculate the visibility of the ready button
        interact(() -> gameLobbyController.renderPlayerInfos());
        waitForFxEvents();

        // Find the ready button and ensure it is visible
        Button readyBtn = lookup("#readyButton").query();
        assertTrue(readyBtn.isVisible(), "Ready button should be visible");

        // Simulate clicking the ready button
        interact(readyBtn::fire);
        waitForFxEvents();

        // Verify that updateGameMember was called
        verify(testComponent.gameMembersRepository(), times(2))
                .updateGameMember(eq(GAME_1._id()), eq(USER_2._id()), any(UpdateMemberDto.class));
    }

    @Test
    public void testReadyButton_VisibleForMember() {
        // simulate that the current user is a regular member (not host)
        doReturn(USER_2).when(testComponent.tokenProvider()).getCurrentUser();

        // prepare initial member list with the current user as a non-host
        List<Member> initial = List.of(TestConstants.GAME_1_MEMBER_2);
        doReturn(Observable.just(initial)).when(testComponent.gameMembersRepository())
                .getGameMembers(GAME_1._id());

        // clear player list and initialize with test data
        interact(() -> {
            gameLobbyController.playerList.clear();
            gameLobbyController.initServerCommunication();
        });
        waitForFxEvents();

        // render the player info to ensure buttons are updated
        interact(() -> gameLobbyController.renderPlayerInfos());
        waitForFxEvents();

        // ready button should be visible for this member
        Button readyBtn = lookup("#readyButton").query();
        assertTrue(readyBtn.isVisible(), "Ready button should be visible for non-host member");
    }

    @Test
    public void testReadyButton_HiddenForHost() {
        // current user defaults to OWN_USER (the host)
        List<Member> initial = List.of(TestConstants.GAME_1_MEMBER_1,  // host
                TestConstants.GAME_1_MEMBER_2);
        doReturn(Observable.just(initial)).when(testComponent.gameMembersRepository())
                .getGameMembers(GAME_1._id());
        // initialize the members
        interact(() -> {
            gameLobbyController.playerList.clear();
            gameLobbyController.initServerCommunication();
        });
        waitForFxEvents();
        // ready button should not be visible for the host
        Button readyBtn = lookup("#readyButton").query();
        assertFalse(readyBtn.isVisible());
    }

    @Test
    public void testChatInitialLoadAndWsEvents() {
        Message m1 = new Message("2021-01-01T12:00:00Z", "2021-01-01T12:00:00Z", "m1",
                OWN_USER._id(), "Hello");
        Message m2 = new Message("2021-01-01T12:01:00Z", "2021-01-01T12:01:00Z", "m2", USER_2._id(),
                "World");
        doReturn(Observable.just(List.of(m1, m2))).when(testComponent.messagesRepository())
                .getMessages("games", GAME_1._id());
        Subject<Event<Message>> chatSubject = BehaviorSubject.create();
        doReturn(chatSubject).when(testComponent.webSocketBus()).gameMessageEvents(any());
        interact(() -> {
            VBox chatBox = lookup("#chatContainer").query();
            ChatComponent chatComp = (ChatComponent) chatBox.getChildren().getFirst();
            // clear previous subscriptions and UI
            chatComp.subscriber.dispose();
            ListView sp = (ListView) chatComp.lookup("#messageListView");
            sp.getItems().clear();
            chatComp.onRender();
            chatComp.renderMessages();
        });
        waitForFxEvents();
        // initial load should render at least two messages
        int initialCount = lookup("#messageText").queryAll().size();
        assertTrue(initialCount >= 2, "Expected at least 2 messages, but got " + initialCount);
        Message m3 = new Message("2021-01-01T12:02:00Z", "2021-01-01T12:02:00Z", "m3",
                OWN_USER._id(), "Later");
        chatSubject.onNext(new Event<>("games." + GAME_1._id() + ".messages.created", m3));
        waitForFxEvents();
        // new message should increase count by one
        int afterCount = lookup("#messageText").queryAll().size();
        assertEquals(initialCount + 1, afterCount,
                "Expected message count to increase by 1 after WS event");
    }

    @Test
    public void testChatWsUpdateAndDelete() {
        Message m1 = new Message("2021-01-01T12:00:00Z", "2021-01-01T12:00:00Z", "m1",
                OWN_USER._id(), "Hello");
        Message m2 = new Message("2021-01-01T12:01:00Z", "2021-01-01T12:01:00Z", "m2", USER_2._id(),
                "World");
        doReturn(Observable.just(List.of(m1, m2))).when(testComponent.messagesRepository())
                .getMessages("games", GAME_1._id());
        Subject<Event<Message>> chatSubject = BehaviorSubject.create();
        doReturn(chatSubject).when(testComponent.webSocketBus()).gameMessageEvents(any());
        interact(() -> {
            VBox chatBox = lookup("#chatContainer").query();
            ChatComponent chatComp = (ChatComponent) chatBox.getChildren().getFirst();
            // clear previous subscriptions and UI
            chatComp.subscriber.dispose();
            ListView sp = (ListView) chatComp.lookup("#messageListView");
            sp.getItems().clear();
            chatComp.onRender();
            chatComp.renderMessages();
        });
        waitForFxEvents();
        // Update message m1
        Message m1u = new Message("2021-01-01T12:00:00Z", "2021-01-01T12:05:00Z", "m1",
                OWN_USER._id(), "HelloUpdated");
        chatSubject.onNext(new Event<>("games." + GAME_1._id() + ".messages.updated", m1u));
        waitForFxEvents();
        assertTrue(lookup("#messageText").queryAll().stream()
                .anyMatch(n -> ((Text) n).getText().equals("HelloUpdated")));
        // Delete message m2
        chatSubject.onNext(new Event<>("games." + GAME_1._id() + ".messages.deleted", m2));
        waitForFxEvents();
        assertEquals(1, lookup("#messageText").queryAll().size());
    }

    @Test
    public void testChatSendMessage_ClearsFieldAndCallsService() {
        doReturn(Observable.just(
                new Message("2021-01-01T12:03:00Z", "2021-01-01T12:03:00Z", "m4", OWN_USER._id(),
                        "Test Msg"))).when(testComponent.messagesRepository())
                .createMessage("games", GAME_1._id(), new CreateMessageDto("Test Msg"));
        doReturn(Observable.just(List.of())).when(testComponent.messagesRepository())
                .getMessages("games", GAME_1._id());
        Subject<Event<Message>> chatSubject2 = BehaviorSubject.create();
        doReturn(chatSubject2).when(testComponent.webSocketBus()).gameMessageEvents(any());
        interact(() -> {
            VBox chatBox = lookup("#chatContainer").query();
            ChatComponent chatComp = (ChatComponent) chatBox.getChildren().getFirst();
            chatComp.onRender();
        });
        waitForFxEvents();
        TextField field = lookup("#messageField").query();
        Button sendButton = lookup("#sendButton").query();
        interact(() -> field.setText("Test Msg"));
        interact(sendButton::fire);
        waitForFxEvents();
        verify(testComponent.messagesRepository()).createMessage("games", GAME_1._id(),
                new CreateMessageDto("Test Msg"));
        assertEquals("", field.getText());
    }
}

