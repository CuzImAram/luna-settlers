package de.uniks.stp25.settletp.controller;

import javax.inject.Provider;

import de.uniks.stp25.settletp.controller.menu.FriendListComponent;
import de.uniks.stp25.settletp.controller.menu.GamesComponent;
import de.uniks.stp25.settletp.controller.menu.JoinGameComponent;
import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.controller.menu.components.MainLobbyPlayersComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.services.REST.UserService;
import io.reactivex.rxjava3.core.Observable;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class MainLobbyUITest extends ControllerTest  {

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
            "a"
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
    Provider<GamesComponent> GamesComponentProvider = spyProvider( () -> {
        GamesComponent g = new GamesComponent();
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
    Provider<MainLobbyPlayersComponent> mainLobbyPlayersComponentProvider = spyProvider( () -> {
        MainLobbyPlayersComponent m = new MainLobbyPlayersComponent();
        m.player = PLAYER;
        return m;
    });

    @Spy
    Provider<FriendListComponent> friendListComponentProvider = spyProvider(() -> {return new FriendListComponent();});

    @BeforeEach
    public void init() {
        // Hier injizieren wir die Sub-Component-Provider in den Controller,
        // weil Dagger das im Test nicht automatisch macht:
        mainLobbyController.gamesComponentProvider = GamesComponentProvider;
        mainLobbyController.playersComponentProvider = mainLobbyPlayersComponentProvider;
        mainLobbyController.friendListComponentProvider = friendListComponentProvider;
    }

    @Test
    public void mainLobbyTest(){
        //Start: Hans sees the Lobby screen of Luna Settlers. In the “Players” panel he sees a mix of players with statuses (Online, Offline).
        //Action: The Lobby UI loads the full player list
        User player1 = new User("1","Mathias", "online", "1", "2", "a");
        User player2 = new User("2","Ruben", "offline", "1", "2", "a");
        User player3 = new User("3","Domenik", "online", "1", "2", "a");

        when(mockUserRepository.getUsers()).thenReturn(Observable.just(List.of(player1, player2, player3)));
        when(mockGamesRepository.getGames()).thenReturn(Observable.just(List.of(GAME)));
        when(mockWebSocketClient.listen("users.*.*", User.class)).thenReturn(Observable.never());
        when(mockWebSocketClient.listen("games.*.*", Game.class)).thenReturn(Observable.never());
        when(mockTokenProvider.getCurrentUser()).thenReturn(PLAYER);

        mainLobbyController.webSocketClient = mockWebSocketClient;
        mainLobbyController.userService = mockUserService;
        mainLobbyController.tokenProvider = mockTokenProvider;
        mainLobbyController.gameService = mockGameService;
        mainLobbyController.subscriber = new Subscriber();

        //Result:
        //All Online players appear at the top of the list
        //All Offline players appear at the bottom

        // Act
        Platform.runLater(() -> {
            app.show(mainLobbyController);
        });
        waitForFxEvents();

        ObservableList<Node> showedPlayer = lookup("#playersContainer").queryAs(VBox.class).getChildren();
        assertEquals(3, showedPlayer.size());

    }
}
