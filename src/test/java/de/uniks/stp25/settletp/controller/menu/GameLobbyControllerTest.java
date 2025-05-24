package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.controller.auth.AvatarPickerComponent;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.ingame.components.ChatMessageComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListItemComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.MessageService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;

import io.reactivex.rxjava3.schedulers.Schedulers;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

import javax.inject.Inject;
import javax.inject.Provider;

import org.fulib.fx.FulibFxApp;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * Test suite for GameLobbyController.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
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
    public static final User OWNER_USER = new User("1", "Matthias", "online", "t1", "t1",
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
    @Mock Subscriber mockSubscriber;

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
    Provider<BurgerMenuComponent> burgerMenuComponentProvider = spyProvider(() -> {
        BurgerMenuComponent b = new BurgerMenuComponent();
        b.app = app;
        b.fx_Scheduler = Schedulers.trampoline();
        // stub listen right here before b.prepare() ever runs:
        when(mockWebSocketClient.listen(anyString(), any()))
                .thenReturn(Observable.never());

        b.webSocketClient = mockWebSocketClient;
        b.subscriber      = mockSubscriber;
        b.statusLabel = new Label();
        b.tokenProvider = mockTokenProvider;
        b.avatarPickerComponentProvider = spyProvider(() -> {
            AvatarPickerComponent a = new AvatarPickerComponent();
            a.previewButton = new Button();
            a.blocker = new Region();
            a.tokenProvider = mockTokenProvider;
            return a;
        });
        return b;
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
                // Initialize GameCache for item
                cc.gameCache = new GameCache(GAME, cc.subscriber, mockWebSocketClient);
                return cc;
            }
        );
        // Initialize GameCache for list component
        c.gameCache = new GameCache(GAME, c.subscriber, mockWebSocketClient);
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
        // Lenient stub for chat: initial message load and WS sync to avoid NPE
        lenient().when(mockMessageService.getMessages(anyString(), eq(GAME._id())))
            .thenReturn(Observable.just(List.of()));
        lenient().when(mockWebSocketClient.listen(
            eq("games." + GAME._id() + ".messages.*.*"), eq(Message.class)
        )).thenReturn(Observable.never());
        // Stub GameCache WebSocket to prevent unhandled subscriptions for Game updates
        // Lenient stub for GameCache WebSocket to prevent unhandled subscriptions for Game updates
        lenient().when(mockWebSocketClient.listen(
            eq("games." + GAME._id() + ".*"), eq(Game.class)
        )).thenReturn(Observable.never());
        // Default stub for Game start and other Game-class WebSocket events
        lenient().when(mockWebSocketClient.listen(anyString(), eq(Game.class)))
            .thenReturn(Observable.never());
        // Default stub for user lookups in player list items to avoid NPE
        lenient().when(mockUserService.getUserById(anyString()))
            .thenReturn(Observable.just(new User("x", "User", "online", "", "", null)));
        // Stub WebSocket for game start events and any Game-class topics
        lenient().when(mockWebSocketClient.listen(anyString(), eq(Game.class)))
            .thenReturn(Observable.never());
        gameLobbyController.burgerMenuComponentProvider = burgerMenuComponentProvider;
    }

    @Test
    public void testInitialMemberLoad() {
        // Arrange
        // Define host and two members
        User user1 = new User("1", "matthias", "online", "", "", null);
        Game game = new Game("t1", "t1", "game1", "TestGame", user1._id(), 0);
        Member m1 = new Member("t1", "t1", "game1", "1", false);
        Member m2 = new Member("t1", "t1", "game1", "2", false);
        // Stub services to no-op

        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of(m1, m2)));
        when(mockTokenProvider.getCurrentUser())
            .thenReturn(user1);
        Message message1 = new Message("t1", "t1", "1", "player1", "Hello World!");
        Message message2 = new Message("t1", "t1", "2", "player2", "Hello Worlddd!");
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

        // prepare controller
        gameLobbyController.game = game;
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();

        // Act
        Platform.runLater(() -> {
            app.show(gameLobbyController);
        });
        waitForFxEvents();

        // Assert
        assertEquals(2, playerList.size());
        assertEquals(m1, playerList.getFirst());
        // Initial state: start button enabled but styled red since not all ready
        Button startBtn = lookup("#startGameButton").queryAs(Button.class);
        assertFalse(startBtn.isDisabled(), "Start Game button should be enabled for host");
        assertTrue(startBtn.getStyle().contains("-fx-background-color: red"),
            "Start Game button should be styled red when not all players are ready");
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
        User moritzUser = new User("m1", "Moritz", "online", "", "", null);
        User hansUser = new User("h1", "Me", "online", "", "", null);
        // Stub member service to avoid NPE in member list
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.never());
        // Stub initial history and new incoming message
        when(mockMessagesRepository.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of(msgMoritz)));
        // Override MessageService to return initial history (override lenient stub)
        when(mockMessageService.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of(msgMoritz)));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(Observable.just(
                new Event<>("games.game1.messages." + msgHans._id() + ".created", msgHans)
            ));
        // Stub user lookups and current user
        // Stub user lookups by sender id (message.sender())
        when(mockUserRepository.getUserById("moritz")).thenReturn(Observable.just(moritzUser));
        when(mockUserRepository.getUserById("hans")).thenReturn(Observable.just(hansUser));
        // Stub userService for ChatMessageComponent to return correct names
        when(mockUserService.getUserById("moritz")).thenReturn(Observable.just(moritzUser));
        when(mockUserService.getUserById("hans")).thenReturn(Observable.just(hansUser));
        when(mockTokenProvider.getCurrentUser()).thenReturn(hansUser);
        // Prepare controller
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.disposables = new Subscriber();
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
        User otherUser = new User("2", "otherUser", "online", "", "", null);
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
        // Stub user lookup to prevent NPE in PlayerListItemComponent fallback
        when(mockUserService.getUserById(anyString()))
            .thenReturn(Observable.just(OWNER_USER));
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();

        // Act: show the lobby
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();

        // Act: click the visible Kick button
        TilePane tilePane = lookup("#itemListPane").queryAs(TilePane.class);
        // Click the Kick button via its fx:id
        clickOn("#kickButton");
        waitForFxEvents();
        waitForFxEvents();

        // Assert: service called to remove the player
        verify(mockGameMembersService).deleteGameMember("game1", "2");
    }

    @Test
    public void testKickMemberServerError() {
        // Arrange: host and another member
        Game game = new Game("t1", "t1", "game1", "TestGame", "owner1", 0);
        gameLobbyController.game = game;
        ObservableList<Member> playerList = FXCollections.observableArrayList();
        Member ownerMember = new Member("t1", "owner1", "game1", "owner1", false);
        Member otherMember = new Member("t2", "player2", "game1", "player2", false);
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of(ownerMember, otherMember)));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.never());
        // Stub delete failure
        when(mockGameMembersService.deleteGameMember("game1", "player2"))
            .thenReturn(Observable.error(new RuntimeException("Server error")));
        // Host user
        User ownerUser = new User("owner1", "Hans", "online", "", "", null);
        when(mockTokenProvider.getCurrentUser()).thenReturn(ownerUser);
        // Stub user lookup to prevent NPE in PlayerListItemComponent fallback
        when(mockUserService.getUserById(anyString()))
            .thenReturn(Observable.just(ownerUser));
        // Stub chat/message streams to avoid NPE in ChatComponent
        when(mockMessageService.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        // Setup controller
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();

        // Act: show the lobby
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Ensure initial load
        assertEquals(2, gameLobbyController.playerList.size());

        // Act: click Kick button
        // Click the Kick button by its fx:id
        clickOn("#kickButton");
        waitForFxEvents();

        // Assert: delete called
        verify(mockGameMembersService).deleteGameMember("game1", "player2");
        // Member remains in list
        assertEquals(2, gameLobbyController.playerList.size());
        // Error popup is displayed with expected message
        DialogPane dialogPane = lookup(".dialog-pane").queryAs(DialogPane.class);
        assertEquals("Unable to kick player due to server error. Please try again.",
            dialogPane.getContentText());
    }

    @Test
    public void testPlayerListRenderingForNonHost() {
        /*
         START: Thomas has joined the “Game 4” lobby as a non-host.
         ACTION: The Game Lobby UI renders for a joined player.
         RESULT:
           - Thomas is displayed at the end of the list.
           - Only Hans’s avatar shows the host crown icon overlay.
           - Each avatar shows a ready-status indicator (green for ready, red for not ready).
           - Each avatar is labeled with its player’s name beneath the icon.
        */
        // Arrange: define game with Hans as owner
        Game game = new Game("t1", "t1", "game1", "TestGame", "Hans", 0);
        gameLobbyController.game = game;
        // Prepare members: Hans (ready), Thomas (not ready)
        Member hansMember = new Member("t1", "t1", "game1", "Hans", true);
        Member thomasMember = new Member("t2", "t2", "game1", "Thomas", false);
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of(hansMember, thomasMember)));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.never());
        // Stub message streams to satisfy chat component
        when(mockMessagesRepository.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        // Stub user lookups for names
        User hansUser = new User("t1", "Hans", "online", "", "", null);
        User thomasUser = new User("t2", "Thomas", "online", "", "", null);
        when(mockUserRepository.getUserById("Hans")).thenReturn(Observable.just(hansUser));
        when(mockUserRepository.getUserById("Thomas")).thenReturn(Observable.just(thomasUser));
        // Stub userService for PlayerListItemComponent to resolve names
        when(mockUserService.getUserById("Hans")).thenReturn(Observable.just(hansUser));
        when(mockUserService.getUserById("Thomas")).thenReturn(Observable.just(thomasUser));
        // Emulate current user as Thomas (non-host)
        when(mockTokenProvider.getCurrentUser()).thenReturn(thomasUser);
        // Inject into controller
        ObservableList<Member> playerList = FXCollections.observableArrayList();
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();
        // Act: show the lobby UI
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Assert: two players in list, with Thomas at end
        assertEquals(2, playerList.size());
        assertEquals(hansMember, playerList.get(0));
        assertEquals(thomasMember, playerList.get(1));
        // Assert: name labels
        Label label1 = lookup("#playerNameLabel").nth(0).queryAs(Label.class);
        Label label2 = lookup("#playerNameLabel").nth(1).queryAs(Label.class);
        assertEquals("Hans", label1.getText());
        assertEquals("Thomas", label2.getText());
        // Assert: host crown visibility
        ImageView hostIcon1 = lookup("#hostIcon").nth(0).queryAs(ImageView.class);
        ImageView hostIcon2 = lookup("#hostIcon").nth(1).queryAs(ImageView.class);
        assertTrue(hostIcon1.isVisible(), "Host icon should be visible for Hans");
        assertFalse(hostIcon2.isVisible(), "Host icon should be hidden for Thomas");
        // Assert: ready-status color in name label style
        assertTrue(label1.getStyle().contains("-fx-text-fill: green"));
        assertTrue(label2.getStyle().contains("-fx-text-fill: red"));
    }

    @Test
    public void testToggleReadyButtonUpdatesStatus() {
        /*
         START: Moritz is in the lobby as a non-host and is initially unready.
         ACTION: Moritz clicks the Ready button.
         RESULT:
           - His name label lights green (ready color).
           - The Ready button text changes to "Unready".
           - The service updateGameMember is called with ready=true.
         CONTINUED ACTION: Moritz clicks Unready.
         RESULT:
           - His name label lights red (unready color).
           - The button text changes back to "Ready".
           - The service updateGameMember is called with ready=false.
         */
        // Arrange
        Game game = new Game("t1", "t1", "game1", "Game4", "owner", 0);
        gameLobbyController.game = game;
        Member moritz = new Member("t1", "t1", "game1", "moritz", false);
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of(moritz)));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.never());
        when(mockMessagesRepository.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        User moritzUser = new User("moritz", "Moritz", "online", "", "", null);
        when(mockUserRepository.getUserById("moritz")).thenReturn(Observable.just(moritzUser));
        when(mockTokenProvider.getCurrentUser()).thenReturn(moritzUser);
        // Stub updateGameMember calls
        Member moritzReady = new Member("t1", "t1", "game1", "moritz", true);
        Member moritzUnready = new Member("t1", "t1", "game1", "moritz", false);
        when(mockGameMembersService.updateGameMember(eq("game1"), eq("moritz"),
            eq(new UpdateMemberDto(true))))
            .thenReturn(Observable.just(moritzReady));
        when(mockGameMembersService.updateGameMember(eq("game1"), eq("moritz"),
            eq(new UpdateMemberDto(false))))
            .thenReturn(Observable.just(moritzUnready));
        // Inject dependencies
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();
        // Act: show lobby
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Initial state: unready
        Button readyBtn = lookup("#readyButton").queryButton();
        Label nameLabel = lookup("#playerNameLabel").queryAs(Label.class);
        assertEquals("Ready", readyBtn.getText());
        assertTrue(nameLabel.getStyle().contains("-fx-text-fill: red"),
            "Initial label should be red/unready");
        // Click to ready via fx:id
        clickOn("#readyButton");
        waitForFxEvents();
        verify(mockGameMembersService).updateGameMember("game1", "moritz",
            new UpdateMemberDto(true));
        // Re-query UI nodes after state change
        readyBtn = lookup("#readyButton").queryButton();
        nameLabel = lookup("#playerNameLabel").queryAs(Label.class);
        assertEquals("Unready", readyBtn.getText(), "Button should toggle to Unready");
        assertTrue(nameLabel.getStyle().contains("-fx-text-fill: green"),
            "Label should turn green/ready");
        // Click to unready via fx:id
        clickOn("#readyButton");
        waitForFxEvents();
        verify(mockGameMembersService).updateGameMember("game1", "moritz",
            new UpdateMemberDto(false));
        // Re-query UI nodes after second toggle
        readyBtn = lookup("#readyButton").queryButton();
        nameLabel = lookup("#playerNameLabel").queryAs(Label.class);
        assertEquals("Ready", readyBtn.getText(), "Button should toggle back to Ready");
        assertTrue(nameLabel.getStyle().contains("-fx-text-fill: red"),
            "Label should turn red/unready");
    }

    @Test
    public void testReadyButtonUpdatesPlayerList() {
        /*
         START: Moritz is Player in the Game Lobby. He is in the "unready" state.
         ACTION: Moritz clicks the "Ready" button.
         RESULT:
           - His name box lights up in the ready color.
           - The Ready button text changes to "Unready".
           - The playerList is updated: Moritz.ready == true.
         CONTINUED ACTION: Moritz clicks the "Unready" button.
         RESULT:
           - His name box lights up in the unready color.
           - The Unready button text changes back to "Ready".
           - The playerList is updated: Moritz.ready == false.
        */
        // Arrange
        Game game = new Game("t1", "t1", "game1", "Game4", "owner", 0);
        gameLobbyController.game = game;
        Member moritz = new Member("t1", "t1", "game1", "moritz", false);
        Member moritzReady = new Member("t1", "t1", "game1", "moritz", true);
        Member moritzUnready = new Member("t1", "t1", "game1", "moritz", false);
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of(moritz)));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.never());
        when(mockMessagesRepository.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        User moritzUser = new User("moritz", "Moritz", "online", "", "", null);
        when(mockUserRepository.getUserById("moritz")).thenReturn(Observable.just(moritzUser));
        when(mockTokenProvider.getCurrentUser()).thenReturn(moritzUser);
        when(mockGameMembersService.updateGameMember(eq("game1"), eq("moritz"),
            eq(new UpdateMemberDto(true))))
            .thenReturn(Observable.just(moritzReady));
        when(mockGameMembersService.updateGameMember(eq("game1"), eq("moritz"),
            eq(new UpdateMemberDto(false))))
            .thenReturn(Observable.just(moritzUnready));
        // Inject dependencies
        ObservableList<Member> list = FXCollections.observableArrayList();
        gameLobbyController.playerList = list;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();
        // Act: show lobby UI
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Assert initial state in list
        assertEquals(1, list.size());
        assertFalse(list.get(0).ready(), "Initially unready");
        // Click Ready
        clickOn("#readyButton");
        waitForFxEvents();
        // Assert playerList updated to ready
        assertTrue(list.get(0).ready(), "Player should be marked ready");
        // Click Unready
        clickOn("#readyButton");
        waitForFxEvents();
        // Assert playerList updated to unready
        assertFalse(list.get(0).ready(), "Player should be marked unready");
    }

    @Test
    public void testHostStartGameNavigatesToInGame() {
        /*
         START: Hans is host in the Game Lobby for “Game4.” All joined players have clicked "Ready".
         ACTION: Hans clicks the "Start Game" button.
         RESULT:
           - The lobby closes and in-game view is shown.
        */
        // Arrange
        Game game = new Game("t1", "t1", "game4", "Game4", "hans", 2);
        gameLobbyController.game = game;
        ObservableList<Member> playerList = FXCollections.observableArrayList(
            new Member("t1", "t1", "game4", "hans", true),
            new Member("t2", "t2", "game4", "moritz", true)
        );
        gameLobbyController.playerList = playerList;
        // Stub initial member load to no-op (playerList already set)
        when(mockGameMembersService.getGameMembers("game4"))
            .thenReturn(Observable.just(List.of()));
        // Stub WebSocket member updates to none
        when(mockWebSocketClient.listen("games.game4.members.*.*", Member.class))
            .thenReturn(Observable.never());
        // Stub chat streams
        when(mockMessagesRepository.getMessages("games", "game4"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game4.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        when(mockTokenProvider.getCurrentUser()).thenReturn(
            new User("hans", "Hans", "online", "", "", null));
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.disposables = new Subscriber();
        gameLobbyController.webSocketClient = mockWebSocketClient;
        // Act: show lobby UI
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Click start
        clickOn("#startGameButton");
        waitForFxEvents();
        // Assert: InGameView displayed
        Label inGameLabel = lookup("#inGameLabel").queryAs(Label.class);
        assertEquals("In Game Screen", inGameLabel.getText());
    }

    @Test
    public void testNonHostReceivesStartEventNavigatesToInGame() {
        /*
         START: Moritz joins lobby as non-host.
         ACTION: Server emits start event on WebSocket.
         RESULT:
           - Moritz's client navigates to in-game view.
        */
        // Arrange
        Game game = new Game("t1", "t1", "game4", "Game4", "hans", 2);
        gameLobbyController.game = game;
        ObservableList<Member> playerList = FXCollections.observableArrayList(
            new Member("t1", "t1", "game4", "hans", true),
            new Member("t2", "t2", "game4", "moritz", true)
        );
        gameLobbyController.playerList = playerList;
        // Stub initial member load to no-op (playerList already set)
        when(mockGameMembersService.getGameMembers("game4"))
            .thenReturn(Observable.just(List.of()));
        // Stub WebSocket member updates to none
        when(mockWebSocketClient.listen("games.game4.members.*.*", Member.class))
            .thenReturn(Observable.never());
        // Stub chat streams
        when(mockMessagesRepository.getMessages("games", "game4"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game4.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        when(mockTokenProvider.getCurrentUser()).thenReturn(
            new User("moritz", "Moritz", "online", "", "", null));
        gameLobbyController.tokenProvider = mockTokenProvider;
        // Stub start event
        when(mockWebSocketClient.listen("games." + game._id() + ".started", Game.class))
            .thenReturn(Observable.just(new Event<>("games." + game._id() + ".started", game)));
        gameLobbyController.disposables = new Subscriber();
        gameLobbyController.webSocketClient = mockWebSocketClient;
        // Act: show lobby UI and process events
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Assert: InGameView displayed
        Label inGameLabel = lookup("#inGameLabel").queryAs(Label.class);
        assertEquals("In Game Screen", inGameLabel.getText());
    }

    @Test
    public void testHostCannotStartUntilAllReady() {
        /*
         START: Hans is host in the Game Lobby, but some players are not ready.
         ACTION: Hans clicks the "Start Game" button.
         RESULT:
           - A text appears below: "Cannot start until all players are ready."
           - The lobby remains open (no navigation to in-game).
        */
        // Arrange: game with host and two players, one unready
        Game game = new Game("t1", "t1", "game4", "Game4", "hans", 2);
        Member hans = new Member("t1", "t1", "game4", "hans", true);
        Member moritz = new Member("t2", "t2", "game4", "moritz", true);
        Member thomas = new Member("t3", "t3", "game4", "thomas", false);
        // Stub initial member load to no-op (we manually initialize playerList)
        when(mockGameMembersService.getGameMembers("game4"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game4.members.*.*", Member.class))
            .thenReturn(Observable.never());
        when(mockMessagesRepository.getMessages("games", "game4"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game4.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        User hansUser = new User("hans", "Hans", "online", "", "", null);
        when(mockUserRepository.getUserById(anyString()))
            .thenReturn(Observable.just(hansUser));
        when(mockUserService.getUserById(anyString()))
            .thenReturn(Observable.just(hansUser));
        when(mockTokenProvider.getCurrentUser()).thenReturn(hansUser);
        // Prepare controller
        gameLobbyController.game = game;
        gameLobbyController.playerList = FXCollections.observableArrayList(hans, moritz, thomas);
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();

        // Act: show lobby and click start via programmatic fire
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        Button startBtn = lookup("#startGameButton").queryAs(Button.class);
        // Ensure button is enabled to allow firing
        assertFalse(startBtn.isDisabled(), "Start button should be enabled even if not all ready");
        Platform.runLater(startBtn::fire);
        waitForFxEvents();
        // Assert: error label is shown with expected text
        Label errorLabel = lookup("#readyErrorLabel").queryAs(Label.class);
        assertTrue(errorLabel.isVisible(), "Error label should be visible");
        assertEquals("Cannot start until all players are ready.", errorLabel.getText());
        // Ensure we remain in lobby: Game name label present
        Label gameLabel = lookup("#gameNameLabel").queryAs(Label.class);
        assertEquals("Game4", gameLabel.getText());
    }

    @Test
    public void testLeaveRemovesMemberFromPlayerList() {
        /*
         User Story:
         Start: Thomas is a joined player (non-host) in the Game 4 lobby alongside host Hans and Moritz. The “Leave” button is visible.
         Action: Thomas clicks the “Leave” button.
         Result:
           - Thomas is removed from the lobby; his avatar, name and ready indicator disappear for all remaining players.
           - Hans and Moritz continue in the lobby with updated player count.
           - The Games List in the Lobby is accordingly updated for everyone in real time.
        */
        // Arrange: game and three members
        Game game = new Game("t1", "t1", "game4", "Game4", "hans", 0);
        Member hansMember = new Member("t1", "t1", "game4", "hans", false);
        Member thomasMember = new Member("t1", "t1", "game4", "thomas", false);
        Member moritzMember = new Member("t1", "t1", "game4", "moritz", false);
        when(mockGameMembersService.getGameMembers("game4"))
            .thenReturn(Observable.just(List.of(hansMember, thomasMember, moritzMember)));
        // Simulate deletion via WebSocket when Thomas leaves
        when(mockWebSocketClient.listen("games.game4.members.*.*", Member.class))
            .thenReturn(Observable.just(
                new Event<>("games.game4.members.thomas.deleted", thomasMember)
            ));
        // Stub other streams to avoid NPE
        when(mockWebSocketClient.listen("games.game4.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        when(mockWebSocketClient.listen("games.game4.*", Game.class))
            .thenReturn(Observable.never());
        when(mockMessageService.getMessages(anyString(), anyString()))
            .thenReturn(Observable.just(List.of()));
        when(mockUserRepository.getUserById(anyString()))
            .thenReturn(Observable.just(new User("x", "", "", "", "", null)));
        // Current user is Hans (host)
        User hansUser = new User("hans", "Hans", "online", "", "", null);
        when(mockTokenProvider.getCurrentUser()).thenReturn(hansUser);
        // Inject into controller
        gameLobbyController.game = game;
        gameLobbyController.playerList = FXCollections.observableArrayList();
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();
        // Act: show lobby UI and process events
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Assert: Thomas removed, only Hans and Moritz remain
        assertEquals(2, gameLobbyController.playerList.size());
        assertTrue(gameLobbyController.playerList.stream()
            .anyMatch(m -> m.userId().equals("hans")), "Hans should remain");
        assertTrue(gameLobbyController.playerList.stream()
            .anyMatch(m -> m.userId().equals("moritz")), "Moritz should remain");
    }

    @Test
    public void testHostLeavePromotesNewHost() {
        /*
         User Story:
         Start: Hans is the host in the Game 4 lobby with players Moritz and Thomas. The "Leave" button is visible.
         Action: Hans clicks the "Leave" button, causing his client to exit the lobby.
         Result:
           - Hans is removed from the lobby; his avatar, name and status disappear for all remaining players.
           - One of the remaining players (Moritz) is promoted to host — their avatar gains the host crown overlay and the "Start Game" button appears for them.
           - The new host sees host controls (kick on Thomas); no ready buttons are visible for his own item.
        */
        // Arrange: initial game and members
        Game game = new Game("t1", "t1", "game4", "Game4", "hans", 0);
        Member hans = new Member("t1", "t1", "game4", "hans", false);
        Member moritz = new Member("t1", "t1", "game4", "moritz", false);
        Member thomas = new Member("t1", "t1", "game4", "thomas", false);
        when(mockGameMembersService.getGameMembers("game4"))
            .thenReturn(Observable.just(List.of(hans, moritz, thomas)));
        // Member deletion event for Hans
        when(mockWebSocketClient.listen("games.game4.members.*.*", Member.class))
            .thenReturn(Observable.just(new Event<>("games.game4.members.hans.deleted", hans)));
        // Game update event promoting Moritz to host
        Game updated = new Game("t1", "t1", "game4", "Game4", "moritz", 0);
        when(mockWebSocketClient.listen("games.game4.*", Game.class))
            .thenReturn(Observable.just(new Event<>("games.game4.updated", updated)));
        // Stub other streams
        when(mockWebSocketClient.listen("games.game4.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        when(mockMessageService.getMessages(anyString(), anyString()))
            .thenReturn(Observable.just(List.of()));
        when(mockUserRepository.getUserById(anyString()))
            .thenReturn(Observable.just(new User("x", "", "", "", "", null)));
        // Moritz is current user (new host)
        User moritzUser = new User("moritz", "Moritz", "online", "", "", null);
        when(mockTokenProvider.getCurrentUser()).thenReturn(moritzUser);
        // Inject into controller
        gameLobbyController.game = game;
        gameLobbyController.playerList = FXCollections.observableArrayList();
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.disposables = new Subscriber();
        // Act: show lobby and process events
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Assert: Hans removed; only Moritz and Thomas remain
        assertEquals(2, gameLobbyController.playerList.size());
        // Start button visible for host
        assertTrue(lookup("#startGameButton").queryButton().isVisible());
        // Host crown: Moritz at index 0
        ImageView hostIconMoritz = lookup("#hostIcon").nth(0).queryAs(ImageView.class);
        ImageView hostIconThomas = lookup("#hostIcon").nth(1).queryAs(ImageView.class);
        assertTrue(hostIconMoritz.isVisible(), "Moritz should be the new host");
        assertFalse(hostIconThomas.isVisible(), "Thomas should not be host");
        // Kick button visible on Thomas for host
        Button kickThomas = lookup("#kickButton").nth(1).queryButton();
        assertTrue(kickThomas.isVisible(), "Host should see kick button for other players");
        // No ready buttons are visible (host items have no ready toggle)
        // The readyButton nodes still exist but should all be hidden
        assertTrue(
            lookup("#readyButton").queryAll()
                .stream()
                .allMatch(node -> !node.isVisible()),
            "No ready buttons should be visible for the new host scenario"
        );
    }
}