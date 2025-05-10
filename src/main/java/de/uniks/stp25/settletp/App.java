package de.uniks.stp25.settletp;

import de.uniks.stp25.settletp.di.components.ChatMessageWSComponent;
import de.uniks.stp25.settletp.di.components.DaggerChatMessageWSComponent;
import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.routing.Routes;
import java.nio.file.Path;
import java.util.logging.Level;
import javafx.stage.Stage;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;

public class App extends FulibFxApp {

  MainComponent component;
  ChatMessageWSComponent chatMessageWSComponent;

    public App() {
        super();
    }

    @Inject
    Routes routes;


        this.component = DaggerMainComponent
            .builder()
            .mainApp(this)
            .build();

        primaryStage.setWidth(600);
        primaryStage.setHeight(400);

  @Override
  public void start(Stage primaryStage) {
    // init Dagger injection
    primaryStage.setWidth(600);
    primaryStage.setHeight(400);
    chatMessageWSComponent.chatWebSocketClient().connect();
    String subscriptionRoute = "{\"event\":\"subscribe\",\"data\":\"users.*.*\"}";
    System.out.println(chatMessageWSComponent.chatWebSocketClient().isConnected());
    chatMessageWSComponent.chatWebSocketClient().sendMessage(subscriptionRoute);

    try {
      // set first scene
      super.start(primaryStage);
      // register routes
      registerRoutes(component.routing());
      // fulibFx -> init auto refresher
      autoRefresher().setup(Path.of("src/main/resources/de/uniks/stp25/settletp/controller"));

            show("login/register");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error starting application", e);
        }
    }

    public void setComponent(MainComponent component) {
        this.component = component;
    }
}
