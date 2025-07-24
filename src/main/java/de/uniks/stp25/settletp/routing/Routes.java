package de.uniks.stp25.settletp.routing;

import de.uniks.stp25.settletp.controller.auth.LoginController;
import de.uniks.stp25.settletp.controller.auth.RegisterController;
import de.uniks.stp25.settletp.controller.auth.VideoController;
import de.uniks.stp25.settletp.controller.gameover.GameOverController;
import de.uniks.stp25.settletp.controller.gameover.StatisticsController;
import de.uniks.stp25.settletp.controller.ingame.InGameController;
import de.uniks.stp25.settletp.controller.menu.EditMenuController;
import de.uniks.stp25.settletp.controller.menu.GameLobbyController;
import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.controller.menu.MainMenuController;
import de.uniks.stp25.settletp.controller.menu.MapEditorController;
import de.uniks.stp25.settletp.controller.menu.components.DirectMessageComponent;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import org.fulib.fx.annotation.Route;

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

    @Route("login/video")
    @Inject
    public Provider<VideoController> videoController;

    @Route("login/mainMenu/mainLobby/gameLobby")
    @Inject
    // game lobby route
    public Provider<GameLobbyController> gameLobbyController;

    @Route("editMenu/map")
    @Inject
    public Provider<MapEditorController> mapEditorController;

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

    @Route("login/mainMenu/editMenu")
    @Inject
    public Provider<EditMenuController> editMenuController;
}
