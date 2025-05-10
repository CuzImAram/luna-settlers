package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AvatarUtil;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import de.uniks.stp25.settletp.util.PasswordUtil;
import de.uniks.stp25.settletp.util.design.DesignUtil;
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
import retrofit2.HttpException;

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
    public Label messageBar;
    public Button signUpButton;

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
        passwordField1.textProperty().addListener(
            (observable, oldValue, newValue) -> updateSignUpButton()
        );
        passwordField2.textProperty().addListener(
            (observable, oldValue, newValue) -> updateSignUpButton()
        );
        updateSignUpButton();
    }


    @OnDestroy
    public void destroy() {
        super.dispose();
    }


    public void togglePasswordVisibility1(ActionEvent actionEvent) {
        boolean visible = passwordVisibleField1.isVisible();
        JavaFxUtil.setPasswordVisibility(passwordVisibleField1, passwordField1, !visible);
    }

    public void togglePasswordVisibility2(ActionEvent actionEvent) {
        boolean visible = passwordVisibleField2.isVisible();
        JavaFxUtil.setPasswordVisibility(passwordVisibleField2, passwordField2, !visible);
    }

    public void updateSignUpButton() {
        boolean isUsernameEmpty = usernameField.getText().isEmpty();
        boolean isPassword1Empty = passwordField1.getText().isEmpty();
        boolean isPassword2Empty = passwordField2.getText().isEmpty();
        boolean isSignUpButtonDisabled =
            isUsernameEmpty || isPassword1Empty || isPassword2Empty;
        signUpButton.setDisable(isSignUpButtonDisabled);
    }

    public void handleSignUp(ActionEvent actionEvent) {
        registerProgressIndicator.setVisible(true);
        String username = usernameField.getText();
        String password1 = passwordField1.getText();
        String password2 = passwordField2.getText();

        if (!PasswordUtil.arePasswordsIdentical(password1, password2)) {
            messageBar.setText("Passwords do not match");
            DesignUtil.shake(passwordField1, 50);
            DesignUtil.shake(passwordField2, 50);
            registerProgressIndicator.setVisible(false);
            return;
        }

        if (!PasswordUtil.isPasswordValid(password1)) {
            messageBar.setText("Password is too short");
            DesignUtil.shake(passwordField1, 50);
            DesignUtil.shake(passwordField2, 50);
            registerProgressIndicator.setVisible(false);
            return;
        }

        String avatar = AvatarUtil.getBase64Avatar(
            "de/uniks/stp25/settletp/assets/avatars/default_avatar.png");
        Disposable disposable = authService.createUser(username, avatar, password1)
            .observeOn(fx_Scheduler)
            .subscribe(
                response -> {
                    app.show("/login/login");
                },
                error -> {
                    ErrorHandler handler = new ErrorHandler()
                        .on(400, this::handleErrorPasswordTooShort)
                        .on(409, this::handleErrorUserAlreadyExists)
                        .on(429, this::handleRateLimitReached);
                    handler.handle(error);
                    registerProgressIndicator.setVisible(false);
                },
                () -> {
                    System.out.println("Registration completed");
                    registerProgressIndicator.setVisible(false);
                }
            );
        disposables.add(disposable);
    }

    private void handleRateLimitReached(HttpException e) {
        Dialog.error(e, "Rate Limit Reached");
    }

    private void handleErrorUserAlreadyExists(HttpException e) {
        messageBar.setText("User already exists");
        DesignUtil.shake(usernameField, 50);
    }

    private void handleErrorPasswordTooShort(HttpException e) {
        messageBar.setText("Password is too short");

    }

    public void handleLogin(ActionEvent actionEvent) {
        app.show("/login/login");
    }
}
