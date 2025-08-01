package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.controller.TestConstants.GROUP_1;
import static de.uniks.stp25.settletp.controller.TestConstants.MESSAGE_1;
import static de.uniks.stp25.settletp.controller.TestConstants.MESSAGE_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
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
    private Subject<Event<Message>> groupSubj;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        StackPane root = new StackPane();
        stage.setScene(new Scene(root, 800, 600));
        stage.show();

        doReturn(OWN_USER).when(testComponent.tokenProvider()).getCurrentUser();

        // Stub WebSocketBus for direct message events
        groupSubj = BehaviorSubject.create();
        doReturn(groupSubj)
            .when(testComponent.webSocketBus())
            .messageEvents(any());

        ObservableList<User> newMessages = FXCollections.observableArrayList();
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
                "groups." + GROUP_1._id() + ".messages.created", m3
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
            .createMessage(eq("groups"), eq(GROUP_1._id()), any());
        assertEquals("", field.getText());
    }

    @Test
    public void testUpdateAndDeleteFlow() {
        // Update existing message m1
        Message updated = new Message(
            MESSAGE_1.createdAt(), MESSAGE_1.updatedAt(), MESSAGE_1._id(), MESSAGE_1.sender(),
            "UpdatedContent"
        );
        Platform.runLater(() ->
            groupSubj.onNext(new de.uniks.stp25.settletp.model.network.Event<>(
                "groups." + GROUP_1._id() + ".messages.updated", updated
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
                "groups." + GROUP_1._id() + ".messages.deleted", MESSAGE_2
            ))
        );
        waitForFxEvents();
        assertEquals(1, msgBox.getChildren().size());
    }

    @Test
    public void testDeleteButtonPopsUpAndIsClickable() {
        MessageComponent firstMessage = (MessageComponent) dmComponent.messageContainer.getChildren()
            .stream().filter(n -> n instanceof MessageComponent).findFirst().get();

        rightClickOn(firstMessage.bubble);

        clickOn(
            ((VBox) MessageComponent.activeDeletePopup.getContent().getFirst()).getChildren()
                .getFirst());
    }

    @Test
    public void testEditShowsInTextField() {
        MessageComponent firstMessage = (MessageComponent) dmComponent.messageContainer.getChildren()
            .stream().filter(n -> n instanceof MessageComponent).findFirst().get();

        rightClickOn(firstMessage.bubble);

        clickOn(
            ((VBox) MessageComponent.activeDeletePopup.getContent().getFirst()).getChildren()
                .get(1));

        assertFalse(dmComponent.messageField.getText().isEmpty());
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