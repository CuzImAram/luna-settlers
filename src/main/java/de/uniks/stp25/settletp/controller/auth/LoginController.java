package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import de.uniks.stp25.settletp.util.PersistenceManager;
import de.uniks.stp25.settletp.util.design.DesignUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import java.io.IOException;
import java.net.UnknownHostException;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.util.Duration;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import retrofit2.HttpException;

@Title("Luna Settlers")
@Controller
public class LoginController extends SimpleController {

    public static final AppLogger log = AppLogger.of(LoginController.class);

    @Inject
    public AuthService authService;
    @Inject
    UserService userService;
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    PersistenceManager persistenceManager;

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField passwordVisibleField;
    @FXML
    private ImageView toggleEye;
    @FXML
    private Button signInButton;
    @FXML
    private Label registerLabel;
    @FXML
    private ProgressIndicator loginProgressIndicator;
    @FXML
    private Button registerButton;
    @FXML
    private Label messageBar;
    @FXML
    private CheckBox rememberMeCheckBox;

    @Inject
    public LoginController() {
    }

    @Override
    @OnInit
    public void init() {
        super.init();
        persistenceManager.put("rememberMe", false);
        this.tokenProvider.clear();
    }

    @OnRender
    public void render() {
        // stage formatting
        Platform.runLater(() -> {
            app.stage().setFullScreen(false);
            app.stage().setMaximized(false);
            app.stage().setResizable(true);
            app.stage().setWidth(900);
            app.stage()
                .setHeight(600 + app.stage().getHeight() - app.stage().getScene().getHeight());
            app.stage().setMinWidth(app.stage().getScene().getWidth());
            app.stage().setMinHeight(app.stage().getScene().getHeight());
            app.stage().centerOnScreen();
        });

        rememberMeCheckBox.setOnAction(this::handleRememberMe);

        updateLoginButton();
        usernameField.textProperty().addListener(
            (observable, oldValue, newValue) -> updateLoginButton()
        );
        passwordField.textProperty().addListener(
            (observable, oldValue, newValue) -> updateLoginButton()
        );
        // synchronize password field with visible password field
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
        toggleEye.onMouseClickedProperty().addListener(
            (observable, oldValue, newValue) -> togglePasswordVisibility()
        );
    }

    @OnDestroy
    public void destroy() {
        super.dispose();
    }

    private void handleRememberMe(ActionEvent actionEvent) {
        persistenceManager.put("rememberMe", rememberMeCheckBox.isSelected());
    }

    /**
     * Handles the sign-in button click event.
     */
    @FXML
    private void handleSignInButton() {
        JavaFxUtil.disableFor(signInButton, Duration.seconds(10));
        loginProgressIndicator.setVisible(true);
        String username = usernameField.getText();
        String password = passwordField.getText();
        Disposable disposable = authService.login(username, password)
            .observeOn(fx_Scheduler)
            .subscribe(
                response -> handleSuccessfulLogin(),
                error -> {
                    ErrorHandler handler = new ErrorHandler()
                        .on(401, this::handleErrorInvalidCredentials)
                        .on(400, this::handleErrorPasswordTooShort)
                        .on(429, this::handleErrorRateLimitReached)
                        .onErrorType(UnknownHostException.class, e -> {
                            messageBar.setText(
                                "Connection failed. "
                                    + "Please check your internet connection and try again.");
                            DesignUtil.shake(usernameField, 50);
                            DesignUtil.shake(passwordField, 50);
                        })
                        .onErrorType(IOException.class, this::handleErrorServerNotFound);
                    handler.handle(error);
                    loginProgressIndicator.setVisible(false);
                    signInButton.setDisable(false);
                },
                () -> {
                    loginProgressIndicator.setVisible(false);
                    signInButton.setDisable(false);
                }
            );
        disposables.subscribe(disposable);
    }

    /**
     * Handles the toggle visibility button click event.
     */
    @FXML
    private void handleToggleVisibility() {
        togglePasswordVisibility();
    }

    /**
     * Handles the register label click event.
     */
    @FXML
    private void handleRegisterButton() {
        app.show("/login/register");
    }

    /**
     * Handle successful login.
     */
    private void handleSuccessfulLogin() {
        disposables.subscribe(
            userService.setStatus(tokenProvider.getCurrentUser(), "online")
                .subscribe(user -> log.info(
                        "Login",
                        "Set status to ONLINE for user: {}",
                        user._id()),
                    throwable -> log.error(
                        "Login",
                        "Failed to set status to ONLINE",
                        throwable))
        );
        webSocketBus.initConnection();
        app.show("/login/mainLobby/");
    }

    /**
     * Handle error when a server is not found.
     *
     * @param e the exception which was thrown
     */
    private void handleErrorServerNotFound(IOException e) {
        messageBar.setText("Server unreachable. Please try again later.");
    }

    /**
     * Handle error when the password is too short.
     *
     * @param e the exception which was thrown
     */
    private void handleErrorPasswordTooShort(HttpException e) {
        messageBar.setText("Password too short");
        DesignUtil.shake(passwordField, 50);
    }

    /**
     * Handle error when the rate limit is reached.
     *
     * @param e the exception which was thrown
     */
    private void handleErrorRateLimitReached(HttpException e) {
        Dialog.error(e, "Rate limit reached");
    }

    /**
     * Handle error when invalid credentials are provided.
     *
     * @param throwable the exception which was thrown
     */
    private void handleErrorInvalidCredentials(HttpException throwable) {
        messageBar.setText("Invalid password. Please try again.");
        DesignUtil.shake(passwordField, 50);
        DesignUtil.shake(usernameField, 50);
    }


    /**
     * Update the state of the login button based on the input fields.
     */
    private void updateLoginButton() {
        boolean isUsernameEmpty = usernameField.getText().isEmpty();
        boolean isPasswordEmpty = passwordField.getText().isEmpty();
        signInButton.setDisable(isUsernameEmpty || isPasswordEmpty);
    }

    /**
     * Toggles the visibility of the password field.
     */
    private void togglePasswordVisibility() {
        boolean visible = passwordVisibleField.isVisible();
        JavaFxUtil.setPasswordVisibility(passwordVisibleField, passwordField, !visible);
    }

}
