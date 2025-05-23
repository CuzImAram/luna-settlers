package de.uniks.stp25.settletp;


import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.routing.Routes;
import java.nio.file.Path;
import java.util.Objects;
import java.util.logging.Level;
import javafx.stage.Stage;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;

public class App extends FulibFxApp {

  MainComponent component;


  public App() {
    super();
  }

  @Inject
  Routes routes;


  @Override
  public void start(Stage primaryStage) {

    this.component = DaggerMainComponent
        .builder()
        .mainApp(this)
        .build();

        // init Dagger injection
        primaryStage.setWidth(600);
        primaryStage.setHeight(400);

        try {
            // set first scene
            super.start(primaryStage);
            // register routes
            registerRoutes(component.routing());
            // fulibFx -> init auto refresher (skip during TestFX headless runs)
            if (!Boolean.getBoolean("testfx.headless")) {
                autoRefresher().setup(
                    Path.of(
                        "src/main/resources/de/uniks/stp25/settletp/controller/menu/components"));
            }

      String classPath = Objects.requireNonNull(App.class.getResource("App.class"))
          .toString();
      if (!classPath.startsWith("jar:")) {
        // running from .class files, probably in dev, enable watcher
        // fulibFx -> init auto refresher
        autoRefresher().setup(
            Path.of("src/main/resources/de/uniks/stp25/settletp/controller/menu/components"));
      }

      show("login/login");
    } catch (Exception e) {
      LOGGER.log(Level.SEVERE, "Error starting application", e);
    }
  }

  public void setComponent(MainComponent component) {
    this.component = component;
  }
}
