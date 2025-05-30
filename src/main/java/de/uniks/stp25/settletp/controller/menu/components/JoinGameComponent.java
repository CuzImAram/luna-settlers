package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;
import retrofit2.adapter.rxjava3.HttpException;

import javax.inject.Inject;
import java.util.Map;

@Component(view = "JoinGameComponent.fxml")
public class JoinGameComponent extends VBox {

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
        // synchronise password field with visible password field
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

    public void open() {
        setVisible(true);
    }

    public void close() {
        setVisible(false);
    }

    /**
     * joins the game, when join button is clicked
     */
    @FXML
    public void handleJoinGameButton() {
        JavaFxUtil.disableFor(joinGameButton, Duration.seconds(5));
        String password = passwordField.getText();
        Disposable dis = gameMembersService.createGameMember(game._id(), false, password)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(this::handleJoinGameSuccess, this::handleJoinGameError);
        subscriber.subscribe(dis);

    }

    /**
     * handles the error, if joining the game failed
     */
    private void handleJoinGameError(Throwable throwable) {
        errorLabel.setVisible(true);
        joinGameButton.setDisable(false);
        if (throwable instanceof HttpException httpException) {
            int statusCode = httpException.code();
            errorLabel.setVisible(true);
            switch (statusCode) {
                case 400:
                    errorLabel.setText("Validation Failed");
                    break;
                case 401:
                    errorLabel.setText("wrong Password");
                    break;
                case 404:
                    errorLabel.setText("Game Not Found");
                    break;
                case 409:
                    errorLabel.setText("User Already joined");
                    break;
                case 429:
                    errorLabel.setText("Rate limit reached");
                    break;
                default:
                    errorLabel.setText("joining failed");
                    break;
            }
        }
    }

    /**
     * joins the game, when entering the password was successful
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
