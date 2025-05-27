package de.uniks.stp25.settletp;


import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.routing.Routes;
import java.nio.file.Path;
import java.util.Objects;
import java.util.logging.Level;

import javafx.scene.Scene;
import javafx.scene.text.Font;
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

        // inject dependencies if not already set (e.g. by tests)
        if (this.component == null) {
            this.component = DaggerMainComponent
                .builder()
                .mainApp(this)
                .build();
        }

         // Load custom font
         Font.loadFont(getClass().getResource("/de/uniks/stp25/settletp/assets/fonts/Orbitron-VariableFont_wght.ttf").toExternalForm(), 12);

        try {
            // set first scene
            super.start(primaryStage);

            // stage formatting
            primaryStage.setWidth(900);
            primaryStage.setHeight(600 + primaryStage.getHeight() - primaryStage.getScene().getHeight());
            primaryStage.centerOnScreen();

            // register routes
            registerRoutes(component.routing());

            show("login/login");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error starting application", e);
        }
    }

  public void setComponent(MainComponent component) {
    this.component = component;
  }
}
