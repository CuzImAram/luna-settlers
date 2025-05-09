package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

@Title("Login")
@Controller
public class LoginController extends SimpleController {

    @Inject
    public AuthService authService;

    @FXML
    public TextField usernameField;
    @FXML
    public PasswordField passwordField;
    @FXML
    public TextField passwordVisibleField;
    @FXML
    public ImageView toggleEye;
    @FXML
    public Button signInButton;
    @FXML
    public Label registerLabel;
    @FXML
    public ProgressIndicator loginProgressIndicator;
    @FXML
    public Button registerButton;

    @Inject
    public LoginController() {
    }


    @OnInit
    public void init() {
        super.init();
    }

    @OnRender
    public void render() {
        updateLoginButton();
        usernameField.textProperty().addListener(
            (observable, oldValue, newValue) -> updateLoginButton()
        );
        passwordField.textProperty().addListener(
            (observable, oldValue, newValue) -> updateLoginButton()
        );
        // synchronise password field with visible password field
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
        toggleEye.onMouseClickedProperty().addListener(
            (observable, oldValue, newValue) -> togglePasswordVisibility()
        );
    }

    @OnDestroy
    public void destroy() {
        super.dispose();
    }


    @FXML
    public void handleSignInButton() {
        loginProgressIndicator.setVisible(true);
        String username = usernameField.getText();
        String password = passwordField.getText();
        Disposable disposable = authService.login(username, password)
            .observeOn(fxScheduler)
            .subscribe(
                response -> {
                    System.out.println("Login successful: " + response);
                },
                error -> {
                    loginProgressIndicator.setVisible(false);
                    Dialog.error(error, "Login failed");
                    System.out.println("Login failed: " + error);
                    throw new RuntimeException(error);
                },
                () -> {
                    loginProgressIndicator.setVisible(false);
                    app.show("/login/mainLobby");
                }
            );
        disposables.add(disposable);
    }

    @FXML
    public void handleToggleVisibility() {
        togglePasswordVisibility();
    }

    @FXML
    public void handleRegisterButton() {
        app.show("/login/register");
    }


    private void updateLoginButton() {
        boolean isUsernameEmpty = usernameField.getText().isEmpty();
        boolean isPasswordEmpty = passwordField.getText().isEmpty();
        signInButton.setDisable(isUsernameEmpty || isPasswordEmpty);
    }

    private void togglePasswordVisibility() {
        boolean visible = passwordVisibleField.isVisible();
        if (visible) {
            // show masked text
            passwordVisibleField.setVisible(false);
            passwordVisibleField.setManaged(false);
            passwordField.setVisible(true);
            passwordField.setManaged(true);
        } else {
            // show text
            passwordVisibleField.setVisible(true);
            passwordVisibleField.setManaged(true);
            passwordField.setVisible(false);
            passwordField.setManaged(false);
        }
    }

}
