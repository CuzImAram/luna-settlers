package de.uniks.stp25.settletp.controller;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER_LOGIN_RESULT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import de.uniks.stp25.settletp.controller.auth.LoginController;
import de.uniks.stp25.settletp.model.dto.LoginDto;
import io.reactivex.rxjava3.core.Observable;
import retrofit2.HttpException;
import retrofit2.Response;
import okhttp3.ResponseBody;
import org.testfx.util.WaitForAsyncUtils;
import javafx.scene.Node;
import javafx.scene.control.Label;
import static org.junit.jupiter.api.Assertions.*;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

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
        // stub successful login
        when(testComponent.authRepository().login(any(LoginDto.class)))
            .thenReturn(Observable.just(OWN_USER_LOGIN_RESULT));
        // prevent real navigation
        doReturn(null).when(app).show(any(String.class));
        // perform login
        clickOn("#usernameField").write("testUser");
        clickOn("#passwordField").write("TestPass1234!");
        clickOn("#signInButton");
        WaitForAsyncUtils.waitForFxEvents();
        // verify correct navigation call
        verify(app).show("/login/mainLobby/");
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

}
