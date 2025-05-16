package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.ingame.components.ChatMessageComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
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
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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
        ObservableList<Member> playerList = FXCollections.observableArrayList();
        Member m1 = new Member("t2", "t2", "game1", "player1", false);
        User user1 = new User("1", "matthias", "online", List.of(), "", "", null);
        Message message1 = new Message("t1", "t1", "1", "player1", "Hello World!");
        Message message2 = new Message("t1", "t1", "2", "player2", "Hello Worlddd!");
        when(mockGameMembersService.getGameMembers("game1"))
            .thenReturn(Observable.just(List.of(m1)));
        when(mockWebSocketClient.listen("games.game1.members.*.*", Member.class))
            .thenReturn(Observable.just(new Event<Member>("games.game1.members.1.created", m1)));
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
        assertEquals(m1, playerList.get(0));
        assertTrue(lookup("#startGameButton").queryButton().isDisabled());
    }
}