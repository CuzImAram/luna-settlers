package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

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
    private VBox bubble;

    @Inject
    TokenProvider tokenProvider;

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
    }
}
