package de.uniks.stp25.settletp.controller;

import dagger.*;
import de.uniks.stp25.settletp.controller.auth.*;
import de.uniks.stp25.settletp.controller.gameover.*;
import de.uniks.stp25.settletp.controller.ingame.*;
import de.uniks.stp25.settletp.controller.ingame.components.DevelopmentCardMenuComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HudComponent;
import de.uniks.stp25.settletp.controller.ingame.components.MonopolyComponent;
import de.uniks.stp25.settletp.controller.ingame.components.YearOfPlentyComponent;
import de.uniks.stp25.settletp.controller.menu.*;
import de.uniks.stp25.settletp.controller.menu.components.*;
import de.uniks.stp25.settletp.di.components.*;
import de.uniks.stp25.settletp.di.modules.*;
import de.uniks.stp25.settletp.model.token.*;
import de.uniks.stp25.settletp.network.repositories.*;
import de.uniks.stp25.settletp.network.websocket.*;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.rest.*;
import de.uniks.stp25.settletp.util.*;
import javax.inject.*;

@Component(modules = {
    MainModule.class,
    TestModule.class
})
@Singleton
public interface TestComponent extends MainComponent {

    // ---------------------------------------------------------------------------------------------
    // Repositories

    AuthRepository authRepository();

    GroupsRepository groupsRepository();

    UserRepository userRepository();

    GamesRepository gamesRepository();

    GameMembersRepository gameMembersRepository();

    MessagesRepository messagesRepository();

    PioneersRepository pioneersRepository();

    FriendsRepository friendsRepository();

    MapTemplatesRepository mapTemplatesRepository();

    // ---------------------------------------------------------------------------------------------
    // Services
    AuthService authService();

    UserService userService();

    GameMembersService gameMembersService();

    GameService gamesService();

    MessageService messagesService();

    FriendsService friendsService();

    PioneersService pioneersService();

    PersistenceManager persistenceManager();

    TokenProvider tokenProvider();

    WebSocketClient webSocketClient();

    SoundService soundService();

    /**
     * Mocked WebSocketBus for event subscriptions in tests.
     */
    WebSocketBus webSocketBus();

    GroupsService groupsService();
    // ---------------------------------------------------------------------------------------------

    // ---------------------------------------------------------------------------------------------
    // Controller
    Provider<LoginController> loginController();

    Provider<RegisterController> registerController();

    Provider<GameLobbyController> gameLobbyController();

    Provider<MainLobbyController> mainLobbyController();

    Provider<DirectMessageComponent> directMessageComponent();

    Provider<InGameController> inGameController();

    Provider<JoinGameComponent> joinGameComponent();

    Provider<CreateGameComponent> createGameComponent();

    Provider<GameOverController> gameOverController();

    Provider<StatisticsController> statisticsController();

    Provider<HudComponent> hudComponent();

    Provider<VideoController> videoController();

    Provider<MainMenuController> mainMenuController();

    Provider<GameLobbyMapMenuComponent> gameLobbyMapMenuComponent();

    Provider<GameLobbyMapSelectItemComponent> gameLobbyMapSelectItemComponent();

    Provider<DevelopmentCardMenuComponent> developmentCardMenuComponent();

    Provider<MonopolyComponent> monopolyComponent();

    Provider<YearOfPlentyComponent> yearOfPlentyComponent();
    // ---------------------------------------------------------------------------------------------

    // ---------------------------------------------------------------------------------------------
    // Factories
    void inject(LoginControllerTest loginControllerTest);

    void inject(LoginController loginController);
    // ---------------------------------------------------------------------------------------------


    @Component.Builder
    interface Builder extends MainComponent.Builder {

        @Override
        TestComponent build();
    }
}
