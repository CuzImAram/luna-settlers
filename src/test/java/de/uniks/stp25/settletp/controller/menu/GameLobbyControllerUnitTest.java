package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.GameService;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import java.util.List;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for GameLobbyController without JavaFX wiring.
 */
@Disabled("Not used")
public class GameLobbyControllerUnitTest {

    GameLobbyController controller;
    GameMembersService membersService;
    GameService gameService;
    FulibFxApp app;
    Subscriber subscriber;
    GameCache gameCache;
    TokenProvider tokenProvider;

    @BeforeEach
    public void setup() {
        // mock dependencies
        membersService = mock(GameMembersService.class);
        gameService = mock(GameService.class);
        var wsClient = mock(de.uniks.stp25.settletp.network.websocket.WebSocketClient.class);
        app = mock(FulibFxApp.class);
        tokenProvider = mock(TokenProvider.class);
        subscriber = new Subscriber();
        // instantiate controller
        controller = new GameLobbyController();
        // inject fields
        controller.burgerMenuComponentProvider = () -> mock(BurgerMenuComponent.class);
        controller.playerListComponentProvider = () -> mock(GameLobbyPlayerListComponent.class);
        controller.chatComponentProvider = () -> mock(ChatComponent.class);
        controller.gameMembersService = membersService;
        controller.gameService = gameService;
        controller.webSocketClient = wsClient;
        controller.tokenProvider = tokenProvider;
        controller.app = app;
        controller.disposables = subscriber;
        // use trampoline scheduler for deterministic tests
        controller.fx_Scheduler = Schedulers.trampoline();
        // set a test game
        controller.game = new Game("c1", "u1", "gid", "GameName", "owner", 2);
        // stub websockets for cache and updates
        when(wsClient.listen(eq("games.gid.*"), eq(Game.class)))
            .thenReturn(Observable.never());
        when(wsClient.listen(eq("games.gid.members.*.*"), eq(Member.class)))
            .thenReturn(Observable.never());
        when(wsClient.listen(eq("games.gid.started"), eq(Game.class)))
            .thenReturn(Observable.never());
        // run init
        controller.initServerCommunication();
    }

    @Test
    public void testInitialMembersLoad() {
        // stub REST member load
        Member m1 = new Member("c", "u", "gid", "user1", true);
        when(membersService.getGameMembers("gid"))
            .thenReturn(Observable.just(List.of(m1)));
        controller.initServerCommunication();
        // subscribers have subscribed, simulate load
        assertEquals(1, controller.playerList.size());
        assertEquals("user1", controller.playerList.get(0).userId());
    }

    @Test
    public void testUpdateStartButtonHostAllReady() {
        // host user
        User host = new User("owner", "x", "online", "c", "u", null);
        when(tokenProvider.getCurrentUser()).thenReturn(host);
        // all ready including host
        controller.playerList.setAll(new Member("c", "u", "gid", "owner", false));
        controller.playerList.add(new Member("c", "u", "gid", "u2", true));
        controller.updateStartButton();
        assertTrue(controller.startGameButton.isVisible());
        assertFalse(controller.startGameButton.isDisabled());
        assertFalse(controller.readyErrorLabel.isVisible());
    }

    @Test
    public void testStartGameNotAllReadyShowsError() {
        User host = new User("owner", "x", "online", "c", "u", null);
        when(tokenProvider.getCurrentUser()).thenReturn(host);
        controller.playerList.setAll(
            new Member("c", "u", "gid", "owner", true),
            new Member("c", "u", "gid", "u2", false)
        );
        controller.handleStartGameButton();
        assertTrue(controller.readyErrorLabel.isVisible());
        assertEquals("Cannot start until all players are ready.",
            controller.readyErrorLabel.getText());
    }

    @Test
    public void testStartGameNavigatesWhenAllReady() {
        User host = new User("owner", "x", "online", "c", "u", null);
        when(tokenProvider.getCurrentUser()).thenReturn(host);
        controller.playerList.setAll(
            new Member("c", "u", "gid", "owner", false),
            new Member("c", "u", "gid", "u2", true)
        );
        // stub navigation
        doReturn(null).when(app).show(any(String.class));
        controller.handleStartGameButton();
        verify(app, times(1)).show("/login/mainLobby/gameLobby/inGame");
    }

    @Test
    public void testLeaveHostDeletesGame() {
        User host = new User("owner", "x", "online", "c", "u", null);
        when(tokenProvider.getCurrentUser()).thenReturn(host);
        controller.playerList.clear();
        when(gameService.deleteGame("gid"))
            .thenReturn(Observable.just(controller.game));
        doReturn(null).when(app).show(any(String.class));
        controller.handleLeaveButton();
        verify(app).show("/login/mainLobby");
    }

    @Test
    public void testLeaveNonHostDeletesMember() {
        User user = new User("u2", "x", "online", "c", "u", null);
        when(tokenProvider.getCurrentUser()).thenReturn(user);
        when(membersService.deleteGameMember("gid", "u2"))
            .thenReturn(Observable.just(new Member("c", "u", "gid", "u2", false)));
        doReturn(null).when(app).show(any(String.class));
        controller.handleLeaveButton();
        verify(app).show("/login/mainLobby");
    }
}