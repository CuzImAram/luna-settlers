package de.uniks.stp25.settletp.controller;

import dagger.Component;
import de.uniks.stp25.settletp.controller.auth.LoginController;
import de.uniks.stp25.settletp.controller.auth.RegisterController;
import de.uniks.stp25.settletp.controller.gameover.GameOverController;
import de.uniks.stp25.settletp.controller.ingame.InGameController;
import de.uniks.stp25.settletp.controller.menu.GameLobbyController;
import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.controller.menu.components.DirectMessageComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.di.modules.MainModule;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.FriendsRepository;
import de.uniks.stp25.settletp.network.repositories.GameMembersRepository;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.repositories.GroupsRepository;
import de.uniks.stp25.settletp.network.repositories.MessagesRepository;
import de.uniks.stp25.settletp.network.repositories.PioneersRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.services.rest.FriendsService;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import de.uniks.stp25.settletp.services.rest.GameService;
import de.uniks.stp25.settletp.services.rest.GroupsService;
import de.uniks.stp25.settletp.services.rest.MessageService;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.PersistenceManager;
import javax.inject.Provider;
import javax.inject.Singleton;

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
    //TODO:
    FriendsRepository friendsRepository();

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

    Provider<GameOverController> gameOverController();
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
