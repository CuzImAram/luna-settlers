package de.uniks.stp25.settletp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import de.uniks.stp25.settletp.controller.auth.RegisterController;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.testfx.util.WaitForAsyncUtils;

/**
 * UI tests for RegisterController.
 */
@ExtendWith(MockitoExtension.class)
public class RegisterControllerTest extends ControllerTest {

    protected RegisterController registerController;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        // obtain a Dagger-created controller with all dependencies
        registerController = testComponent.registerController().get();
        // use synchronous scheduler for RxJava to make subscribe callbacks immediate
        registerController.fx_Scheduler = io.reactivex.rxjava3.schedulers.Schedulers.trampoline();
        app.show(registerController);
    }

    @Test
    public void testUsernameWithSpacesShowsError() {
        // enter invalid username
        clickOn("#usernameField").write("has space");
        clickOn("#passwordField1").write("Password1!");
        clickOn("#passwordField2").write("Password1!");
        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Username must not contain spaces", msg.getText());
        assertFalse(
            lookup("#registerProgressIndicator").queryAs(ProgressIndicator.class).isVisible());
    }

    @Test
    public void testPasswordsDoNotMatchShowsError() {
        clickOn("#usernameField").write("user");
        clickOn("#passwordField1").write("Password1!");
        clickOn("#passwordField2").write("Different1!");
        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Passwords do not match", msg.getText());
        assertFalse(
            lookup("#registerProgressIndicator").queryAs(ProgressIndicator.class).isVisible());
    }

    @Test
    public void testPasswordTooShortShowsError() {
        clickOn("#usernameField").write("user");
        clickOn("#passwordField1").write("short");
        clickOn("#passwordField2").write("short");
        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Password must be at least 8 characters long.", msg.getText());
    }

    @Test
    public void testNoAvatarSelectedShowsError() {
        clickOn("#usernameField").write("user");
        clickOn("#passwordField1").write("Password1!");
        clickOn("#passwordField2").write("Password1!");
        // no avatar selected: selectedAvatarString empty
        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Please select a unique, non-generic avatar before proceeding", msg.getText());
    }

    @Test
    public void testSuccessfulRegistrationNavigatesToMainLobby() {
        // prepare input
        clickOn("#usernameField").write("newUser");
        clickOn("#passwordField1").write("Password1!");
        clickOn("#passwordField2").write("Password1!");
        // simulate avatar selection by setting property directly
        registerController.selectedAvatarString.set("avatarBase64");
        // intercept app.show
        doReturn(null).when(app).show(any(String.class));
        // perform
        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        verify(app).show("/login/mainLobby");
    }

    @Test
    public void testErrorPasswordTooShortFromServer() {
        // setup valid inputs and avatar
        clickOn("#usernameField").write("user");
        clickOn("#passwordField1").write("ShortPassword1!");
        clickOn("#passwordField2").write("ShortPassword1!");
        registerController.selectedAvatarString.set("avatarBase64");

        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Password is too short", msg.getText());
    }

    @Test
    public void testErrorUserAlreadyExistsFromServer() {
        clickOn("#usernameField").write("existingUser");
        clickOn("#passwordField1").write("Password1!");
        clickOn("#passwordField2").write("Password1!");
        registerController.selectedAvatarString.set("avatarBase64");

        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Username already taken. Please choose another.", msg.getText());
    }

    @Test
    public void testErrorRateLimitShowsNoMessage() {
        clickOn("#usernameField").write("RateLimit");
        clickOn("#passwordField1").write("Password1!");
        clickOn("#passwordField2").write("Password1!");
        registerController.selectedAvatarString.set("avatarBase64");

        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("", msg.getText());
        assertFalse(
            lookup("#registerProgressIndicator").queryAs(ProgressIndicator.class).isVisible());
    }

    @Test
    public void testErrorServerUnreachableShowsMessage() {
        clickOn("#usernameField").write("IO");
        clickOn("#passwordField1").write("Password1!");
        clickOn("#passwordField2").write("Password1!");
        registerController.selectedAvatarString.set("avatarBase64");

        clickOn("#signUpButton");
        WaitForAsyncUtils.waitForFxEvents();
        Label msg = lookup("#messageBar").queryAs(Label.class);
        assertEquals("Server unreachable. Please try again later.", msg.getText());
    }

    @Test
    public void testTogglePasswordVisibility1() {
        // initial state
        assertTrue(lookup("#passwordField1").queryAs(PasswordField.class).isVisible());
        assertFalse(lookup("#passwordVisibleField1").queryAs(TextField.class).isVisible());
        clickOn("#togglePassword1Button");
        WaitForAsyncUtils.waitForFxEvents();
        assertFalse(lookup("#passwordField1").queryAs(PasswordField.class).isVisible());
        assertTrue(lookup("#passwordVisibleField1").queryAs(TextField.class).isVisible());
        clickOn("#togglePassword1Button");
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup("#passwordField1").queryAs(PasswordField.class).isVisible());
        assertFalse(lookup("#passwordVisibleField1").queryAs(TextField.class).isVisible());
    }

    @Test
    public void testTogglePasswordVisibility2() {
        assertTrue(lookup("#passwordField2").queryAs(PasswordField.class).isVisible());
        assertFalse(lookup("#passwordVisibleField2").queryAs(TextField.class).isVisible());
        clickOn("#togglePassword2Button");
        WaitForAsyncUtils.waitForFxEvents();
        assertFalse(lookup("#passwordField2").queryAs(PasswordField.class).isVisible());
        assertTrue(lookup("#passwordVisibleField2").queryAs(TextField.class).isVisible());
        clickOn("#togglePassword2Button");
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(lookup("#passwordField2").queryAs(PasswordField.class).isVisible());
        assertFalse(lookup("#passwordVisibleField2").queryAs(TextField.class).isVisible());
    }
}