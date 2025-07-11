package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.services.rest.GameService;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;
import retrofit2.HttpException;

/**
 * JavaFX-Komponente für das Erstellen eines neuen Spiels.
 */
@Component(view = "CreateGameComponent.fxml")
public class CreateGameComponent extends VBox {

    @Inject
    GameService gameService;
    @Inject
    Scheduler fx;
    @Inject
    FulibFxApp app;

    @Param("mainLobbyController")
    MainLobbyController mainLobbyController;

    @FXML
    private Button settingsButton;
    @FXML
    private ImageView settingsImageView;

    @FXML
    public TextField gameNameField;

    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField passwordVisibleField;
    @FXML
    private Button togglePasswordButton;
    @FXML
    private ImageView togglePasswordImageView;

    @FXML
    private Button cancelButton;
    @FXML
    private Button createButton;

    final Subscriber subscriber = new Subscriber();

    @Inject
    public CreateGameComponent() {
        // Standardkonstruktor
    }

    @OnRender
    public void initialize() {
        // Sichtbares Passwort-Feld ausblenden
        passwordVisibleField.setVisible(false);
        passwordVisibleField.setManaged(false);

        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());

        updateCreateButton();
        gameNameField.textProperty()
            .addListener((observable, oldValue, newValue) -> updateCreateButton());
        passwordField.textProperty()
            .addListener((observable, oldValue, newValue) -> updateCreateButton());
        // Container hat feste Größe (aus FXML) und wird in prepare() zentriert
    }

    /**
     * Updates the enabled/disabled state of the creation button depending on whether both the game
     * name and password fields are filled.
     */
    private void updateCreateButton() {
        boolean isGameNameEmpty =
            gameNameField.getText() == null || gameNameField.getText().isEmpty();
        boolean isPasswordEmpty =
            passwordField.getText() == null || passwordField.getText().isEmpty();
        createButton.setDisable(isGameNameEmpty || isPasswordEmpty);
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    @FXML
    private void handleTogglePasswordVisibilityButton() {
        boolean visible = passwordVisibleField.isVisible();
        JavaFxUtil.setPasswordVisibility(passwordVisibleField, passwordField, !visible);

    }

    @FXML
    private void handleCancelButton() {
        mainLobbyController.disableCreateGameButton(false);
        // close component, nothing to do
        close();
    }

    @FXML
    private void handleCreateButton() {
        JavaFxUtil.disableFor(createButton, Duration.seconds(5));
        String gameName = gameNameField.getText();
        String password = passwordField.getText();
        Disposable disposable = gameService.createGame(gameName, password)
            .observeOn(fx)
            .subscribe(
                this::handleSuccessCreateGame,
                error -> ErrorHandler.create()
                    .on(400, this::handleErrorValidationFailed)
                    .on(401, this::handleErrorUnauthorized)
                    .on(429, this::handleErrorTooManyRequests)
                    .handle(error)
            );
        subscriber.subscribe(disposable);
    }

    private void handleSuccessCreateGame(Game game) {
        // switch to a game lobby of the created game
        app.show("/login/mainLobby/gameLobby", Map.of("game", game));
    }

    private void handleErrorTooManyRequests(HttpException e) {
        Dialog.error(e, "Too many requests, rate limit exceeded");
    }

    private void handleErrorUnauthorized(HttpException e) {
        Dialog.error(e, "Missing Token");
    }

    private void handleErrorValidationFailed(HttpException e) {
        Dialog.error(e, "Validation failed");
    }

    /**
     * Schließt diese Komponente.
     */
    public void close() {
        this.setVisible(false);
        this.setManaged(false);
    }

}
