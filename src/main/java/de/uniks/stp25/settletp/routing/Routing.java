package de.uniks.stp25.settletp.routing;

import de.uniks.stp25.settletp.controller.menu.StartController;
import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import org.fulib.fx.annotation.Route;

@Singleton
public class Routing {

  @Route("")
  @Inject
  // default route
  public Provider<StartController> startController;

  @Inject
  public Routing() {
    DaggerMainComponent.create().inject(this);
  }


}
