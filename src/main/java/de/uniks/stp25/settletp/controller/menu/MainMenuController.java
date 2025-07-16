package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.util.Duration;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.controller.Subscriber;

@Title("Luna Settlers")
@Controller
public class MainMenuController extends SimpleController {

    public static final AppLogger log = AppLogger.of(MainMenuController.class);

    @FXML
    public Button mainLobbyButton;
    @FXML
    public Button mapEditorButton;
    @FXML
    public Button bigSettingsButton;
    @FXML
    public Button logoutButton;
    @FXML
    public Button closeButton;
    @FXML
    public Label welcomeLabel;

    @Inject
    public FulibFxApp app;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public AuthService authService;
    @Inject
    public UserService userService;

    public static Subscriber subscriber = new Subscriber();


    @Inject
    public MainMenuController() {
    }

    @OnInit
    public void initController() {
        super.init();
    }

    /**
     * shows mainlobby screen, when the main lobby button is pressed.
     */
    @FXML
    private void handleMainLobbyButton() {
        app.show("/mainMenu/mainLobby");
    }

    /**
     * show map editor screen, when the map editor button is pressed.
     */
    @FXML
    private void handleMapEditorButton() {
        // TODO but not my job
    }

    /**
     * shows settings menu, when the setting button is pressed.
     */
    @FXML
    private void handleBigSettingsButton() {
        // TODO but not my job
    }

    /**
     * logs the player out, when the logout button is pressed.
     */
    @FXML
    private void handleLogoutButton() {
        JavaFxUtil.disableFor(logoutButton, Duration.seconds(5));
        Disposable dis = authService.logout().observeOn(fx_Scheduler).subscribe(response -> {
            Disposable dis2 = userService.setStatus(tokenProvider.getCurrentUser(), "offline")
                .observeOn(fx_Scheduler)
                .subscribe(response2 -> app.show("/login/login"), error2 -> {
                    Dialog.error(error2, "set Offline failed");
                    app.show("/login/login");
                });
            disposables.subscribe(dis2);
        }, error -> Dialog.error(error, "logout failed"));
        disposables.subscribe(dis);
    }

    /**
     * closses the app, when the close button is pressed.
     */
    @FXML
    private void handleCloseButton() {
        Disposable dis = userService.setStatus(tokenProvider.getCurrentUser(), "offline")
            .observeOn(fx_Scheduler)
            .subscribe(
                response -> {
                    app.stop();
                    Platform.exit();
                    System.exit(0);
                },
                error -> {
                    Dialog.error(error, "set Offline failed");
                    app.stop();
                    Platform.exit();
                    System.exit(0);
                }
            );
        subscriber.subscribe(dis);
    }

    @OnDestroy
    public void destroyController() {
        subscriber.dispose();
        super.dispose();
    }

}
