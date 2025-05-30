package de.uniks.stp25.settletp;


import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.model.enums.Status;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.routing.Routes;
import de.uniks.stp25.settletp.services.REST.GameManagementService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;

import java.util.Objects;
import java.util.logging.Level;

import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;

public class App extends FulibFxApp {

    public static final AppLogger log = AppLogger.of(App.class);

    MainComponent component;

    @Inject
    WebSocketBus webSocketBus;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    UserService userService;
    @Inject
    GameManagementService gameManagementService;
    @Inject
    Routes routes;


    @Inject
    public App() {
        super();
    }


    @Override
    public void start(Stage primaryStage) {

        // inject dependencies if not already set (e.g. by tests)
        if (this.component == null) {
            this.component = DaggerMainComponent
                .builder()
                .mainApp(this)
                .build();
            this.component.inject(this);
        }

        // Load custom font
        Font.loadFont(getClass().getResource(
                "/de/uniks/stp25/settletp/assets/fonts/Orbitron-VariableFont_wght.ttf")
            .toExternalForm(), 12);

        try {
            //set the icon on the computer taskbar (window) and dock (macOs)
            primaryStage.getIcons().add(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/de/uniks/stp25/settletp/assets/icons/app_icon.png"))));

            // set first scene
            super.start(primaryStage);

            //set the icon on the computer taskbar (window) and dock (macOs)
            System.out.println(getClass().getResource("/de/uniks/stp25/settletp/assets/icons/app_icon.png"));
            primaryStage.getIcons().add(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/de/uniks/stp25/settletp/assets/icons/app_icon.png"))));

            // stage formatting
            primaryStage.setWidth(900);
            primaryStage.setHeight(
                600 + primaryStage.getHeight() - primaryStage.getScene().getHeight());
            primaryStage.centerOnScreen();

            // register routes
            registerRoutes(component.routing());

            show("login/login");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error starting application", e);
        }
    }

    @Override
    public void stop() {
        // test
        if (tokenProvider == null) {
            return;
        }
        if (tokenProvider.getCurrentUser() != null) {
            // set logout state
            userService.setStatus(tokenProvider.getCurrentUser(), Status.OFFLINE)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe();
            log.info("Logout", "Logout successful for user");

            // delete/leave all games from user
            gameManagementService.leaveAllCurrentUserGames().subscribe();
            log.info("Logout", "User left all games");
        }

        // disppose from websocket bus
        webSocketBus.dispose();
        log.info("Logout", "WebSocket bus disposed");
    }

    public void setComponent(MainComponent component) {
        this.component = component;
    }
}
