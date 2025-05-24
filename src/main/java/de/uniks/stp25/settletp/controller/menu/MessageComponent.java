package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.REST.MessageService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Popup;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;

@Component(view = "MessageView.fxml")
public class MessageComponent extends HBox {
    @FXML
    private Text messageText;
    @FXML
    private Label timeStamp;
    @FXML
    private Region spacer;
    @FXML
    private StackPane bubble;
    @FXML
    private Button deleteButton;

    @Inject
    TokenProvider tokenProvider;
    @Inject
    MessageService messageService;
    @Inject
    Subscriber subscriber;

    String groupId;

    @Param("item")
    public Message messageItem;

    @Inject
    public MessageComponent() {
        // Constructor
    }

    @OnRender
    public void renderMessage() {
        // Fill content
        messageText.setText(messageItem.body());
        timeStamp.setText(messageItem.createdAt());

        // Determine ownership
        String currentUserId = tokenProvider.getCurrentUser()._id();
        String senderId = messageItem.sender();
        boolean isOwn = senderId.equals(currentUserId);

        // Layout alignment
        this.setAlignment(isOwn ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        getChildren().setAll(isOwn ? spacer : bubble, isOwn ? bubble : spacer);

        // Create popup with delete button
        Popup deletePopup = new Popup();
        Button deleteButton = new Button("Delete");
        deleteButton.setStyle("-fx-background-color: red; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 6 12;");
        deletePopup.getContent().add(deleteButton);

        // Right-click to show delete button
        bubble.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.SECONDARY && isOwn) {
                deletePopup.show(bubble, event.getScreenX(), event.getScreenY());
            } else {
                deletePopup.hide();
            }
        });

        // Hide popup on left-click anywhere
        this.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.SECONDARY) {
                deletePopup.hide();
            }
        });

        // Delete button logic
        deleteButton.setOnAction(e -> {
            deletePopup.hide();
            deleteMessage();
            // TODO: implement actual delete logic (e.g., call MessageService)
        });
    }

    private void deleteMessage() {
        subscriber.subscribe(
                this.messageService.deleteMessage("groups",groupId,this.messageItem._id())
        );
    }
}
