package de.uniks.stp25.settletp.routing;

import de.uniks.stp25.settletp.controller.auth.*;
import de.uniks.stp25.settletp.controller.gameover.*;
import de.uniks.stp25.settletp.controller.ingame.*;
import de.uniks.stp25.settletp.controller.menu.*;
import de.uniks.stp25.settletp.controller.menu.components.*;
import javax.inject.*;
import org.fulib.fx.annotation.*;

@Singleton
public class Routes {

    @Route("menu/directMessage")
    @Inject
    public Provider<DirectMessageComponent> directMessageController;

    @Route("mainMenu/mainLobby")
    @Inject
    public Provider<MainLobbyController> mainLobbyController;

    @Route("login/mainMenu")
    @Inject
    public Provider<MainMenuController> mainMenuController;

    @Route("login/login")
    @Inject
    public Provider<LoginController> loginController;

    @Route("login/register")
    @Inject
    public Provider<RegisterController> registerController;

    @Route("login/mainMenu/mainLobby/gameLobby")
    @Inject
    // game lobby route
    public Provider<GameLobbyController> gameLobbyController;

    @Inject
    public Routes() {
        // Constructor for Dagger injection
    }

    @Route("login/mainMenu/mainLobby/gameLobby/inGame")
    @Inject
    public Provider<InGameController> inGameController;

    @Route("login/mainMenu/mainLobby/gameLobby/inGame/gameOver")
    @Inject
    public Provider<GameOverController> gameOverController;

    @Route("login/mainMenu/mainLobby/gameLobby/inGame/gameOver/statistics")
    @Inject
    public Provider<StatisticsController> statisticsController;
}
