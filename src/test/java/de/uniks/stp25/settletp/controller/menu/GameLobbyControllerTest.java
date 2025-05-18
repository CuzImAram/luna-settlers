package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.ingame.components.ChatMessageComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListItemComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.MessageService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javax.inject.Provider;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Test suite for GameLobbyController.
 */
@ExtendWith(MockitoExtension.class)
public class GameLobbyControllerTest extends ControllerTest {

    public static final AppLogger log = AppLogger.of(GameLobbyControllerTest.class);
    public static final Game GAME = new Game(
        "t1",
        "t1",
        "game1",
        "TestGame",
        "owner1",
        0
    );
    public static final Member MEMBER = new Member(
        "t1",
        "t1",
        "game1",
        "1",
        false
    );
    public static final User OWNER_USER = new User("1", "Matthias", "online", List.of(), "t1", "t1",
        null);

    @Mock
    MessagesRepository mockMessagesRepository;
    @Mock
    UserRepository mockUserRepository;

    @Spy
    @InjectMocks
    MessageService mockMessageService;
    @Spy
    @InjectMocks
    UserService mockUserService;

    ObservableList<Member> playerList = FXCollections.observableArrayList();

    @Mock
    GameMembersService mockGameMembersService;
    @Mock
    WebSocketClient mockWebSocketClient;
    @Mock
    TokenProvider mockTokenProvider;

    @Spy
    Provider<ChatComponent> chatComponentProvider
        = spyProvider(() -> {
        // Create ChatComponent und inject die nötigen Felder
        ChatComponent c = new ChatComponent();
        c.fxFor = new FxFor(app);
        c.subscriber = new Subscriber();
        c.messageComponentProvider = spyProvider(
            () -> {
                ChatMessageComponent cc = new ChatMessageComponent();
                cc.subscriber = new Subscriber();
                cc.tokenProvider = mockTokenProvider;
                cc.userService = mockUserService;
                cc.message = new Message("", "", "1", "matthias", "Hallo Welt!");
                return cc;
            }
        );
        c.messageService = mockMessageService;
        c.webSocketClient = mockWebSocketClient;
        return c;
    });
    @Spy
    Provider<GameLobbyPlayerListComponent> playerListComponentProvider
        = spyProvider(() -> {
        GameLobbyPlayerListComponent c = new GameLobbyPlayerListComponent();
        c.fxFor = new FxFor(app);
        c.subscriber = new Subscriber();
        c.gameMembersService = mockGameMembersService;
        c.tokenProvider = mockTokenProvider;
        c.playerList = playerList;
        c.playerListItemComponentProvider = spyProvider(
            () -> {
                GameLobbyPlayerListItemComponent cc = new GameLobbyPlayerListItemComponent();
                cc.subscriber = new Subscriber();
                cc.tokenProvider = mockTokenProvider;
                cc.userService = mockUserService;
                cc.webSocketClient = mockWebSocketClient;
                cc.gameMembersService = mockGameMembersService;
                cc.member = new Member("", "", "game1", "player1", false);
                cc.game = GAME;
                return cc;
            }
        );
        c.game = GAME;
        return c;
    });

    @InjectMocks
    GameLobbyController gameLobbyController;

    @BeforeEach
    public void init() {
        // Hier injizieren wir die Sub-Component-Provider in den Controller,
        // weil Dagger das im Test nicht automatisch macht:
        gameLobbyController.chatComponentProvider = chatComponentProvider;
        gameLobbyController.playerListComponentProvider = playerListComponentProvider;
    }

    @Test
    public void testInitialMemberLoad() {
        // Arrange
        Game game = new Game("t1", "t1", "game1", "TestGame", "owner1", 0);
        Member m1 = MEMBER;
        Member m2 = new Member("t1", "t1", "game1", "2", false);
        User user1 = new User("1", "matthias", "online", List.of(), "", "", null);
        Message message1 = new Message("t1", "t1", "1", "player1", "Hello World!");
        Message message2 = new Message("t1", "t1", "2", "player2", "Hello Worlddd!");
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of(m1)));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.just(new Event<Member>("games.game1.members.2.created", m2)));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(
                Observable.just(new Event<Message>("games.game1.messages.2.created", message2)));
        when(mockMessagesRepository.getMessages(any(), anyString()))
            .thenReturn(Observable.just(List.of(message1)));
        when(mockUserRepository.getUserById(any()))
            .thenReturn(Observable.just(user1));
        when(mockTokenProvider.getCurrentUser())
            .thenReturn(user1);
        /*
        when(mockMessageService.getMessages("games", anyString()))
            .thenReturn(Observable.just(List.of(message1)));

         */

        // Controller vorbereiten
        gameLobbyController.game = game;
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.subscriber = new Subscriber();

        // Act
        Platform.runLater(() -> {
            app.show(gameLobbyController);
        });
        waitForFxEvents();

        // Assert
        assertEquals(2, playerList.size());
        assertEquals(m1, playerList.getFirst());
        assertTrue(lookup("#startGameButton").queryButton().isDisabled());
    }

    @Test
    public void testChatRendersConversationHistoryAndNewMessages() {
        /*
         * User story:
         * As Hans in the Game Lobby,
         * When he opens the chat panel,
         * And there is an existing message from Moritz ("damnnnnnn :-)"),
         * And a new incoming message from himself ("lol"),
         * Then the chat UI should render both messages in order,
         * Each message bubble displaying the sender's name above the text
         * ("Moritz" above "damnnnnnn :-)", "Me" above "lol").
         */
        // Arrange
        Game game = GAME;
        gameLobbyController.game = game;
        // Prepare messages
        Message msgMoritz = new Message("t1", "t1", "m1", "moritz", "damnnnnnn :-)");
        Message msgHans = new Message("t1", "t1", "h1", "hans", "lol");
        // Prepare users
        User moritzUser = new User("m1", "Moritz", "online", List.of(), "", "", null);
        User hansUser = new User("h1", "Me", "online", List.of(), "", "", null);
        // Stub member service to avoid NPE in member list
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.never());
        // Stub initial history and new incoming message
        when(mockMessagesRepository.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of(msgMoritz)));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(Observable.just(
                new Event<Message>("games.game1.messages." + msgHans._id() + ".created", msgHans)
            ));
        // Stub user lookups and current user
        // Stub user lookups by sender id (message.sender())
        when(mockUserRepository.getUserById("moritz")).thenReturn(Observable.just(moritzUser));
        when(mockUserRepository.getUserById("hans")).thenReturn(Observable.just(hansUser));
        when(mockTokenProvider.getCurrentUser()).thenReturn(hansUser);
        // Prepare controller
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.subscriber = new Subscriber();
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        // Act: show the lobby which includes the chat
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Assert: both messages are rendered with correct sender names
        VBox pane = lookup("#messageListPane").queryAs(VBox.class);
        assertEquals(2, pane.getChildren().size());
        Label firstSender = lookup("#senderLabel").nth(0).queryAs(Label.class);
        Text firstText = lookup("#messageText").nth(0).queryAs(Text.class);
        assertEquals("Moritz", firstSender.getText());
        assertEquals("damnnnnnn :-)", firstText.getText());
        Label secondSender = lookup("#senderLabel").nth(1).queryAs(Label.class);
        Text secondText = lookup("#messageText").nth(1).queryAs(Text.class);
        assertEquals("Me", secondSender.getText());
        assertEquals("lol", secondText.getText());
    }

    @Test
    public void testKickMember() {
        // Arrange: host kicks another player
        Game game = new Game("t1", "t1", "game1", "TestGame", "1", 0);
        gameLobbyController.game = game;
        ObservableList<Member> playerList = FXCollections.observableArrayList();
        Member otherMember = new Member("t2", "t2", "game1", "2", false);
        User otherUser = new User("2", "otherUser", "online", List.of(), "", "", null);
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of(MEMBER, otherMember)));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.never());
        when(mockMessagesRepository.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        when(mockTokenProvider.getCurrentUser()).thenReturn(OWNER_USER);
        when(mockGameMembersService.deleteGameMember("game1", "2"))
            .thenReturn(Observable.just(otherMember));
        when(mockUserRepository.getUserById("1"))
            .thenReturn(Observable.just(OWNER_USER));
        when(mockUserRepository.getUserById("2"))
            .thenReturn(Observable.just(otherUser));
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.subscriber = new Subscriber();

        // Act: show the lobby
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();

        // Act: click the visible Kick button
        TilePane tilePane = lookup("#itemListPane").queryAs(TilePane.class);
        Button kickButton = (Button) tilePane.getChildren().get(1).lookup("#kickButton");
        assert kickButton != null;
        clickOn(kickButton);
        waitForFxEvents();
        waitForFxEvents();

        // Assert: service called to remove the player
        verify(mockGameMembersService).deleteGameMember("game1", "2");
    }
}