package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AvatarUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

@Controller
public class RegisterController extends SimpleController {

    @Inject
    public UserService authService;

    public VBox registerPane;
    public TextField usernameField;
    public PasswordField passwordField1;
    public TextField passwordVisibleField1;
    public PasswordField passwordField2;
    public TextField passwordVisibleField2;
    public Button chooseIconButton;
    public ProgressIndicator registerProgressIndicator;
    public Label loginLabel;
    public Button loginButton;

    @Inject
    public RegisterController() {
    }

    @OnInit
    public void init() {
        super.init();
        app.stage().setMinWidth(600);
        app.stage().setMinHeight(600);
    }

    @OnRender
    public void render() {
        passwordField1.textProperty().bindBidirectional(passwordVisibleField1.textProperty());
        passwordField2.textProperty().bindBidirectional(passwordVisibleField2.textProperty());
    }


    @OnDestroy
    public void destroy() {
        super.dispose();
    }


    public void togglePasswordVisibility1(ActionEvent actionEvent) {
        boolean visible = passwordVisibleField1.isVisible();
        if (visible) {
            // show masked text
            passwordVisibleField1.setVisible(false);
            passwordVisibleField1.setManaged(false);
            passwordField1.setVisible(true);
            passwordField1.setManaged(true);
        } else {
            // show text
            passwordVisibleField1.setVisible(true);
            passwordVisibleField1.setManaged(true);
            passwordField1.setVisible(false);
            passwordField1.setManaged(false);
        }
    }

    public void togglePasswordVisibility2(ActionEvent actionEvent) {
        boolean visible = passwordVisibleField2.isVisible();
        if (visible) {
            // show masked text
            passwordVisibleField2.setVisible(false);
            passwordVisibleField2.setManaged(false);
            passwordField2.setVisible(true);
            passwordField2.setManaged(true);
        } else {
            // show text
            passwordVisibleField2.setVisible(true);
            passwordVisibleField2.setManaged(true);
            passwordField2.setVisible(false);
            passwordField2.setManaged(false);
        }
    }

    public void handleSignUp(ActionEvent actionEvent) {
        registerProgressIndicator.setVisible(true);
        String username = usernameField.getText();
        String password1 = passwordField1.getText();
        String password2 = passwordField2.getText();
        String avatar = AvatarUtil.getBase64Avatar(
            "de/uniks/stp25/settletp/assets/avatars/default_avatar.png");
        Disposable disposable = authService.createUser(username, avatar, password1)
            .observeOn(fxScheduler)
            .subscribe(
                response -> {
                    System.out.println("Registration successful: " + response);
                    app.show("/login/mainLobby");
                },
                error -> {
                    System.out.println("Registration failed: " + error);
                    error.printStackTrace();
                    registerProgressIndicator.setVisible(false);
                },
                () -> {
                    System.out.println("Registration completed");
                    registerProgressIndicator.setVisible(false);
                }
            );
        disposables.add(disposable);
    }

    public void handleLogin(ActionEvent actionEvent) {
        app.show("/login/login");
    }
}
