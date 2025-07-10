package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.services.rest.*;
import de.uniks.stp25.settletp.util.*;
import io.reactivex.rxjava3.disposables.*;
import java.util.*;
import java.util.Map;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.*;
import javax.inject.*;
import org.fulib.fx.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;
import org.fulib.fx.controller.*;
import retrofit2.*;

@Component(view = "JoinGameComponent.fxml")
public class JoinGameComponent extends VBox {

    public static final AppLogger log = AppLogger.of(JoinGameComponent.class);

    @FXML
    Button joinGameButton;
    @FXML
    Label errorLabel;
    @FXML
    PasswordField passwordField;
    @FXML
    TextField passwordVisibleField;
    @FXML
    Button passwordVisibleButton;
    @FXML
    Label joinGameLabel;

    @Inject
    public GameMembersService gameMembersService;
    @Inject
    public Subscriber subscriber;
    @Inject
    public FulibFxApp app;

    @Param("game")
    public Game game;

    @Inject
    public JoinGameComponent() {
    }

    @OnRender
    public void initialize() {
        setVisible(true);
        handleFillGameName();
        // synchronize password field with visible password field
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
    }

    /**
     * toggles, whether you are able to read the password you tipped in
     */
    @FXML
    public void togglePasswordVisibility() {
        boolean visible = passwordVisibleField.isVisible();
        JavaFxUtil.setPasswordVisibility(passwordVisibleField, passwordField, !visible);
    }

    public void close() {
        setVisible(false);
    }

    /**
     * joins the game when the join button is clicked
     */
    @FXML
    public void handleJoinGameButton() {
        JavaFxUtil.disableFor(joinGameButton, Duration.seconds(5));
        String password = passwordField.getText();
        // For the prototype we join using a fixed member colour so that the board can render roads
        // and buildings in the same colour right away.
        String chosenColor = "#0000FF"; // TODO: replace by colour picker in UI

        Disposable dis = gameMembersService.createGameMember(game._id(), false, password,
                chosenColor, false)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(this::handleJoinGameSuccess, this::handleJoinGameError);
        subscriber.subscribe(dis);

    }

    /**
     * handles the error if joining the game failed
     */
    private void handleJoinGameError(Throwable throwable) {
        errorLabel.setVisible(true);
        joinGameButton.setDisable(false);
        if (throwable instanceof HttpException httpException) {
            errorLabel.setVisible(true);
            ErrorHandler.create()
                .on(400, e -> errorLabel.setText("Validation failed"))
                .on(401, e -> errorLabel.setText("Missing or invalid Bearer token"))
                .on(403, e -> errorLabel.setText("Incorrect password"))
                .on(404, e -> errorLabel.setText("Game not found"))
                .on(409, e -> errorLabel.setText("Game already started or user already joined"))
                .on(429, e -> errorLabel.setText("Rate limit reached"))
                .defaultHandler(e -> log.error("JoinGame", "joining failed", throwable))
                .handle(throwable);
        }
    }

    /**
     * joins the game when entering the password was successful
     */
    public void handleJoinGameSuccess(Member member) {
        app.show("gameLobby", Map.of("game", game));
        close();
    }

    public void handleFillGameName() {
        joinGameLabel.setText("Join - Game " + game.name());
    }

    @FXML
    public void handleCancelButton() {
        close();
    }

    /**
     * Dispose all active subscriptions when the component is destroyed.
     */
    @org.fulib.fx.annotation.event.OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

}
