package de.uniks.stp25.settletp.controller.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import de.uniks.stp25.settletp.controller.ControllerTest;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.testfx.util.WaitForAsyncUtils;

@ExtendWith(MockitoExtension.class)
public class LoginControllerTest extends ControllerTest {

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        // show login screen via Dagger routing (uses TestComponent mocks)
        app.show("/login/login");
    }

    @Test
    public void testSuccessfulLogin() {
        // prevent real navigation
        doReturn(null).when(app).show(any(String.class));
        // perform login
        clickOn("#usernameField").write("own user");
        clickOn("#passwordField").write("TestPass1234!");
        clickOn("#signInButton");
        WaitForAsyncUtils.waitForFxEvents();
        // verify correct navigation call
        verify(app).show("/login/mainMenu");
    }

    @Test
    public void testSignInButtonEnablement() {
        // at start, sign-in disabled
        assertTrue(lookup("#signInButton").queryButton().isDisabled());
        clickOn("#usernameField").write("user");
        assertTrue(lookup("#signInButton").queryButton().isDisabled());
        clickOn("#passwordField").write("pass");
        assertFalse(lookup("#signInButton").queryButton().isDisabled());
    }

    @Test
    public void testTogglePasswordVisibility() {
        Node pwField = lookup("#passwordField").query();
        Node pwVisible = lookup("#passwordVisibleField").query();
        assertTrue(pwField.isVisible());
        assertFalse(pwVisible.isVisible());
        clickOn("#toggleEye");
        WaitForAsyncUtils.waitForFxEvents();
        assertFalse(pwField.isVisible());
        assertTrue(pwVisible.isVisible());
        clickOn("#toggleEye");
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(pwField.isVisible());
        assertFalse(pwVisible.isVisible());
    }

    @Test
    public void testInvalidCredentialsShowsError() {
        clickOn("#usernameField").write("user");
        clickOn("#passwordField").write("wrongPass");
        clickOn("#signInButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Invalid password. Please try again.", msg.getText());
        assertFalse(lookup("#loginProgressIndicator").queryAs(ProgressIndicator.class).isVisible());
    }

    @Test
    public void testPasswordTooShortShowsError() {
        clickOn("#usernameField").write("user");
        clickOn("#passwordField").write("p");
        clickOn("#signInButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Password too short", msg.getText());
        assertFalse(lookup("#loginProgressIndicator").queryAs(ProgressIndicator.class).isVisible());
    }

    @Test
    public void testRateLimitShowsNoMessage() {
        clickOn("#usernameField").write("RateLimit");
        clickOn("#passwordField").write("pass");
        clickOn("#signInButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("", msg.getText());
        assertFalse(lookup("#loginProgressIndicator").queryAs(ProgressIndicator.class).isVisible());
    }

    @Test
    public void testUnknownHostShowsConnectionError() {
        clickOn("#usernameField").write("UnknownHost");
        clickOn("#passwordField").write("pass");
        clickOn("#signInButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Connection failed. Please check your internet connection and try again.",
            msg.getText());
        assertFalse(lookup("#loginProgressIndicator").queryAs(ProgressIndicator.class).isVisible());
    }

    @Test
    public void testServerNotFoundShowsError() {
        clickOn("#usernameField").write("IO");
        clickOn("#passwordField").write("pass");
        clickOn("#signInButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Server unreachable. Please try again later.", msg.getText());
        assertFalse(lookup("#loginProgressIndicator").queryAs(ProgressIndicator.class).isVisible());
    }
}
