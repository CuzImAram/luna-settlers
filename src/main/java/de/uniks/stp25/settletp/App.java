package de.uniks.stp25.settletp;


import de.uniks.stp25.settletp.di.components.DaggerMainComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.routing.Routes;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.services.rest.GameManagementService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.io.IOException;
import java.util.Objects;
import java.util.logging.Level;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javax.inject.Inject;
import okhttp3.OkHttpClient;
import org.apache.logging.log4j.LogManager;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

public class App extends FulibFxApp {

    public static final AppLogger log = AppLogger.of(App.class);

    MainComponent component;

    @Inject
    WebSocketBus webSocketBus;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    ActiveGameService activeGameService;
    @Inject
    UserService userService;
    @Inject
    GameManagementService gameManagementService;
    @Inject
    Routes routes;
    @Inject
    OkHttpClient client;
    @Inject
    AuthService authService;
    @Inject
    Subscriber subscriber;

    @Inject
    public App() {
        super();
    }


    @Override
    public void start(Stage primaryStage) {

        // optional: show on second monitor if available
        moveStageToSecondMonitor(primaryStage, false);

        // inject dependencies if not already set (e.g., by tests)
        if (this.component == null) {
            this.component = DaggerMainComponent
                .builder()
                .mainApp(this)
                .build();
            this.component.inject(this);
        }

        // Load custom font
//        Font.loadFont(Objects.requireNonNull(getClass().getResource(
//                "/de/uniks/stp25/settletp/assets/fonts/Orbitron-VariableFont_wght.ttf"))
//            .toExternalForm(), 12);

        //Load custom font 2
        Font.loadFont(getClass()
                .getResourceAsStream("/de/uniks/stp25/settletp/assets/fonts/Orbitron-VariableFont_wght.ttf"), 12);

        try {
            //set the icon on the computer taskbar (window) and dock (macOS)
            primaryStage.getIcons().add(new Image(Objects.requireNonNull(
                getClass().getResourceAsStream(
                    "/de/uniks/stp25/settletp/assets/icons/app_icon.png"))));

            // set the first scene
            super.start(primaryStage);

//            //TODO remove this workaround cursor will not be set in headless mode
//            // Attempt to load custom cursor; skip when disabled via system property
//            try {
//                if (!"true".equals(System.getProperty("app.disableCursor"))) {
//                    Image cursorImg = new Image(Objects.requireNonNull(
//                        getClass().getResourceAsStream(
//                            "/de/uniks/stp25/settletp/assets/cursor/cursor.png")));
//                    ImageCursor cursor = new ImageCursor(cursorImg);
//                    primaryStage.getScene().setCursor(cursor);
//                    primaryStage.sceneProperty().addListener((obs, oldScene, newScene) -> {
//                        if (newScene != null) {
//                            newScene.setCursor(cursor);
//                        }
//                    });
//                }
//            } catch (Exception ignored) {
//            }

            // stage formatting
            primaryStage.setWidth(900);
            primaryStage.setHeight(
                600 + primaryStage.getHeight() - primaryStage.getScene().getHeight());
            primaryStage.centerOnScreen();

            // register routes
            registerRoutes(component.routing());

            if (authService != null && authService.loginFromRefreshToken()) {
                webSocketBus.initConnection();
                subscriber.subscribe(
                    userService.setStatus(tokenProvider.getCurrentUser(), "online")
                        .subscribe(
                            next ->
                                log.info("Login", "User set to online successfully"),
                            err ->
                                log.error("Login",
                                    "Could not set status to ONLINE: {}", err.getMessage())
                        )
                );
                show("login/mainLobby");
            } else {
                show("login/login");
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error starting application", e);
        }
    }

    @Override
    public void stop() {
        super.stop();
        // test
        if (tokenProvider == null) {
            return;
        }
        authService.saveRefreshToken();
        if (tokenProvider.getCurrentUser() != null) {
            try {
                // 1. Update user status to OFFLINE (wait until server confirms)
                userService.setStatus(tokenProvider.getCurrentUser(), "offline")
                    .blockingSubscribe();
                log.info("Close App", "User set to offline successful");
            } catch (Exception e) {
                log.warn("Close App", "Could not set status to OFFLINE: {}", e.getMessage());
            }

            try {
                // 2. Leave / delete all games synchronously
                gameManagementService.leaveAllCurrentUserGames()
                    .blockingSubscribe(
                        next -> {
                        },
                        err -> log.warn("Close App", "Error while leaving games: {}",
                            err.getMessage())
                    );
                log.info("Close App", "User left all games");
            } catch (Exception e) {
                log.warn("Close App", "Could not leave games: {}", e.getMessage());
            }
        }

        activeGameService.clean();

        // 3. Close WebSocket connection (also waits for close handshake)
        webSocketBus.dispose();
        log.info("Close App", "WebSocket bus disposed");

        LogManager.shutdown();

        shutdownOkHttp(client);
    }

    public void setComponent(MainComponent component) {
        this.component = component;
    }

    @SuppressWarnings("resource")
    private void shutdownOkHttp(OkHttpClient client) {
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
        if (client.cache() != null) {
            try {
                client.cache().close();
            } catch (IOException e) {
                log.error("Logout", "error while shutdown HttpClient", e);
            }
        }
    }

    public static void moveStageToSecondMonitor(Stage stage, boolean maximize) {
        var screens = Screen.getScreens();
        if (screens.size() < 2) {           // kein zweiter Monitor
            return;
        }

        Screen target = screens.get(1);     // Index 1 = zweiter Screen
        Rectangle2D bounds = target.getVisualBounds();

        stage.setX(bounds.getMinX());
        stage.setY(bounds.getMinY());

        if (maximize) {
            stage.setWidth(bounds.getWidth());
            stage.setHeight(bounds.getHeight());
        }
    }
}
