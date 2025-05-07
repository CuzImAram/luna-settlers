package de.uniks.stp25.settletp;

import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.routing.Routing;
import java.nio.file.Path;
import java.util.logging.Level;
import javafx.stage.Stage;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;

public class App extends FulibFxApp {

  MainComponent component;

  public App() {
    super();
    this.component = DaggerMainComponent.create();
  }

  @Inject
  Routing routing;

  @Override
  public void start(Stage primaryStage) {
    // init Dagger injection
    component.inject(this);
    primaryStage.setWidth(600);
    primaryStage.setHeight(400);

    try {
      // set first scene
      super.start(primaryStage);

      // fulibFx -> init auto refresher
      autoRefresher().setup(Path.of("src/main/resources/de/uniks/stp25/settletp/controller"));

      // register routes
      registerRoutes(component.routing());
      show("");
    } catch (Exception e) {
      LOGGER.log(Level.SEVERE, "Error starting application", e);
    }
  }
}
