package de.uniks.stp25.settletp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.auth.AvatarPickerComponent;
import de.uniks.stp25.settletp.controller.auth.RegisterController;
import de.uniks.stp25.settletp.controller.menu.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.CreateUserDto;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.dto.UpdateUserDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.repositories.UserRepository;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AvatarUtil;
import io.reactivex.rxjava3.core.Observable;
import java.io.IOException;
import java.util.List;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import retrofit2.HttpException;
import retrofit2.Response;

import javax.inject.Provider;

/**
 * Test class for RegisterController.
 */
@ExtendWith(MockitoExtension.class)
public class RegisterControllerTest extends ControllerTest {

    @Mock
    AuthRepository mockAuthRepository;

    @Mock
    UserRepository mockUserRepository;

    @Mock
    TokenProvider mockTokenProvider;

    @Spy
    @InjectMocks
    AuthService authService; // ← realer Service, bekommt gemocktes Repository

    @Spy
    @InjectMocks
    UserService userService; // ← realer Service, bekommt gemocktes Repository

    @InjectMocks
    RegisterController registerController;

    AvatarPickerComponent apc;

    @Spy
    Provider<AvatarPickerComponent> avatarPickerComponentProvider = spyProvider(() -> {
        apc = new AvatarPickerComponent();
        apc.previewButton = new Button();
        apc.blocker = new Region();
        apc.tokenProvider = mockTokenProvider;
        return apc;
    });

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        // Inject avatar picker and show registration view
        registerController.avatarPickerComponentProvider = avatarPickerComponentProvider;
        app.show(registerController);
    }

    @BeforeEach
    public void selectDefaultAvatar() {
        // Ensure a non-generic avatar is selected for most tests
        registerController.selectedAvatarString.setValue("dummyAvatarBase64");
    }

    @Test
    public void testSuccessfulRegistration() {
        /*
         START
         Hans sees the Sign Up screen with fields for username, password, confirm password, and “SIGN UP” button.
         */

        // Arrange:
        User createdUser = new User("1", "Hans", "offline", "0", "0", null);
        // Stub user creation with any avatar value
        when(mockUserRepository.postUser(any(CreateUserDto.class)))
            .thenReturn(Observable.just(createdUser));

        LoginResult fakeLoginResult = new LoginResult(
            "2025-05-10T00:00:00Z",
            "2025-05-10T01:00:00Z",
            "1",
            "Hans",
            "offline",
            null,
            "accessToken",
            "refreshToken"
        );
        when(mockAuthRepository.login(any(LoginDto.class)))
            .thenReturn(Observable.just(fakeLoginResult));

        User modifiedUser = new User("1", "Hans", "online", "0", "0", null);
        when(mockUserRepository.patchUser(
            "1",
            new UpdateUserDto(
                "Hans",
                "online",
                null,
                null)))
            .thenReturn(Observable.just(modifiedUser));

        /*
         ACTION
         Hans enters username “Hans” and password “ValidPass1!” into both password fields. He clicks “SIGN UP.”
         */
        clickOn("#usernameField").write("Hans");
        clickOn("#passwordField1").write("ValidPass1!");
        clickOn("#passwordField2").write("ValidPass1!");
        clickOn("#signUpButton");

        waitForFxEvents();

        /*
         RESULT
         Hans’s new account is created.
         He is automatically logged in.
         He sees the Lobby screen.
         */

        verify(mockUserRepository, times(1)).patchUser(
            eq("1"), // user _id
            eq(new UpdateUserDto("Hans", "online", null, null))
        );

        verify(mockUserRepository, times(1)).postUser(any(CreateUserDto.class));
        verify(mockAuthRepository, times(1)).login(any(LoginDto.class));
        verify(app, times(1)).show("/login/mainLobby");
    }

    @Test
    public void testInvalidPasswords() {
        /*
         START
         Bob sees the Sign Up screen with fields for username, password, confirm password and the “SIGN UP” button.
         */

        /*
         ACTION + RESULT
         Bob enters username “Bob” and tries invalid passwords.
         For each attempt, the Sign Up screen immediately shows an error message
         and Bob is not signed up (no navigation happens).
         */

        attemptInvalidPassword("V1d!", "Password must be at least 8 characters long.");
        attemptInvalidPassword("validpass1!",
            "Password must contain at least one uppercase letter (A–Z).");
        attemptInvalidPassword("VALIDPASS1!",
            "Password must contain at least one lowercase letter (a–z).");
        attemptInvalidPassword("ValidPass!", "Password must contain at least one digit (0–9).");
        attemptInvalidPassword("ValidPass1",
            "Password must contain at least one special character (e.g., !, @, #, $, %…).");
        attemptInvalidPassword("Valid Pass1!", "Password must not contain spaces.");
    }

    private void attemptInvalidPassword(String password, String expectedMessage) {
        // Reset fields before each attempt
        clickOn("#usernameField").eraseText(10).write("Bob");
        clickOn("#passwordField1").eraseText(20).write(password);
        clickOn("#passwordField2").eraseText(20).write(password);
        clickOn("#signUpButton");

        waitForFxEvents();

        // Check that the correct error message is displayed
        assertEquals(expectedMessage, lookup("#messageBar").queryLabeled().getText());

        // Ensure user is NOT navigated to Lobby
        verify(app, times(0)).show("/login/mainLobby");
    }

    @Test
    public void testGoToLoginScreen() {
        /*
         START
         Hans sees the Sign Up screen and the link “Already have an account? Log in to continue your adventure.”
         */

        /*
         ACTION
         Hans clicks that link.
         */
        clickOn("#loginButton");  // assuming this is the fx:id of the link/button

        waitForFxEvents();

        /*
         RESULT
         The Login screen appears.
         */
        verify(app, times(1)).show("/login/login");
    }

    @Test
    public void testServerUnreachableDuringRegistration() {
        /*
         START
         Hans sees the Sign Up screen. The game server is down.
         */

        // Arrange:
        // Simuliere Server-Down (z.B. IOException oder UnknownHostException)
        when(mockUserRepository.postUser(any())).thenReturn(
            Observable.error(new IOException("Server unreachable")));

        /*
         ACTION
         Hans enters username “Hans” and password “ValidPass1!” into both password fields and clicks “SIGN UP.”
         */
        clickOn("#usernameField").write("Hans");
        clickOn("#passwordField1").write("ValidPass1!");
        clickOn("#passwordField2").write("ValidPass1!");
        clickOn("#signUpButton");

        waitForFxEvents();

        /*
         RESULT
         A loading spinner appears briefly, then an error message “Server unreachable. Please try again later.” appears on the Sign Up screen.
         */
        String message = lookup("#messageBar").queryLabeled().getText();
        assertEquals("Server unreachable. Please try again later.", message);
    }

    @Test
    public void testUsernameAlreadyTaken() {
        /*
         START
         Bob sees the Sign Up screen.
         */

        // Arrange:
        // Simuliere 409 Conflict vom Server (Username bereits vergeben)
        HttpException conflictException = new HttpException(
            Response.error(409, ResponseBody.create(null, "")));
        when(mockUserRepository.postUser(any())).thenReturn(Observable.error(conflictException));

        /*
         ACTION
         Bob enters username “Hans” (already registered) and password “ValidPass1!” into both password fields and clicks “SIGN UP.”
         */
        clickOn("#usernameField").write("Hans");
        clickOn("#passwordField1").write("ValidPass1!");
        clickOn("#passwordField2").write("ValidPass1!");
        clickOn("#signUpButton");

        waitForFxEvents();

        /*
         RESULT
         The Sign Up screen shows an inline error under the username field:
         “Username already taken. Please choose another.”
         */
        String errorText = lookup("#messageBar").queryLabeled().getText();
        assertEquals("Username already taken. Please choose another.", errorText);
    }

    @Test
    public void testChooseAvatarUpdatesPreviewAndHighlight() {
        // Open the avatar picker overlay
        clickOn("#chooseIconButton");
        waitForFxEvents();
        // Ensure the avatar grid is visible
        GridPane avatarGrid = lookup("#avatarGrid").queryAs(GridPane.class);
        assertTrue(avatarGrid.isVisible(),
            "Avatar grid should be visible after clicking chooseIconButton");
        // Determine first non-default avatar button ID (skip generic default)
        List<String> paths = AvatarUtil.getAvatarResourcePaths().stream()
            .filter(p -> !p.endsWith("default_avatar.png"))
            .collect(java.util.stream.Collectors.toList());
        assertFalse(paths.isEmpty(), "No non-default avatar resources found");
        String firstPath = paths.get(0);
        String filename = firstPath.substring(firstPath.lastIndexOf('/') + 1);
        String idName = filename.contains(".")
            ? filename.substring(0, filename.lastIndexOf('.'))
            : filename;
        String buttonId = "#avatar-" + idName;
        // Capture the preview graphic before selection
        javafx.scene.control.Button chooseBtn = lookup("#chooseIconButton").queryButton();
        javafx.scene.Node graphicBefore = chooseBtn.getGraphic();
        // Click the first avatar and wait
        clickOn(buttonId);
        waitForFxEvents();
        // The preview button graphic should have been replaced
        javafx.scene.Node graphicAfter = chooseBtn.getGraphic();
        assertNotSame(graphicBefore, graphicAfter,
            "Preview graphic should be replaced upon avatar selection");
        // The preview button should be highlighted
        Button previewBtn = lookup("#chooseIconButton").queryButton();
        String previewStyle = previewBtn.getStyle();
        assertTrue(previewStyle.contains("-fx-border-color: #39A7DF"),
            "Preview button should be highlighted with border-color #39A7DF");
    }

    @Test
    public void testChooseAvatarCancel() {
        // Open the avatar picker overlay
        clickOn("#chooseIconButton");
        waitForFxEvents();
        // Ensure the avatar picker is visible
        assertTrue(apc.isVisible(),
            "Avatar grid should be visible after clicking chooseIconButton");
        // Click the cancel button
        clickOn("#cancelButton");
        waitForFxEvents();
        // The avatar picker should no longer be visible
        assertFalse(apc.isVisible(),
            "Avatar grid should not be visible after clicking cancelButton");
        // check value
        assertEquals("", registerController.selectedAvatarString.getValue());
    }

    @Test
    public void testSignupWithGenericAvatarFails() {
        /*
         START
         Hans is on the Sign Up screen with the generic avatar selected (no custom icon).
         ACTION
         Hans fills in username and matching passwords and clicks SIGN UP.
         RESULT
         The Sign Up screen shows an inline error: "Please select a unique, non-generic avatar before proceeding."
         No network call to createUser is made.
        */
        // Ensure generic avatar (empty selection)
        assertEquals("dummyAvatarBase64", registerController.selectedAvatarString.getValue());
        // Fill in valid username and passwords
        clickOn("#usernameField").write("Hans");
        clickOn("#passwordField1").write("ValidPass1!");
        clickOn("#passwordField2").write("ValidPass1!");
        // Use generic avatar (no selection)
        registerController.selectedAvatarString.setValue("");
        // Attempt to sign up with generic avatar
        clickOn("#signUpButton");
        waitForFxEvents();
        // Assert: no createUser network call
        verify(mockUserRepository, times(0)).postUser(any());
        // Assert: error message is shown
        assertEquals(
            "Please select a unique, non-generic avatar before proceeding",
            lookup("#messageBar").queryLabeled().getText()
        );
        // Assert: progress indicator is hidden
        javafx.scene.control.ProgressIndicator pi = lookup("#registerProgressIndicator")
            .queryAs(javafx.scene.control.ProgressIndicator.class);
        assertFalse(pi.isVisible(), "Progress indicator should be hidden after validation error");
    }


    @Test
    public void testSignupLeadingSpacesSuccess() {
        // Stub createUser and login for a successful "Alice" registration
        User alice = new User("1", "Alice", "offline",  "0", "0", null);
        when(mockUserRepository.postUser(any())).thenReturn(Observable.just(alice));
        LoginResult loginAlice = new LoginResult(
            "2025-01-01T00:00:00Z", "2025-01-01T01:00:00Z", "1",
            "Alice", "offline", null,  "access", "refresh"
        );
        when(mockAuthRepository.login(any())).thenReturn(Observable.just(loginAlice));
        User modifiedUser = new User("1", "Alice", "online", "0", "0", null);
        when(mockUserRepository.patchUser(
            "1",
            new UpdateUserDto(
                "Alice",
                "online",
                null,
                null)))
            .thenReturn(Observable.just(modifiedUser));

        // Leading spaces should be trimmed
        clickOn("#usernameField").eraseText(20).write("  Alice");
        clickOn("#passwordField1").eraseText(20).write("ValidPass1!");
        clickOn("#passwordField2").eraseText(20).write("ValidPass1!");
        clickOn("#signUpButton");
        waitForFxEvents();
        verify(app, times(1)).show("/login/mainLobby");
    }

    @Test
    public void testSignupInternalSpacesError() {
        // Internal space should trigger validation error
        clickOn("#usernameField").eraseText(20).write("Alice Smith");
        clickOn("#passwordField1").eraseText(20).write("ValidPass1!");
        clickOn("#passwordField2").eraseText(20).write("ValidPass1!");
        clickOn("#signUpButton");
        waitForFxEvents();
        assertEquals("Username must not contain spaces",
            lookup("#messageBar").queryLabeled().getText());
        verify(app, times(0)).show("/login/mainLobby");
    }

    @Test
    public void testSignupTrailingSpacesSuccess() {
        // Stub createUser and login again for trailing spaces
        User alice = new User("1", "Alice", "offline",  "0", "0", null);
        when(mockUserRepository.postUser(any())).thenReturn(Observable.just(alice));
        LoginResult loginAlice = new LoginResult(
            "2025-01-01T00:00:00Z", "2025-01-01T01:00:00Z", "1",
            "Alice", "offline", null,  "access", "refresh"
        );
        when(mockAuthRepository.login(any())).thenReturn(Observable.just(loginAlice));
        User modifiedUser = new User("1", "Alice", "online",  "0", "0", null);
        when(mockUserRepository.patchUser(
            "1",
            new UpdateUserDto(
                "Alice",
                "online",
                null,
                null)))
            .thenReturn(Observable.just(modifiedUser));

        clickOn("#usernameField").eraseText(20).write("Alice  ");
        clickOn("#passwordField1").eraseText(20).write("ValidPass1!");
        clickOn("#passwordField2").eraseText(20).write("ValidPass1!");
        clickOn("#signUpButton");
        waitForFxEvents();
        verify(app, times(1)).show("/login/mainLobby");
    }


}