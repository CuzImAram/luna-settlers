package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.controller.TestConstants.MESSAGE_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests for the BurgerMenuComponent covering open/close behavior, logout, status change, status
 * updates, and avatar selection.
 */
@ExtendWith(MockitoExtension.class)
public class BurgerMenuComponentTest extends ControllerTest {

    private BurgerMenuComponent burger;
    private final Subject<Event<User>> statusSubject = BehaviorSubject.create();
    private final Subject<Event<Message>> messageSubject = BehaviorSubject.create();

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        // set up a root pane for standalone burger menu
        StackPane root = new StackPane();
        Scene scene = new Scene(root, 800, 600);
        stage.setScene(scene);
        stage.show();

        // stub current user
        doReturn(OWN_USER).when(testComponent.tokenProvider()).getCurrentUser();
        // stub websocket bus streams used by BurgerMenuComponent

        Subject<Event<Friend>> friendWs = BehaviorSubject.create();
        doReturn(friendWs)
            .when(testComponent.webSocketBus())
            .friendEvents(any());

        Subject<Event<Message>> groupWs = BehaviorSubject.create();
        doReturn(groupWs)
            .when(testComponent.webSocketBus())
            .messageEvents(any());
        // stub websocket bus for status updates
        doReturn(statusSubject)
            .when(testComponent.webSocketBus())
            .userEvents(any());

        doReturn(messageSubject)
            .when(testComponent.webSocketBus())
            .messageEvents(any());

        // initialize and render burger menu component standalone
        Button menuButton = new Button();
        burger = app.initAndRender(
            // use main lobby controller's provider for BurgerMenuComponent
            testComponent.mainLobbyController().get().burgerMenuComponentProvider.get(),
            java.util.Map.of(
                "parent", root,
                "button", menuButton
            )
        );
        burger.fx_Scheduler = Schedulers.trampoline();
        // prepare component (setup visuals, listeners)
        Platform.runLater(burger::prepare);
        waitForFxEvents();
    }

    @Test
    public void testOpenCloseMenu() throws Exception {
        // initially hidden
        assertFalse(burger.isVisible());
        assertFalse(burger.isManaged());
        // open via burger button
        Platform.runLater(() -> burger.menuButton.fire());
        waitForFxEvents();
        assertTrue(burger.isVisible());
        assertTrue(burger.isManaged());
        // close via return button (slide-out animation takes time)
        Platform.runLater(() -> burger.burgerMenuReturnButton.fire());
        waitForFxEvents();
        Thread.sleep(300);
        waitForFxEvents();
        assertFalse(burger.isVisible());
        assertFalse(burger.isManaged());
    }

    @Test
    public void testCloseByClickBlocker() throws Exception {
        // open first
        Platform.runLater(() -> burger.menuButton.fire());
        waitForFxEvents();
        assertFalse(burger.clickBlocker.isDisable());
        // simulate click outside (slide-out animation applies)
        Platform.runLater(() -> burger.clickBlocker.getOnMouseClicked().handle(null));
        waitForFxEvents();
        Thread.sleep(300);
        waitForFxEvents();
        assertFalse(burger.isVisible());
        assertFalse(burger.isManaged());
    }

    @Test
    public void testLogoutFlow() throws Exception {
        // open menu to access logout button
        Platform.runLater(() -> burger.menuButton.fire());
        waitForFxEvents();
        // click logout
        Platform.runLater(() -> burger.logoutButton.fire());
        waitForFxEvents();
        // allow async callback to run
        Thread.sleep(200);
        waitForFxEvents();
        // verify navigation to login view
        verify(app, atLeastOnce()).show("/login/login");
    }

    @Test
    public void testChangeStatusFlow() {
        // initial status label
        assertEquals("Status: " + OWN_USER.status(), burger.changeStatusButton.getText());
        // click status button to toggle
        Platform.runLater(() -> burger.changeStatusButton.getOnMouseClicked().handle(null));
        waitForFxEvents();
        // verify service call for status change
        verify(testComponent.userRepository())
            .patchUser(eq(OWN_USER._id()), any());
    }

    @Test
    public void testStatusLabelUpdateFromWS() throws Exception {
        // simulate websocket status update with correct field order: id, name, status, createdAt, updatedAt, avatar
        User updated = new User(
            OWN_USER._id(), OWN_USER.name(),
            "online", OWN_USER.createdAt(), OWN_USER.updatedAt(), OWN_USER.avatar()
        );
        messageSubject.onNext(new Event<>("created", MESSAGE_2));
        Platform.runLater(() -> statusSubject.onNext(
            new Event<>("users." + OWN_USER._id() + ".updated", updated)
        ));
        waitForFxEvents();
        // allow nested scheduling (observeOn + Platform.runLater)
        Thread.sleep(200);
        waitForFxEvents();
        // label should reflect new status
        assertEquals("Status: online", burger.changeStatusButton.getText());
    }

    @Test
    public void testAvatarSelection() {
        // open menu to access avatar picker preview
        Platform.runLater(() -> burger.menuButton.fire());
        waitForFxEvents();
        // simulate selecting an avatar via the onSelect property
        String avatarData = "avatarBase64";
        Platform.runLater(() -> burger.avatarPickerComponent.onSelect.set(avatarData));
        waitForFxEvents();
        // verify service call for avatar update
        verify(testComponent.userRepository())
            .patchUser(eq(OWN_USER._id()), argThat(u -> u.avatar().equals(avatarData)));
    }
}