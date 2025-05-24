package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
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
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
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
        gameLobbyController.burgerMenuComponentProvider = burgerMenuComponentProvider;
    }

    @Test
    public void testInitialMemberLoad() {
        // Arrange
        Game game = new Game("t1", "t1", "game1", "TestGame", "owner1", 0);
        Member m1 = MEMBER;
        Member m2 = new Member("t1", "t1", "game1", "2", false);
        User user1 = new User("1", "matthias", "online", "", "", null);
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
        User moritzUser = new User("m1", "Moritz", "online",  "", "", null);
        User hansUser = new User("h1", "Me", "online",  "", "", null);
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
        User otherUser = new User("2", "otherUser", "online",  "", "", null);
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
        when(mockUserRepository.getUserById("owner1"))
            .thenReturn(
                Observable.just(new User("owner1", "Hans", "online", "", "", null)));
        when(mockUserRepository.getUserById("player2"))
            .thenReturn(
                Observable.just(new User("player2", "Moritz", "online","", "", null)));
        // Stub delete failure
        when(mockGameMembersService.deleteGameMember("game1", "player2"))
            .thenReturn(Observable.error(new RuntimeException("Server error")));
        // Stub chat/message streams to avoid NPE
        when(mockMessagesRepository.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of()));
        when(mockWebSocketClient.listen("games.game1.messages.*.*", Message.class))
            .thenReturn(Observable.never());
        // Host user
        User ownerUser = new User("owner1", "Hans", "online", "", "", null);
        when(mockTokenProvider.getCurrentUser()).thenReturn(ownerUser);
        // Setup controller
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.subscriber = new Subscriber();

        // Act: show the lobby
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Ensure initial load
        assertEquals(2, gameLobbyController.playerList.size());

        // Act: click Kick button
        Button kickButton = lookup(
            node -> node instanceof Button
                && "Kick".equals(((Button) node).getText())
                && node.isVisible()
        ).queryButton();
        clickOn(kickButton);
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
        User hansUser = new User("t1", "Hans", "online",  "", "", null);
        User thomasUser = new User("t2", "Thomas", "online", "", "", null);
        when(mockUserRepository.getUserById("Hans")).thenReturn(Observable.just(hansUser));
        when(mockUserRepository.getUserById("Thomas")).thenReturn(Observable.just(thomasUser));
        // Emulate current user as Thomas (non-host)
        when(mockTokenProvider.getCurrentUser()).thenReturn(thomasUser);
        // Inject into controller
        ObservableList<Member> playerList = FXCollections.observableArrayList();
        gameLobbyController.playerList = playerList;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.subscriber = new Subscriber();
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
        when(mockGameMembersService.updateGameMember(eq("game1"), eq("moritz"), eq(new UpdateMemberDto(true))))
            .thenReturn(Observable.just(moritzReady));
        when(mockGameMembersService.updateGameMember(eq("game1"), eq("moritz"), eq(new UpdateMemberDto(false))))
            .thenReturn(Observable.just(moritzUnready));
        // Inject dependencies
        ObservableList<Member> list = FXCollections.observableArrayList();
        gameLobbyController.playerList = list;
        gameLobbyController.tokenProvider = mockTokenProvider;
        gameLobbyController.gameMembersService = mockGameMembersService;
        gameLobbyController.webSocketClient = mockWebSocketClient;
        gameLobbyController.subscriber = new Subscriber();
        // Act: show lobby
        Platform.runLater(() -> app.show(gameLobbyController));
        waitForFxEvents();
        // Initial state: unready
        Button readyBtn = lookup("#readyButton").queryButton();
        Label nameLabel = lookup("#playerNameLabel").queryAs(Label.class);
        assertEquals("Ready", readyBtn.getText());
        assertTrue(nameLabel.getStyle().contains("-fx-text-fill: red"));
        // Click to ready
        clickOn(readyBtn);
        waitForFxEvents();
        verify(mockGameMembersService).updateGameMember("game1", "moritz", new UpdateMemberDto(true));
        assertEquals("Unready", readyBtn.getText());
        assertTrue(nameLabel.getStyle().contains("-fx-text-fill: green"));
        // Click to unready
        clickOn(readyBtn);
        waitForFxEvents();
        verify(mockGameMembersService).updateGameMember("game1", "moritz", new UpdateMemberDto(false));
        assertEquals("Ready", readyBtn.getText());
        assertTrue(nameLabel.getStyle().contains("-fx-text-fill: red"));
    }
}