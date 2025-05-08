package de.uniks.stp25.settletp.routing;

import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.controller.menu.StartController;
import de.uniks.stp25.settletp.controller.menu.TestController;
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

    @Route("login/mainLobby")
    @Inject
    // main lobby route
    public Provider<MainLobbyController> mainLobbyController;

    @Route("test")
    @Inject
    public Provider<TestController> testController;

    @Inject
    public Routes() {
        // Constructor for Dagger injection
    }


}
