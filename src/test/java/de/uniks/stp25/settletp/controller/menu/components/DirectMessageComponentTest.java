package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

public class DirectMessageComponentTest extends ControllerTest {

    private DirectMessageComponent dmComponent;
    private ObservableList<de.uniks.stp25.settletp.model.User> newMessages;
    private Subject<de.uniks.stp25.settletp.model.network.Event<de.uniks.stp25.settletp.model.Message>> groupSubj;
    private static final String GROUP_ID = "group1";
    private de.uniks.stp25.settletp.model.Message m1;
    private de.uniks.stp25.settletp.model.Message m2;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        StackPane root = new StackPane();
        stage.setScene(new Scene(root, 800, 600));
        stage.show();

        doReturn(OWN_USER).when(testComponent.tokenProvider()).getCurrentUser();
        de.uniks.stp25.settletp.model.Group dmGroup =
            new de.uniks.stp25.settletp.model.Group("0", "0", GROUP_ID,
                OWN_USER.name() + "-" + USER_2.name(),
                java.util.List.of(OWN_USER._id(), USER_2._id()));
        doReturn(Observable.just(java.util.List.of(dmGroup)))
            .when(testComponent.groupsRepository()).getGroups();
        
        // initial messages
        this.m1 = new de.uniks.stp25.settletp.model.Message("2025-05-30T07:58:26.751Z",
            "2025-05-30T07:58:26.751Z", "m1", OWN_USER._id(), "Hi");
        this.m2 = new de.uniks.stp25.settletp.model.Message("2025-05-30T07:58:26.751Z",
            "2025-05-30T07:58:26.751Z", "m2", USER_2._id(), "Hello");
        doReturn(Observable.just(java.util.List.of(this.m1, this.m2)))
            .when(testComponent.messagesRepository()).getMessages(eq("groups"), eq(GROUP_ID));

        de.uniks.stp25.settletp.model.Message sent =
            new de.uniks.stp25.settletp.model.Message("2025-05-30T07:58:26.751Z",
                "2025-05-30T07:58:26.751Z", "m3", OWN_USER._id(), "TestMsg");
        doReturn(Observable.just(sent))
            .when(testComponent.messagesRepository())
            .createMessage(eq("groups"), eq(GROUP_ID), any());

        // Stub WebSocketBus for direct message events
        groupSubj = BehaviorSubject.create();
        doReturn(groupSubj)
            .when(testComponent.webSocketBus())
            .messageEvents(any());

        newMessages = FXCollections.observableArrayList();
        dmComponent = app.initAndRender(
            testComponent.directMessageComponent().get(),
            java.util.Map.of(
                "chatPartner", USER_2,
                "newMessages", newMessages
            )
        );
        Platform.runLater(() -> dmComponent.prepare(root));
        waitForFxEvents();
    }

    @Test
    public void testDirectMessageFlow() {
        TextField field = lookup("#messageField").query();
        assertTrue(field.isVisible());
        VBox msgBox = lookup("#messageContainer").query();
        assertEquals(2, msgBox.getChildren().size());

        de.uniks.stp25.settletp.model.Message m3 =
            new de.uniks.stp25.settletp.model.Message("2025-05-30T07:58:26.751Z",
                "2025-05-30T07:58:26.751Z", "m4", USER_2._id(), "WSMsg");
        Platform.runLater(() ->
            groupSubj.onNext(new de.uniks.stp25.settletp.model.network.Event<>(
                "groups." + GROUP_ID + ".messages.created", m3
            ))
        );
        waitForFxEvents();
        assertEquals(3, msgBox.getChildren().size());

        Button sendBtn = lookup("#sendButton").query();
        interact(() -> field.setText("Hello"));
        // trigger mouse click handler (writeMessage) directly
        interact(() -> sendBtn.getOnMouseClicked().handle(null));
        waitForFxEvents();
        verify(testComponent.messagesRepository())
            .createMessage(eq("groups"), eq(GROUP_ID), any());
        assertEquals("", field.getText());
    }

    @Test
    public void testUpdateAndDeleteFlow() {
        // Update existing message m1
        de.uniks.stp25.settletp.model.Message updated = new de.uniks.stp25.settletp.model.Message(
            m1.createdAt(), m1.updatedAt(), m1._id(), m1.sender(), "UpdatedContent"
        );
        Platform.runLater(() ->
            groupSubj.onNext(new de.uniks.stp25.settletp.model.network.Event<>(
                "groups." + GROUP_ID + ".messages.updated", updated
            ))
        );
        waitForFxEvents();
        VBox msgBox = lookup("#messageContainer").query();
        assertEquals(2, msgBox.getChildren().size());
        // Verify updated content displayed
        assertTrue(lookup("#messageText").queryAllAs(Text.class)
            .stream().anyMatch(t -> t.getText().equals("UpdatedContent")));
        // Delete existing message m2
        Platform.runLater(() ->
            groupSubj.onNext(new de.uniks.stp25.settletp.model.network.Event<>(
                "groups." + GROUP_ID + ".messages.deleted", m2
            ))
        );
        waitForFxEvents();
        assertEquals(1, msgBox.getChildren().size());
    }

    @Test
    public void testCloseMenuHidesComponent() throws Exception {
        // Ensure component initially visible
        assertTrue(dmComponent.isVisible());
        // Click close button
        Button closeBtn = lookup("#closeButton").query();
        interact(closeBtn::fire);
        waitForFxEvents();
        // wait for slide-out animation to finish
        Thread.sleep(300);
        waitForFxEvents();
        // Component should be hidden
        assertFalse(dmComponent.isVisible());
    }
}