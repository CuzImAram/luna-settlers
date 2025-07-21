package de.uniks.stp25.settletp.controller.auth;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.auth.components.AvatarPickerComponent;
import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import de.uniks.stp25.settletp.util.PasswordResponse;
import de.uniks.stp25.settletp.util.PersistenceManager;
import de.uniks.stp25.settletp.util.design.DesignUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import java.io.IOException;
import java.util.Map;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import retrofit2.HttpException;

@Title("Luna Settlers - Sign Up")
@Controller
public class RegisterController extends SimpleController {

    public static final AppLogger log = AppLogger.of(RegisterController.class);

    @Inject
    public UserService userService;
    @Inject
    public AuthService authService;
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    PersistenceManager persistenceManager;

    @FXML
    private VBox registerPane;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField1;
    @FXML
    private TextField passwordVisibleField1;
    @FXML
    private PasswordField passwordField2;
    @FXML
    private TextField passwordVisibleField2;
    @FXML
    private Button chooseIconButton;
    @FXML
    private ProgressIndicator registerProgressIndicator;
    @FXML
    private Label loginLabel;
    @FXML
    private Button loginButton;
    @FXML
    private Label messageBar;
    @FXML
    private Button signUpButton;
    @FXML
    private CheckBox rememberMeCheckBox;
    @FXML
    private StackPane overlayPane;

    public final StringProperty selectedAvatarString = new SimpleStringProperty("");

    @Inject
    public Provider<AvatarPickerComponent> avatarPickerComponentProvider;

    @Inject
    public RegisterController() {
    }

    /**
     * Initialize the registration view and set the minimum window size.
     */
    @OnInit
    public void init() {
        super.init();
        app.stage().setWidth(900);
        app.stage().setHeight(600 + app.stage().getHeight() - app.stage().getScene().getHeight());
        persistenceManager.put("rememberMe", false);
        this.selectedAvatarString.setValue(null);
    }

    /**
     * Set up field bindings, listeners, and avatar picker overlay when view is rendered.
     */
    @OnRender
    public void render() {
        passwordField1.textProperty().bindBidirectional(passwordVisibleField1.textProperty());
        passwordField2.textProperty().bindBidirectional(passwordVisibleField2.textProperty());
        passwordField1.textProperty().addListener(
            (observable, oldValue, newValue) ->
                updateSignUpButton()
        );
        passwordField2.textProperty().addListener(
            (observable, oldValue, newValue) ->
                updateSignUpButton()
        );
        updateSignUpButton();

        rememberMeCheckBox.setOnAction(this::handleRememberMe);

        // prepare avatar picker overlay on the first render (with callback)
        AvatarPickerComponent avatarPickerComponent = avatarPickerComponentProvider.get();
        app.initAndRender(avatarPickerComponent, Map.of(
            "pane", overlayPane,
            "button", chooseIconButton,
            "selection", selectedAvatarString,
            "isBurger", false));
        avatarPickerComponent.prepare();
        avatarPickerComponent.cancelSelection();
    }


    /**
     * Dispose of any resources when the registration view is destroyed.
     */
    @OnDestroy
    public void destroy() {
        super.dispose();
    }

    private void handleRememberMe(ActionEvent actionEvent) {
        persistenceManager.put("rememberMe", rememberMeCheckBox.isSelected());
    }

    /**
     * Handle the sign-up button click event.
     *
     * @param actionEvent the action event
     */
    @FXML
    private void handleSignUp(ActionEvent actionEvent) {
        registerProgressIndicator.setVisible(true);
        // Trim username and validate no internal spaces
        String rawUsername = usernameField.getText();
        String username = rawUsername == null ? "" : rawUsername.trim();
        if (username.contains(" ")) {
            messageBar.setText("Username must not contain spaces");
            DesignUtil.shakeNodes(50, usernameField, passwordField1, passwordField2);
            registerProgressIndicator.setVisible(false);
            return;
        }
        String password1 = passwordField1.getText();
        String password2 = passwordField2.getText();

        if (!password1.equals(password2)) {
            messageBar.setText("Passwords do not match");
            DesignUtil.shakeNodes(50, passwordField1, passwordField2);
            registerProgressIndicator.setVisible(false);
            return;
        }
        PasswordResponse passwordResponse = PasswordResponse.getFailedResponse(password1);
        if (passwordResponse != null) {
            messageBar.setText(passwordResponse.getMessage());
            DesignUtil.shakeNodes(50, passwordField1, passwordField2);
            registerProgressIndicator.setVisible(false);
            return;
        }

        // Retrieve selected avatar Base64 string from callback variable
        String avatar = this.selectedAvatarString.getValue().isEmpty()
            ? null // default -> no avatar
            : this.selectedAvatarString.getValue();
        // Prevent generic/default avatar from being used
        if (avatar == null) {
            messageBar.setText("Please select a unique, non-generic avatar before proceeding");
            DesignUtil.shake(chooseIconButton, 50);
            registerProgressIndicator.setVisible(false);
            return;
        }

        JavaFxUtil.disableFor(signUpButton, Duration.seconds(10));
        Disposable disposable = userService.createUser(username, avatar, password1)
            .observeOn(fx_Scheduler)
            .subscribe(
                user -> handleResponseUserCreated(user, username, password1),
                error -> {
                    ErrorHandler handler = new ErrorHandler()
                        .on(400, this::handleErrorPasswordTooShort)
                        .on(409, this::handleErrorUserAlreadyExists)
                        .on(429, this::handleRateLimitReached)
                        .onErrorType(IOException.class, this::handleErrorServerError);
                    handler.handle(error);
                    registerProgressIndicator.setVisible(false);
                    signUpButton.setDisable(false);
                },
                () -> {
                    registerProgressIndicator.setVisible(false);
                    signUpButton.setDisable(false);
                }
            );
        disposables.subscribe(disposable);
    }

    /**
     * Handle the login button click event.
     *
     * @param actionEvent the action event
     */
    @FXML
    private void handleLogin(ActionEvent actionEvent) {
        app.show("/login/login");
    }

    /**
     * Handle the toggle password visibility button click event.
     *
     * @param actionEvent the action event
     */
    @FXML
    private void handleTogglePasswordVisibility1(ActionEvent actionEvent) {
        boolean visible = passwordVisibleField1.isVisible();
        JavaFxUtil.setPasswordVisibility(passwordVisibleField1, passwordField1, !visible);
    }

    /**
     * Handle the toggle password visibility button click event.
     *
     * @param actionEvent the action event
     */
    @FXML
    private void handleTogglePasswordVisibility2(ActionEvent actionEvent) {
        boolean visible = passwordVisibleField2.isVisible();
        JavaFxUtil.setPasswordVisibility(passwordVisibleField2, passwordField2, !visible);
    }

    /**
     * Handles the UI response when a user is created successfully.
     *
     * @param user     the created user
     * @param username the username of the created user
     * @param password the password of the created user
     */
    private void handleResponseUserCreated(User user, String username, String password) {
        // user needs to be logged in
        Disposable dis = authService.login(username, password)
            .observeOn(fx_Scheduler)
            .subscribe(
                this::handleResponseUserLoggedIn,
                error -> {
                    ErrorHandler handler = new ErrorHandler()
                        .defaultHandler(throwable ->
                            Dialog.error(throwable, "Login failed"));
                    handler.handle(error);
                    registerProgressIndicator.setVisible(false);
                }
            );
        disposables.subscribe(dis);
    }

    /**
     * Handles the UI response when a user is logged in successfully.
     *
     * @param loginResult the login result
     */
    private void handleResponseUserLoggedIn(LoginResult loginResult) {
        webSocketBus.initConnection();
        app.show("/login/mainMenu");
        disposables.subscribe(userService.setStatus(loginResult.toUser(), "online").subscribe(
            user ->
                log.info("Register", "Set status to ONLINE for user: {}", user._id()),
            error -> log.error("Register",
                "Failed to set status to ONLINE for user: {}", error.getMessage())
        ));
    }

    /**
     * Handles the error when the server is unreachable.
     *
     * @param e the exception which was thrown
     */
    private void handleErrorServerError(IOException e) {
        messageBar.setText("Server unreachable. Please try again later.");
    }

    /**
     * Handles the error when the rate limit is reached.
     *
     * @param e the exception which was thrown
     */
    private void handleRateLimitReached(HttpException e) {
        Dialog.error(e, "Rate Limit Reached");
    }

    /**
     * Handles the error when the user already exists.
     *
     * @param e the exception which was thrown
     */
    private void handleErrorUserAlreadyExists(HttpException e) {
        messageBar.setText("Username already taken. Please choose another.");
        DesignUtil.shake(usernameField, 50);
    }

    /**
     * Handles the error if the password is too short
     *
     * @param e the exception which was thrown
     */
    private void handleErrorPasswordTooShort(HttpException e) {
        messageBar.setText("Password is too short");

    }

    /**
     * Updates the sign-up button activation state based on the input fields.
     */
    private void updateSignUpButton() {
        boolean isUsernameEmpty = usernameField.getText().isEmpty();
        boolean isPassword1Empty = passwordField1.getText().isEmpty();
        boolean isPassword2Empty = passwordField2.getText().isEmpty();
        boolean isSignUpButtonDisabled =
            isUsernameEmpty || isPassword1Empty || isPassword2Empty;
        signUpButton.setDisable(isSignUpButtonDisabled);
    }
}
