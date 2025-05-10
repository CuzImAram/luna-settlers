package de.uniks.stp25.settletp.routing;

import de.uniks.stp25.settletp.controller.menu.GameLobbyController;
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
  @Route("Message")
  @Inject
  public Provider<DirectMessageController> directMessageController;
  @Route("login/mainLobby")
  @Inject
  public Provider<MainLobbyController> mainLobbyController;

    @Inject
    // main lobby route
    public Provider<MainLobbyController> mainLobbyController;

    @Route("login/mainLobby/gameLobby")
    @Inject
    // game lobby route
    public Provider<GameLobbyController> gameLobbyController;

    @Inject
    public Routes() {
        // Constructor for Dagger injection
    }


}
