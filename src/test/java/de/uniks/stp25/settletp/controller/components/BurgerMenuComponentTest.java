package de.uniks.stp25.settletp.controller.components;

import de.uniks.stp25.settletp.controller.menu.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.enums.Status;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.REST.UserService;
import io.reactivex.rxjava3.core.Observable;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.testfx.util.WaitForAsyncUtils;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class BurgerMenuComponentTest {

    @BeforeAll
    public static void initJfx() throws InterruptedException {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException ignored) {
            // already started, ignore
        }
    }

    @Mock
    private UserService userService;

    @Mock
    private TokenProvider tokenProvider;

    @InjectMocks
    private BurgerMenuComponent component;

    @BeforeEach
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // Inject the status label
        Label label = new Label("Status: online");
        Field statusField = BurgerMenuComponent.class.getDeclaredField("statusLabel");
        statusField.setAccessible(true);
        statusField.set(component, label);

        // Stub to return a test user
        User user = new User("testId", "Hans", "online", null, "", "", null);
        when(tokenProvider.getCurrentUser()).thenReturn(user);
        when(userService.setStatus(any(User.class), any(Status.class)))
            .thenReturn(Observable.empty());
    }

    @Test
    public void testStatusToggle() {
        Platform.runLater(() -> {
            // Trigger the toggle
            component.handleStatusLabelClick(mock(MouseEvent.class));

            // Verify the service call toggles to OFFLINE
            verify(userService).setStatus(tokenProvider.getCurrentUser(), Status.OFFLINE);
        });

        WaitForAsyncUtils.waitForFxEvents();
    }
}
