package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import java.util.Collections;
import javafx.application.Platform;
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
    private Subject<Event<User>> statusSubject;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        // set up a root pane for standalone burger menu
        javafx.scene.layout.StackPane root = new javafx.scene.layout.StackPane();
        javafx.scene.Scene scene = new javafx.scene.Scene(root, 800, 600);
        stage.setScene(scene);
        stage.show();

        // stub current user
        doReturn(OWN_USER).when(testComponent.tokenProvider()).getCurrentUser();
        // stub logout via mock AuthRepository
        doReturn(io.reactivex.rxjava3.core.Observable.just(retrofit2.Response.success(null)))
            .when(testComponent.authRepository()).logout();
        // stub user status/avatar updates via mock UserRepository
        doReturn(io.reactivex.rxjava3.core.Observable.just(OWN_USER))
            .when(testComponent.userRepository())
            .patchUser(eq(OWN_USER._id()),
                any(de.uniks.stp25.settletp.model.dto.UpdateUserDto.class));
        // stub basic user list fetch to avoid NPE in renderFriendList
        //  ___________ Services & Repository Stubs ___________
        // User list loading (used during component initialization)
        doReturn(Observable.just(Collections.<User>emptyList()))
            .when(testComponent.userService()).getUsers();

        // Still provide the fallback on repository level (other components might call it)
        doReturn(Observable.just(Collections.<User>emptyList()))
            .when(testComponent.userRepository()).getUsers();

        doReturn(Observable.just(OWN_USER))
            .when(testComponent.userService())
            .updateUser(any(), any(), any(), any(), any());

        // Status / avatar update helpers utilised by the component logic. We return a dummy
        // observable so that the subsequent ``subscribe()`` calls in the production code do not
        // hit a null-pointer during test execution.
        doReturn(Observable.just(OWN_USER))
            .when(testComponent.userService())
            .setStatus(any(User.class), any());

        doReturn(Observable.just(OWN_USER))
            .when(testComponent.userService())
            .setAvatar(any(User.class), any(String.class));
        // stub friends fetch to avoid NPE
        // Friends list loading via service
        doReturn(Observable.just(Collections.<Friend>emptyList()))
            .when(testComponent.friendsService())
            .getFriends(eq(OWN_USER._id()), eq("requested"));

        doReturn(Observable.just(Collections.<Friend>emptyList()))
            .when(testComponent.friendsService())
            .getFriends(eq(OWN_USER._id()), eq("accepted"));

        // Preserve older repository stubs for potential direct usages
        doReturn(Observable.just(Collections.<Friend>emptyList()))
            .when(testComponent.friendsRepository())
            .getFriends(eq(OWN_USER._id()), eq("requested"));

        doReturn(Observable.just(Collections.<Friend>emptyList()))
            .when(testComponent.friendsRepository())
            .getFriends(eq(OWN_USER._id()), eq("accepted"));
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
        statusSubject = BehaviorSubject.create();
        doReturn(statusSubject)
            .when(testComponent.webSocketBus())
            .userEvents(any());

        // initialize and render burger menu component standalone
        javafx.scene.control.Button menuButton = new javafx.scene.control.Button();
        burger = app.initAndRender(
            // use main lobby controller's provider for BurgerMenuComponent
            testComponent.mainLobbyController().get().burgerMenuComponentProvider.get(),
            java.util.Map.of(
                "parent", root,
                "button", menuButton
            )
        );
        // RxJava-Scheduler in DI kann bei Mock-Injektion null sein. Ein Null-Scheduler führt bei
        // jedem "observeOn"-Aufruf in der Produktionslogik zu einer NullPointerException und
        // lässt den Test fehlschlagen (z. B. in prepareAvatarSelection).  Wir setzen deshalb
        // explizit einen einfachen Trampoline-Scheduler, der sofort im aktuellen Thread
        // ausführt.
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
        verify(app).show("/login/login");
    }

    @Test
    public void testChangeStatusFlow() {
        // initial status label
        assertEquals("Status: " + OWN_USER.status(), burger.changeStatusButton.getText());
        // click status button to toggle
        Platform.runLater(() -> burger.changeStatusButton.getOnMouseClicked().handle(null));
        waitForFxEvents();
        // verify service call for status change
        verify(testComponent.userService())
            .setStatus(eq(OWN_USER), any());
    }

    @Test
    public void testStatusLabelUpdateFromWS() throws Exception {
        // simulate websocket status update with correct field order: id, name, status, createdAt, updatedAt, avatar
        User updated = new User(
            OWN_USER._id(), OWN_USER.name(),
            "online", OWN_USER.createdAt(), OWN_USER.updatedAt(), OWN_USER.avatar()
        );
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
        // Provide stub so that returned user contains the avatar to satisfy assertion in component
        User updatedWithAvatar = new User(OWN_USER._id(), OWN_USER.name(), OWN_USER.status(),
            OWN_USER.createdAt(), OWN_USER.updatedAt(), avatarData);
        doReturn(Observable.just(updatedWithAvatar))
            .when(testComponent.userService())
            .setAvatar(eq(OWN_USER), eq(avatarData));
        Platform.runLater(() -> burger.avatarPickerComponent.onSelect.set(avatarData));
        waitForFxEvents();
        // verify service call for avatar update
        verify(testComponent.userService())
            .setAvatar(eq(OWN_USER), any(String.class));
    }
}