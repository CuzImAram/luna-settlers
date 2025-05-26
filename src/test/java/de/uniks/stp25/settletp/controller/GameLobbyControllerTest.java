package de.uniks.stp25.settletp.controller;


import static de.uniks.stp25.settletp.controller.TestConstants.GAME_1;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.menu.GameLobbyController;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.services.GameCache;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import java.util.List;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class GameLobbyControllerTest extends ControllerTest {

    protected GameLobbyController gameLobbyController;

    public Subject<Event<Game>> gameSubject = BehaviorSubject.create();
    public Subject<Event<List<Member>>> membersSubject = BehaviorSubject.create();
    public Subject<Event<List<Message>>> messagesSubject = BehaviorSubject.create();
    public Subject<Event<Game>> gameStartedSubject = BehaviorSubject.create();
    public Subject<Event<List<User>>> usersSubject = BehaviorSubject.create();
    public Subject<Event<List<Friend>>> friendsSubject = BehaviorSubject.create();
    public Subject<Event<Message>> groupMessageSubject = BehaviorSubject.create();
    public Subject<Event<User>> ownUserSubject = BehaviorSubject.create();


    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        this.gameLobbyController = testComponent.gameLobbyController().get();
        gameLobbyController.game = GAME_1;
        // MOCKS
        doReturn(Observable.never())
            .when(testComponent.gameMembersRepository()).getGameMembers(any());
        doReturn(OWN_USER)
            .when(testComponent.tokenProvider()).getCurrentUser();
        doReturn(Observable.just(OWN_USER))
            .when(testComponent.userRepository())
            .getUserById(OWN_USER._id());
        doReturn(Observable.never())
            .when(testComponent.messagesRepository()).getMessages(any(), any());
        doReturn(Observable.just(List.of(OWN_USER, USER_2)))
            .when(testComponent.userRepository()).getUsers();
        doReturn(Observable.never())
            .when(testComponent.friendsRepository()).getFriends(any(), any());

        // MOCK WEBSOCKET
        doReturn(gameSubject).
            when(testComponent.webSocketClient())
            .listen("games." + GAME_1._id() + ".*", Game.class);
        doReturn(membersSubject)
            .when(testComponent.webSocketClient())
            .listen("games." + GAME_1._id() + ".members.*.*", Member.class);
        doReturn(messagesSubject)
            .when(testComponent.webSocketClient())
            .listen("games." + GAME_1._id() + ".messages.*.*", Message.class);
        doReturn(gameStartedSubject)
            .when(testComponent.webSocketClient())
            .listen("games." + GAME_1._id() + ".started", Game.class);
        doReturn(usersSubject)
            .when(testComponent.webSocketClient())
            .listen("users.*.*", User.class);
        doReturn(friendsSubject)
            .when(testComponent.webSocketClient())
            .listen("users.*.friends.*.*", Friend.class);
        doReturn(groupMessageSubject)
            .when(testComponent.webSocketClient())
            .listen("groups.*.messages.*.created", Message.class);
        doReturn(ownUserSubject)
            .when(testComponent.webSocketClient())
            .listen("users." + OWN_USER._id() + ".updated", User.class);

        gameLobbyController.gameCache = new GameCache(
            GAME_1,
            gameLobbyController.disposables,
            gameLobbyController.webSocketClient);
        app.show(this.gameLobbyController);
        // prevent real navigation calls to show(String) during tests (lenient stub)
        lenient().doReturn(null).when(app).show(any(String.class));
    }

    @Test
    public void test() {
        assertEquals("Luna Settlers", stage.getTitle());
    }

    @Test
    public void testMemberCreatedEventAddsMemberAndUpdatesStartButton() {
        // initially no members
        assertEquals(0, gameLobbyController.playerList.size());
        // simulate new member joining (not ready)
        ((Subject) membersSubject).onNext(new Event<>(
            "games." + GAME_1._id() + ".members.created",
            TestConstants.GAME_1_MEMBER_2
        ));
        waitForFxEvents();
        // list should contain the new member
        assertEquals(1, gameLobbyController.playerList.size());
        assertEquals(USER_2._id(), gameLobbyController.playerList.get(0).userId());
    }

    @Test
    public void testHandleStartGameButton_ShowsErrorWhenNotAllReady() {
        // add a not-ready member
        ((Subject) membersSubject).onNext(new Event<>(
            "games." + GAME_1._id() + ".members.created",
            TestConstants.GAME_1_MEMBER_2
        ));
        waitForFxEvents();
        // attempt to start game on FX thread
        interact(() -> gameLobbyController.handleStartGameButton());
        waitForFxEvents();
        // should not navigate to in-game view
        verify(app, never()).show("/login/mainLobby/gameLobby/inGame");
    }

    @Test
    public void testHandleStartGameButton_StartsGameWhenAllReady() {
        ((Subject) membersSubject).onNext(new Event<>(
            "games." + GAME_1._id() + ".members.created",
            TestConstants.GAME_1_MEMBER_2
        ));
        waitForFxEvents();
        Member readyMember = new Member(
            TestConstants.GAME_1_MEMBER_2.createdAt(),
            TestConstants.GAME_1_MEMBER_2.updatedAt(),
            TestConstants.GAME_1_MEMBER_2.gameId(),
            USER_2._id(),
            true
        );
        ((Subject) membersSubject).onNext(new Event<>(
            "games." + GAME_1._id() + ".members.updated",
            readyMember
        ));
        waitForFxEvents();
        // start game on FX thread
        interact(() -> gameLobbyController.handleStartGameButton());
        waitForFxEvents();
        verify(app).show("/login/mainLobby/gameLobby/inGame");
    }

    @Test
    public void testGameStartedEvent_NavigatesToInGame() {
        gameStartedSubject.onNext(new Event<>(
            "games." + GAME_1._id() + ".started",
            GAME_1
        ));
        waitForFxEvents();
        verify(app).show("/login/mainLobby/gameLobby/inGame");
    }

    @Test
    public void testMemberDeletedEvent_LeavesLobbyWhenCurrentUserDeleted() {
        ((Subject) membersSubject).onNext(new Event<>(
            "games." + GAME_1._id() + ".members.deleted",
            TestConstants.GAME_1_MEMBER_1
        ));
        waitForFxEvents();
        verify(app).show("/login/mainLobby");
    }

    @Test
    public void testHandleLeaveButton_HostAlone_DeletesGame() {
        // only host remains
        interact(() -> gameLobbyController.playerList.clear());
        waitForFxEvents();
        doReturn(Observable.just(GAME_1))
            .when(testComponent.gamesRepository()).deleteGame(GAME_1._id());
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
            USER_2._id(), 2);
        doReturn(Observable.just(updated))
            .when(testComponent.gamesRepository())
            .updateGame(any(String.class), any());
        doReturn(Observable.just(TestConstants.GAME_1_MEMBER_1))
            .when(testComponent.gameMembersRepository())
            .deleteGameMember(GAME_1._id(), OWN_USER._id());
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
        doReturn(Observable.just(TestConstants.GAME_1_MEMBER_2))
            .when(testComponent.gameMembersRepository())
            .deleteGameMember(GAME_1._id(), USER_2._id());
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
        assertEquals(3, playerBox.getChildren().size());
    }

    @Test
    public void testInitServerCommunication_AddsInitialMembers() {
        List<Member> initial = List.of(TestConstants.GAME_1_MEMBER_1,
            TestConstants.GAME_1_MEMBER_2);
        // stub REST initial load
        doReturn(Observable.just(initial))
            .when(testComponent.gameMembersRepository())
            .getGameMembers(GAME_1._id());
        // clear any existing items
        interact(() -> gameLobbyController.playerList.clear());
        // re-run server communication setup
        interact(() -> gameLobbyController.initServerCommunication());
        waitForFxEvents();
        assertEquals(2, gameLobbyController.playerList.size());
        assertEquals(TestConstants.GAME_1_MEMBER_1.userId(),
            gameLobbyController.playerList.get(0).userId());
    }

    @Test
    public void testGameNameUpdate_UpdatesLabelOnEvent() {
        Game newGame = new Game(
            GAME_1.createdAt(), GAME_1.updatedAt(), GAME_1._id(),
            "newGameName", GAME_1.owner(), GAME_1.members()
        );
        // send update event
        gameSubject.onNext(new Event<>(
            "games." + GAME_1._id() + ".updated", newGame
        ));
        waitForFxEvents();
        javafx.scene.control.Label label = lookup("#gameNameLabel").query();
        assertEquals("newGameName", label.getText());
        assertEquals(newGame, gameLobbyController.game);
    }
}