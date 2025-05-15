package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.UserCache;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javax.inject.Inject;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "ChatMessage.fxml")
public class ChatMessageComponent extends HBox {

    @FXML
    private Region spacer;
    @FXML
    private VBox messageBox;
    @FXML
    private Label senderLabel;
    @FXML
    private Text messageText;
    @FXML
    private Label timeLabel;

    @Inject
    TokenProvider tokenProvider;
    @Param("item")
    public Message message;
    @Param("userCache")
    public UserCache userCache;

    @Inject
    public ChatMessageComponent() {
    }

    @OnRender
    public void renderMessage() {
        // Resolve sender name via user cache (fallback to ID)
        String senderId = message.sender();
        String senderName = userCache.users.stream()
            .filter(u -> u._id().equals(senderId))
            .map(User::name)
            .findFirst().orElse(senderId);
        senderLabel.setText(senderName);
        messageText.setText(message.body());
        // Format creation time to HH:mm:ss
        String createdAt = message.createdAt();
        String formattedTime;
        try {
            Instant instant = Instant.parse(createdAt);
            formattedTime = DateTimeFormatter.ofPattern("HH:mm:ss")
                .withZone(ZoneId.systemDefault())
                .format(instant);
        } catch (DateTimeParseException e) {
            formattedTime = createdAt;
        }
        timeLabel.setText(formattedTime);
        getChildren().clear();
        // Bind widths relative to chat container (parent region)
        if (getParent() instanceof Region) {
            bindToParent();
        } else {
            parentProperty().addListener((obs, oldP, newP) -> {
                if (newP instanceof Region) {
                    bindToParent();
                }
            });
        }
        String ownUserId = tokenProvider.getCurrentUser()._id();
        if (ownUserId.equals(message.sender())) {
            getChildren().addAll(spacer, messageBox);
        } else {
            getChildren().addAll(messageBox, spacer);
        }

    }

    /**
     * Bind this component's width and its message box relative to parent container width.
     */
    private void bindToParent() {
        Parent p = getParent();
        if (!(p instanceof Region)) {
            return;
        }
        Region container = (Region) p;
        // ChatMessageComponent width = container width
        this.prefWidthProperty().unbind();
        this.prefWidthProperty().bind(container.widthProperty());
        // Message box ~70% of ChatMessageComponent width
        messageBox.prefWidthProperty().unbind();
        messageBox.prefWidthProperty().bind(this.prefWidthProperty().multiply(0.7));
        messageBox.maxWidthProperty().unbind();
        messageBox.maxWidthProperty().bind(messageBox.prefWidthProperty());
        // Wrap text within the message box (accounting for padding)
        messageText.wrappingWidthProperty().unbind();
        messageText.wrappingWidthProperty().bind(messageBox.prefWidthProperty().subtract(20));
    }
}