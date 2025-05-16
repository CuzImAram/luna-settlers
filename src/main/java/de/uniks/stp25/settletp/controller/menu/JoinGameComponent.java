package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import java.util.Map;

@Component(view = "JoinGame.fxml")
public class JoinGameComponent extends VBox {

    @FXML
    Button joinGameButton;
    @FXML
    PasswordField passwordField;
    @FXML
    TextField passwordVisibleField;
    @FXML
    Button passwordVisibleButton;

    @Inject
    public GameMembersService gameMembersService;
    @Inject
    Subscriber subscriber;
    @Inject
    FulibFxApp app;

    @Param("game")
    Game game;

    @Inject
    public JoinGameComponent() {
    }

    @OnRender
    public void initialize() {
        setVisible(true);

        // synchronise password field with visible password field
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());

        joinGameButton.setOnAction(event -> {});
    }

    @FXML
    public void togglePasswordVisibility(){
        boolean visible = passwordVisibleField.isVisible();
        JavaFxUtil.setPasswordVisibility(passwordVisibleField, passwordField, !visible);
    }

    public void open() {
        setVisible(true);
    }

    public void close() {
        setVisible(false);
    }

    @FXML
    public void handleJoinGameButton() {
        String password = passwordField.getText();

        Disposable dis = gameMembersService.createGameMember(game._id(), false, password)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(this::handleJoinGameSuccess, this::handleJoinGameError);
        subscriber.subscribe(dis);

    }

    private void handleJoinGameError(Throwable throwable) {
    }

    public void handleJoinGameSuccess(Member member) {
        app.show("gameLobby", Map.of("game", game));
        close();
    }

}
