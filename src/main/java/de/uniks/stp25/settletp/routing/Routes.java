package de.uniks.stp25.settletp.routing;

import de.uniks.stp25.settletp.controller.menu.DirectMessageComponent;
import de.uniks.stp25.settletp.controller.menu.GameLobbyController;
import de.uniks.stp25.settletp.controller.auth.LoginController;
import de.uniks.stp25.settletp.controller.auth.RegisterController;
import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.controller.menu.StartController;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import org.fulib.fx.annotation.Route;

@Singleton
public class Routes {

  @Route("")
  @Inject
  // default route
  public Provider<StartController> startController;

  @Route("menu/directMessage")
  @Inject
  public Provider<DirectMessageComponent> directMessageController;

  @Route("login/mainLobby")
  @Inject
  public Provider<MainLobbyController> mainLobbyController;

    @Route("login/login")
    @Inject
    public Provider<LoginController> loginController;

    @Route("login/register")
    @Inject
    public Provider<RegisterController> registerController;

    @Route("login/mainLobby/gameLobby")
    @Inject
    // game lobby route
    public Provider<GameLobbyController> gameLobbyController;

    @Inject
    public Routes() {
        // Constructor for Dagger injection
    }
    
    @Route("login/mainLobby/gameLobby/inGame")
    @Inject
    public javax.inject.Provider<de.uniks.stp25.settletp.controller.ingame.InGameController> inGameController;


}
