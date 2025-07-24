package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.menu.components.SettingsComponent;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.controller.Subscriber;

@Title("Luna Settlers - Main Menu")
@Controller
public class MainMenuController extends SimpleController {

    private static final AppLogger log = AppLogger.of(MainMenuController.class);

    @FXML
    public Button mainLobbyButton;
    @FXML
    private Button mapEditorButton;
    @FXML
    private Button bigSettingsButton;
    @FXML
    Button logoutButton;
    @FXML
    public Button closeButton;
    @FXML
    private StackPane overlayPane;

    @Inject
    public FulibFxApp app;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public AuthService authService;
    @Inject
    public UserService userService;
    @Inject
    public Provider<SettingsComponent> settingsComponentProvider;

    public static Subscriber subscriber = new Subscriber();

    private SettingsComponent settingsComponent;
    private ObservableList<Node> savedChildes = FXCollections.observableArrayList();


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
        app.show("editMenu");
    }

    /**
     * shows settings menu, when the setting button is pressed.
     */
    @FXML
    private void handleBigSettingsButton() {

        if (this.settingsComponent == null) {
            this.settingsComponent = app.initAndRender(settingsComponentProvider.get());
            this.settingsComponent.setShowBackdrop(true);
            this.settingsComponent.setShowDeleteOption(true);
            this.settingsComponent.update();
            this.savedChildes.addAll(this.overlayPane.getChildren());
        }

        this.overlayPane.getChildren().clear();
        this.overlayPane.getChildren().add(settingsComponent);

        settingsComponent.setBackButtonAction(() -> {
            this.overlayPane.getChildren().clear();
            this.overlayPane.getChildren().addAll(this.savedChildes);
        });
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
