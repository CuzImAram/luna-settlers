package de.uniks.stp25.settletp.controller;

import javax.inject.Provider;

import de.uniks.stp25.settletp.controller.auth.AvatarPickerComponent;
import de.uniks.stp25.settletp.controller.menu.*;
import de.uniks.stp25.settletp.controller.menu.components.MainLobbyPlayersComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.*;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.*;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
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
import retrofit2.HttpException;
import retrofit2.Response;

import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class MainLobbyUITest extends ControllerTest {

    public static final Game GAME = new Game(
            "t1",
            "t1",
            "game1",
            "TestGame",
            "owner1",
            0
    );

    public static final User PLAYER = new User(
            "1",
            "Guehnter",
            "online",
            "1",
            "2",
            null
    );

    @InjectMocks
    MainLobbyController mainLobbyController;

    @Mock
    AuthRepository mockAuthRepository;

    @Mock
    GamesRepository mockGamesRepository;

    @Mock
    UserRepository mockUserRepository;

    @Mock
    WebSocketClient mockWebSocketClient;

    @Mock
    FriendsRepository mockFriendsRepository;

    @Mock
    TokenProvider mockTokenProvider;

    @Mock
    GameMembersRepository mockGameMembersRepository;

    @Spy
    @InjectMocks
    AuthService mockAuthService;

    @Spy
    @InjectMocks
    GameService mockGameService;

    @Spy
    @InjectMocks
    UserService mockUserService;

    @Spy
    @InjectMocks
    GameMembersService mockGameMembersService;

    @Spy
    @InjectMocks
    FriendsService mockFriendsService;

    @Spy
    Provider<GamesComponent> GamesComponentProvider = spyProvider(() -> {
        GamesComponent g = new GamesComponent();
        g.app = app;
        g.gameMembersService = mockGameMembersService;
        g.game = GAME;
        g.joinGameComponentProvider = spyProvider(
                () -> {
                    JoinGameComponent j = new JoinGameComponent();
                    j.gameMembersService = mockGameMembersService;
                    j.subscriber = new Subscriber();
                    j.app = app;
                    j.game = GAME;
                    return j;
                }
        );
        return g;
    });

    @Spy
    Provider<MainLobbyPlayersComponent> mainLobbyPlayersComponentProvider = spyProvider(() -> {
        MainLobbyPlayersComponent m = new MainLobbyPlayersComponent();
        m.player = PLAYER;
        return m;
    });

    @Spy
    Provider<FriendListComponent> friendListComponentProvider = spyProvider(() -> {
        FriendListComponent f = new FriendListComponent();
        f.app = app;
        f.friendsService = mockFriendsService;
        f.webSocketClient = mockWebSocketClient;
        f.userService = mockUserService;
        f.subscriber = new Subscriber();
        f.tokenProvider = mockTokenProvider;
        f.fxFor = new FxFor(app);
        f.menuUserComponentProvider = spyProvider(() -> {
            MenuUserComponent m = new MenuUserComponent();
            m.app = app;
            m.tokenProvider = mockTokenProvider;
            m.directMessageControllerProvider = spyProvider(() -> {
                DirectMessageComponent d = new DirectMessageComponent();
                d.fxFor = new FxFor(app);
                d.subscriber = new Subscriber();
                return d;
            });
            return m;
        });
        return f;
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
        b.subscriber = new Subscriber();
        b.statusLabel = new Label();
        b.tokenProvider = mockTokenProvider;
        b.userService = mockUserService;
        b.friendsService = mockFriendsService;
        b.friendListComponentProvider = friendListComponentProvider;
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
    Provider<CreateGameComponent> createGameComponentProvider = spyProvider(() -> {
        return new CreateGameComponent();
    });

    @BeforeEach
    public void init() {
        // Hier injizieren wir die Sub-Component-Provider in den Controller,
        // weil Dagger das im Test nicht automatisch macht:
        mainLobbyController.gamesComponentProvider = GamesComponentProvider;
        mainLobbyController.playersComponentProvider = mainLobbyPlayersComponentProvider;
        mainLobbyController.friendListComponentProvider = friendListComponentProvider;
        mainLobbyController.burgerMenuComponentProvider = burgerMenuComponentProvider;
        mainLobbyController.createGameComponentProvider = createGameComponentProvider;
        when(mockFriendsService.getFriends(anyString(), anyString()))
                .thenReturn(Observable.just(List.of()));
    }

    @Test
    public void playerListTest() {
        //Start: Hans sees the Lobby screen of Luna Settlers. In the “Players” panel he sees a mix of players with statuses (Online, Offline).
        //Action: The Lobby UI loads the full player list
        User player1 = new User("1", "Mathias", "online", "1", "2", "a");
        User player2 = new User("2", "Ruben", "offline", "1", "2", "a");
        User player3 = new User("3", "Domenik", "online", "1", "2", "a");

        when(mockUserRepository.getUsers()).thenReturn(Observable.just(List.of(player1, player2, player3)));
        when(mockGamesRepository.getGames()).thenReturn(Observable.just(List.of(GAME)));
        when(mockWebSocketClient.listen("users.*.*", User.class)).thenReturn(Observable.never());
        when(mockWebSocketClient.listen("games.*.*", Game.class)).thenReturn(Observable.never());
        when(mockTokenProvider.getCurrentUser()).thenReturn(PLAYER);
        when(mockUserRepository.getUserById(any())).thenReturn(Observable.just(PLAYER));

        mainLobbyController.webSocketClient = mockWebSocketClient;
        mainLobbyController.userService = mockUserService;
        mainLobbyController.tokenProvider = mockTokenProvider;
        mainLobbyController.gameService = mockGameService;
        mainLobbyController.subscriber = new Subscriber();

        // Act
        Platform.runLater(() -> {
            app.show(mainLobbyController);
        });
        waitForFxEvents();

        //Result:
        //All Online players appear at the top of the list
        //All Offline players appear at the bottom


        ObservableList<Node> showedPlayer = lookup("#playersContainer").queryAs(VBox.class).getChildren();
        assertEquals(3, showedPlayer.size());

        Label nameLabel = (Label) showedPlayer.get(0).lookup("#nameLabel");
        Label statusLabel = (Label) showedPlayer.get(0).lookup("#onlineStatusLabel");
        assertEquals("Domenik", nameLabel.getText());
        assertEquals("online", statusLabel.getText());

        nameLabel = (Label) showedPlayer.get(1).lookup("#nameLabel");
        statusLabel = (Label) showedPlayer.get(1).lookup("#onlineStatusLabel");
        assertEquals("Mathias", nameLabel.getText());
        assertEquals("online", statusLabel.getText());

        nameLabel = (Label) showedPlayer.get(2).lookup("#nameLabel");
        statusLabel = (Label) showedPlayer.get(2).lookup("#onlineStatusLabel");
        assertEquals("Ruben", nameLabel.getText());
        assertEquals("offline", statusLabel.getText());
    }

    @Test
    public void gameListTest() {
        // Start: Hans sees the Lobby screen of Luna Settlers. The “Games” panel contains multiple games created at different times
        // Action: The Lobby UI retrieves the list of games from the server

        Game game1 = new Game("04", "4", "1", "game1", "Aram", 3);
        Game game2 = new Game("08", "8", "2", "game2", "Emil", 3);
        Game game3 = new Game("10", "10", "3", "game3", "Simon", 3);

        when(mockUserRepository.getUsers()).thenReturn(Observable.just(List.of(PLAYER)));
        when(mockGamesRepository.getGames()).thenReturn(Observable.just(List.of(game1, game2, game3)));
        when(mockWebSocketClient.listen("users.*.*", User.class)).thenReturn(Observable.never());
        when(mockWebSocketClient.listen("games.*.*", Game.class)).thenReturn(Observable.never());
        when(mockTokenProvider.getCurrentUser()).thenReturn(PLAYER);
        when(mockUserRepository.getUserById(any())).thenReturn(Observable.just(PLAYER));
        when(mockGameMembersService.createGameMember("3", false, "hallo"))
                .thenReturn(Observable.just(new Member("1", "1", "3", "1", false)));

        mainLobbyController.webSocketClient = mockWebSocketClient;
        mainLobbyController.userService = mockUserService;
        mainLobbyController.tokenProvider = mockTokenProvider;
        mainLobbyController.gameService = mockGameService;
        mainLobbyController.subscriber = new Subscriber();

        // Act
        Platform.runLater(() -> {
            app.show(mainLobbyController);
        });
        waitForFxEvents();

        // Result
        // Games are sorted in descending order by creation timestamp (newest at the top)
        // “Game 3” (most recent) appears above “Game 1”, which appears above “Game 1.” (already running)
        // running games and open games are seperate: open are above running

        ObservableList<Node> showedGames = lookup("#gamesContainer").queryAs(VBox.class).getChildren();
        assertEquals(3, showedGames.size());

        Label nameLabel = (Label) showedGames.get(0).lookup("#gameNameLabel");
        Button joinButton = (Button) showedGames.get(0).lookup("#joinGameButton");
        assertEquals("game3", nameLabel.getText());
        assertFalse(joinButton.isVisible());
        moveTo(showedGames.get(0));
        assertTrue(joinButton.isVisible());

        nameLabel = (Label) showedGames.get(1).lookup("#gameNameLabel");
        assertEquals("game2", nameLabel.getText());

        nameLabel = (Label) showedGames.get(2).lookup("#gameNameLabel");
        assertEquals("game1", nameLabel.getText());

        clickOn(joinButton);
        VBox joinComponent = (VBox) lookup("#overlayPane").queryAs(StackPane.class).getChildren().get(7);
        PasswordField passwordField = (PasswordField) joinComponent.lookup("#passwordField");
        clickOn(passwordField).write("hallo");
        clickOn("#joinGameButton");
    }
}
