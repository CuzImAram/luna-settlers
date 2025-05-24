// src/test/java/de/uniks/stp25/settletp/controller/LoginControllerTest.java
package de.uniks.stp25.settletp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Order;

import de.uniks.stp25.settletp.controller.auth.LoginController;
import de.uniks.stp25.settletp.model.LoginResult;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.services.REST.AuthService;
import io.reactivex.rxjava3.core.Observable;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.List;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import retrofit2.HttpException;

@ExtendWith(MockitoExtension.class)
@TestMethodOrder(OrderAnnotation.class)
public class LoginControllerTest extends ControllerTest {
    /**
     * Ensures the stage is at a known size and that the main login controls
     * are actually visible before any other tests run.  Having this ordered test
     * guards against head‑less environments where the scene might not be shown
     * unless the window is explicitly sized.
     */
    @Test
    @Order(1)
    public void testStageSizeAndInitialVisibility() {
        // Resize the primary stage to 900×600
        interact(() -> {
            Stage stage = (Stage) lookup("#usernameField")
                    .query()
                    .getScene()
                    .getWindow();
            stage.setWidth(900);
            stage.setHeight(600);
        });

        waitForFxEvents();

        Stage stage = (Stage) lookup("#usernameField")
                .query()
                .getScene()
                .getWindow();

        // Verify the size
        assertEquals(900, stage.getWidth(), 0.1);
        assertEquals(600, stage.getHeight(), 0.1);

        // Verify that the critical login controls are visible
        assertTrue(lookup("#usernameField").query().isVisible(),
                "Username field should be visible");
        assertTrue(lookup("#passwordField").query().isVisible(),
                "Password field should be visible");
        assertTrue(lookup("#signInButton").query().isVisible(),
                "Sign‑in button should be visible");
    }

    @Mock
    AuthRepository mockAuthRepository;

    @Mock
    TokenProvider mockTokenProvider;

    @Spy
    @InjectMocks
    AuthService authService;

    @InjectMocks
    LoginController loginController;

    @Override
    public void start(Stage stage) throws Exception {
        // create mocks
        super.start(stage);


        app.show(loginController);

    }

    @Test
    public void testSuccessfulLogin() {
        /*
        START
        Hans has launched Luna Settlers.
        He sees the Login screen.
        He already has an account named “Hans” with password “ValidPass1!”.
         */
        LoginResult fakeResult = new LoginResult(
            "00:00:00",
            "00:00:00",
            "1",
            "Hans",
            "online",
            "avatar.png",
            "accessToken",
            "refreshToken"
        );
        when(mockAuthRepository.login(any(LoginDto.class)))
            .thenReturn(Observable.just(fakeResult));

        /*
        ACTION
        Hans enters his username “Hans” and his password “ValidPass1!”.
        He clicks “SIGN IN”.
         */
        clickOn("#usernameField").write("Hans");
        clickOn("#passwordField").write("ValidPass1!");
        clickOn("#signInButton");

        /*
        RESULT
        Hans is now logged in.
        He sees the Lobby screen.
         */
        waitForFxEvents();
        verify(app, times(1)).show("/login/mainLobby/");
    }

    @Test
    public void testWrongPassword() {
        /*
        START
        Hans has launched Luna Settlers.
        He sees the Login screen.
        He already has an account named “Hans” with password “ValidPass1!”.
         */
        HttpException unauthorized = new HttpException(
            retrofit2.Response.error(401, okhttp3.ResponseBody.create(null, "")));
        when(mockAuthRepository.login(any(LoginDto.class)))
            .thenReturn(Observable.error(unauthorized));

        /*
        ACTION
        Hans enters his username “Hans” and his password “WrongPass!”.
        He clicks “SIGN IN”.
         */
        clickOn("#usernameField").write("Hans");
        clickOn("#passwordField").write("WrongPass!");
        clickOn("#signInButton");

        // Wait for UI thread to process
        waitForFxEvents();

        /*
        RESULT
        The Login screen shows an error message “Invalid password.
        Please try again.”
         */
        assertEquals("Invalid password. Please try again.",
            lookup("#messageBar").queryLabeled().getText());
    }

    @Test
    public void testRateLimiting() {
        /*
        START
        Clara has launched Luna Settlers.
        She sees the Login screen.
        She does not have an account.
         */

        HttpException rateLimit = new HttpException(
            retrofit2.Response.error(401, okhttp3.ResponseBody.create(null, "")));
        when(mockAuthRepository.login(any(LoginDto.class)))
            .thenReturn(Observable.error(rateLimit));

        /*
        ACTION
        Clara enters username “ClaraX” and password “SomePass123!” and clicks “SIGN IN”.
         */
        clickOn("#usernameField").write("ClaraX");
        clickOn("#passwordField").write("SomePass123!");
        clickOn("#signInButton");
        // Wait for UI thread to process
        waitForFxEvents();

        /*
        RESULT
        The Login screen shows an error message “User does not exist. Please try again.”
         */
        assertEquals("Invalid password. Please try again.",
            lookup("#messageBar").queryLabeled().getText());
    }

    @Test
    public void testWrongUsername() {
        // TODO erstmal nicht testbar
    }

    @Test
    public void testNoConnection() {
        /*
         * START
         * Hans has launched Luna Settlers.
         * He sees the Login screen.
         * His account "Hans" with password "ValidPass1!" exists.
         * The network is unstable.
         */

        // Simulate a network connection failure (IOException wrapped as RuntimeException for simplicity)
        Throwable networkError = new UnknownHostException("Failed to connect to server");
        when(mockAuthRepository.login(any(LoginDto.class)))
            .thenReturn(Observable.error(networkError));

        /*
         * ACTION
         * Hans enters his username "Hans" and password "ValidPass1!" and clicks "SIGN IN".
         */
        clickOn("#usernameField").write("Hans");
        clickOn("#passwordField").write("ValidPass1!");
        clickOn("#signInButton");

        // Wait for UI thread to process
        waitForFxEvents();

        /*
         * RESULT
         * A loading indicator appears briefly,
         * then an error message "Connection failed. Please check your internet connection and try again." appears on the Login screen.
         */
        assertEquals("Connection failed. Please check your internet connection and try again.",
            lookup("#messageBar").queryLabeled().getText(),
            "Login screen should display connection error after network failure");
    }

    @Test
    public void testServerUnreachable() {
    /*
     START
     Hans has launched Luna Settlers.
     He sees the Login screen.
     His account “Hans” with password “ValidPass1!” exists.
     The game server is down or unreachable.
     */

        // Arrange: simulate server unreachable error (e.g., IOException)
        IOException serverDownException = new IOException("Server unreachable");
        when(mockAuthRepository.login(any(LoginDto.class)))
            .thenReturn(Observable.error(serverDownException));

    /*
     ACTION
     Hans enters his username “Hans” and password “ValidPass1!” and clicks “SIGN IN”.
     */
        clickOn("#usernameField").write("Hans");
        clickOn("#passwordField").write("ValidPass1!");
        clickOn("#signInButton");

        // Wait for UI thread to process
        waitForFxEvents();

    /*
     RESULT
     A loading indicator appears briefly, then an error message
     “Server unreachable. Please try again later.” appears on the Login screen.
     */
        assertEquals("Server unreachable. Please try again later.",
            lookup("#messageBar").queryLabeled().getText());
    }

    @Test
    public void testNavigateToSignUpFromLogin() {
        // Ensure login pane is visible
        javafx.scene.layout.VBox loginPane = lookup("#loginPane").queryAs(
            javafx.scene.layout.VBox.class);
        assertTrue(loginPane.isVisible(), "Login pane should be visible at start");

        // Click the "Sign up now" link
        clickOn("#registerButton");
        waitForFxEvents();

        // Ensure register pane is visible
        javafx.scene.layout.VBox registerPane = lookup("#registerPane").queryAs(
            javafx.scene.layout.VBox.class);
        assertTrue(registerPane.isVisible(), "Register pane should be visible after navigation");
    }
}