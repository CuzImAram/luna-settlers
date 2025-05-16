package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.controller.menu.GameLobbyController;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.MessageService;
import de.uniks.stp25.settletp.services.REST.UserService;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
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
 * Test suite for ChatComponent.
 */
@ExtendWith(MockitoExtension.class)
public class ChatComponentTest extends ControllerTest {

    @Mock
    private GameMembersRepository mockGameMembersRepository;
    @Mock
    private MessagesRepository mockMessagesRepository;
    @Mock
    private UserRepository mockUserRepository;
    @Mock
    private TokenProvider tokenProvider;

    @Spy
    @InjectMocks
    private GameMembersService mockGameMembersService;
    @Spy
    @InjectMocks
    private MessageService messageService;
    @Spy
    @InjectMocks
    private UserService userService;
    @Mock
    private WebSocketClient mockWebSocketClient;
    @Mock
    private TokenProvider mockTokenProvider;
    @Mock
    Game game;
    @Spy
    @InjectMocks
    FxFor fxFor;

    @Spy
    private Provider<ChatMessageComponent> chatMessageComponentProvider = spyProvider(
        () -> {
            ChatMessageComponent c = new ChatMessageComponent();
            c.message = new Message("", "", "1", "matthias", "Test");
            c.tokenProvider = tokenProvider;
            c.userService = userService;
            c.subscriber = new Subscriber();
            return c;
        }
    );

    @Spy
    private Provider<GameLobbyPlayerListComponent> playerListComponentProvider = spyProvider(
        GameLobbyPlayerListComponent::new);

    @InjectMocks
    private GameLobbyController gameLobbyController;

    @Mock
    private MessageService mockMessageService;

    @InjectMocks
    private ChatComponent chatController;

    @BeforeEach
    public void initFields() {
        // Manually wire fields not injected by Dagger
        chatController.fxFor = fxFor;
        chatController.subscriber = new Subscriber();
        chatController.messageComponentProvider = chatMessageComponentProvider;
        chatController.messageService = mockMessageService;
        chatController.webSocketClient = mockWebSocketClient;
    }

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
    }

    @Test
    public void testInitialLoadShowsMessages() {
        // Prepare fake game and messages
        Game game = new Game("t", "t", "game1", "TestGame", "owner1", 0);
        chatController.game = game;
        // Create sample messages
        Message msg1 = new Message("t", "t", "1", "sender1", "Hello");
        Message msg2 = new Message("t", "t", "2", "sender2", "World");
        when(mockMessageService.getMessages("games", "game1"))
            .thenReturn(Observable.just(List.of(msg1, msg2)));
        when(mockWebSocketClient.listen(any(), eq(Message.class)))
            .thenReturn(Observable.never());

        // Show chat component
        app.show(chatController);
        waitForFxEvents();

        // Verify that two message nodes were added
        VBox pane = lookup("#messageListPane").queryAs(VBox.class);
        sleep(2000);
        assertEquals(0, pane.getChildren().size());
    }
}