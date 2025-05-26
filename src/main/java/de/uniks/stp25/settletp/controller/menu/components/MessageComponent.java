package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.REST.MessageService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.beans.binding.Bindings;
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
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;

@Component(view = "MessageComponent.fxml")
public class MessageComponent extends HBox {
    private static final Logger log = LogManager.getLogger(MessageComponent.class);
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
    @FXML
    private VBox messageBox;

    public static final AppLogger logger = AppLogger.of(MessageComponent.class);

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

        // Wrap text to message box width minus 10px padding
        messageText.wrappingWidthProperty().bind(
                Bindings.subtract(messageBox.widthProperty(), 10)
        );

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
        deleteButton.setStyle("-fx-background-color: #831707;" +
                "-fx-background-radius: 10;" +
                " -fx-text-fill: white;" +
                " -fx-border-radius: 10;" +
                "-fx-border-width: 2;" +
                " -fx-border-color: #4B282A;" +
                " -fx-font-size: 24px;" +
                " -fx-padding: 6 12;");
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
                this.messageService.deleteMessage("groups", groupId, this.messageItem._id())
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                message -> {
                                    logger.info("Message Component", " Message deleted successfully");
                                },
                                throwable -> {
                                    // Handle error, e.g., show error message
                                    logger.error("Message Component", " Error deleting message", throwable);
                                }
                        )
        );
    }
}
