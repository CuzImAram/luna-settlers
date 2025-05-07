package de.uniks.stp25.settletp.di.modules;

import dagger.Module;
import dagger.Provides;
import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.menu.StartController;
import de.uniks.stp25.settletp.routing.Routing;
import org.fulib.fx.FulibFxApp;

@Module
public class MainModule {

  @Provides
  FulibFxApp app(App app) {
    return app;
  }

  @Provides
  Routing routing() {
    return new Routing();
  }

  @Provides
  StartController startController() {
    return new StartController();
  }
}
