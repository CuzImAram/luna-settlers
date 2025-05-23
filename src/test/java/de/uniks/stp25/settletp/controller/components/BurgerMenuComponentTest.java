package de.uniks.stp25.settletp.controller.components;

import de.uniks.stp25.settletp.controller.auth.AvatarPickerComponent;
import de.uniks.stp25.settletp.controller.menu.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.enums.Status;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.REST.UserService;
import io.reactivex.rxjava3.core.Observable;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.testfx.util.WaitForAsyncUtils;

import java.lang.reflect.Field;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;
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
    @Mock
    AvatarPickerComponent avatarPickerComponent;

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

        // inject avatar picker
        Field avatarField = BurgerMenuComponent.class.getDeclaredField("avatarPickerComponent");
        avatarField.setAccessible(true);
        avatarField.set(component, avatarPickerComponent);

        // Stub to return a test user
        User user = new User("testId", "Hans", "online", null, "", "");
        when(tokenProvider.getCurrentUser()).thenReturn(user);
        when(userService.setStatus(any(User.class), any(Status.class)))
            .thenReturn(Observable.empty());
    }

    @Test
    public void testStatusToggle() {
        // Simulate a click on the status label and verify that the status toggles from online to offline
        Platform.runLater(() -> {
            component.handleStatusLabelClick(mock(MouseEvent.class));
            verify(userService).setStatus(tokenProvider.getCurrentUser(), Status.OFFLINE);
        });

        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    public void testMenuToggle() throws Exception {
        // Verify that the menu becomes visible after the first click and hidden after the second
        CompletableFuture<Void> future = new CompletableFuture<>();

        Platform.runLater(() -> {
            try {
                component.prepare(new StackPane(), new Button());
                assertFalse(component.isVisible()); // Initially hidden

                component.menuButton.fire(); // Open menu
                waitForTransitionAndThen(() -> {
                    assertTrue(component.isVisible()); // Menu should now be visible

                    component.menuButton.fire(); // Close menu
                    waitForTransitionAndThen(() -> {
                        assertFalse(component.isVisible()); // Menu should now be hidden
                        future.complete(null);
                    });
                });
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });

        future.get();
    }

    @Test
    public void testClickBlockerClosesMenu() throws Exception {
        // Verify that clicking the background (clickBlocker) closes the menu
        CompletableFuture<Void> future = new CompletableFuture<>();

        Platform.runLater(() -> {
            try {
                component.prepare(new StackPane(), new Button());
                component.menuButton.fire(); // Open menu

                waitForTransitionAndThen(() -> {
                    assertTrue(component.isVisible()); // Ensure it is open

                    component.handleClickBlocker(mock(MouseEvent.class)); // Simulate background click
                    waitForTransitionAndThen(() -> {
                        assertFalse(component.isVisible()); // Should now be closed
                        future.complete(null);
                    });
                });
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });

        future.get();
    }

    @Test
    public void testInitialStatusLabel() {
        // Ensure the status label reflects the current user's status on prepare
        when(tokenProvider.getCurrentUser()).thenReturn(new User("id", "Hans", "offline", null, "", ""));

        Platform.runLater(() -> {
            component.prepare(new StackPane(), new Button());
            assertEquals("Status: offline", component.statusLabel.getText());
        });

        WaitForAsyncUtils.waitForFxEvents();
    }

    // Waits 250ms before executing the given action (to match transition animation duration)
    private void waitForTransitionAndThen(Runnable action) {
        // This delay matches the duration of the menu's transition animation
        PauseTransition pause = new PauseTransition(Duration.millis(250));
        pause.setOnFinished(e -> action.run());
        pause.play();
    }

}
