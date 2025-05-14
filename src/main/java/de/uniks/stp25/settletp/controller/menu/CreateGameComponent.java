package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.controller.Subscriber;
import retrofit2.HttpException;

/**
 * JavaFX-Komponente für das Erstellen eines neuen Spiels.
 */
@Component(view = "CreateGame.fxml")
public class CreateGameComponent extends StackPane {

    @Inject
    GameService gameService;
    @Inject
    Scheduler fx;
    @Inject
    FulibFxApp app;

    @FXML
    private Region blocker;
    @FXML
    private VBox container;
    @FXML
    private Button settingsButton;
    @FXML
    private ImageView settingsImageView;

    @FXML
    private TextField gameNameField;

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

    Subscriber subscriber = new Subscriber();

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
        // Container hat feste Größe (aus FXML) und wird in prepare() zentriert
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
        // close component, nothing to do
        close();
    }

    @FXML
    private void handleCreateButton() {
        String gameName = gameNameField.getText();
        String password = passwordField.getText();
        Disposable disposable = gameService.createGame(gameName, password)
            .observeOn(fx)
            .subscribe(
                this::handleSuccessCreateGame,
                error -> {
                    ErrorHandler.create()
                        .on(400, this::handleErrorValidationFailed)
                        .on(401, this::handleErrorUnauthorized)
                        .on(429, this::handleErrorTooManyRequests)
                        .handle(error);
                }
            );
        subscriber.subscribe(disposable);
    }

    private void handleSuccessCreateGame(Game game) {
        // switch to game lobby of the created game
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
     * Öffnet diese Komponente.
     */
    public void open() {
        this.setVisible(true);
        this.setManaged(true);
    }

    /**
     * Schließt diese Komponente.
     */
    public void close() {
        this.setVisible(false);
        this.setManaged(false);
    }

    /**
     * Bereitet dieses Overlay vor: bindet Größe, zentriert das Panel und versteckt es.
     *
     * @param pane übergeordneter StackPane, in den das Overlay eingefügt wird
     */
    public void prepare(StackPane pane) {
        if (!pane.getChildren().contains(this)) {
            pane.getChildren().add(this);
        }
        // Root auf volle Pane-Größe binden
        if (this.prefWidthProperty().isBound()) {
            this.prefWidthProperty().unbind();
        }
        if (this.prefHeightProperty().isBound()) {
            this.prefHeightProperty().unbind();
        }
        this.maxWidthProperty().bind(pane.widthProperty().multiply(0.5));
        this.maxHeightProperty().bind(pane.heightProperty().multiply(0.5));
        // Blocker deckt gesamte Pane ab
        blocker.prefWidthProperty().bind(pane.widthProperty());
        blocker.prefHeightProperty().bind(pane.heightProperty());
        // Panel zentrieren
        StackPane.setAlignment(container, Pos.CENTER);
        // initial unsichtbar
        close();
    }


}
