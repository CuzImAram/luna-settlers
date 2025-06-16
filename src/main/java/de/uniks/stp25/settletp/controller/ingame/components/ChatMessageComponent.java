package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import de.uniks.stp25.settletp.services.rest.UserService;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.function.BooleanSupplier;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;


@Component(view = "ChatMessageComponent.fxml")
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
    public Subscriber subscriber;
    @Inject
    public WebSocketBus webSocketBus;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public UserService userService;
    @Inject
    public GameMembersService gameMembersService;
    @Param("item")
    public Message message;
    @Param("gameID")
    public String gameID;
    @Param("layout")
    public BooleanSupplier style;

    private String color;
    private User user;

    @Inject
    public ChatMessageComponent() {
    }

    @OnRender
    public void renderMessage() {
        // Resolve sender name via user cache (fallback to ID)
        String senderId = message.sender();
        subscriber.subscribe(
            userService.getUserById(senderId).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(user -> {
                this.user = user;
                this.update_Style();
            }));
        // resolve game member color
        subscriber.subscribe(
            gameMembersService.getGameMemberById(this.gameID, senderId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(member -> {
                    this.color = member.color();
                    this.update_Style();
                }));

        // subscribe to all member changes
        subscriber.subscribe(
            webSocketBus.memberEvents(ev -> ev.event().contains(gameID))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(ev -> {
                    Member changed = ev.data();
                    // check if this is the member of this message
                    if (changed.userId().equals(senderId)) {
                        this.color = changed.color();
                        this.update_Style();
                    }
                })
        );

        // Format creation time to HH:mm:ss
        String createdAt = message.createdAt();
        String formattedTime;
        try {
            Instant instant = Instant.parse(createdAt);
            formattedTime = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())
                .format(instant);
        } catch (DateTimeParseException e) {
            formattedTime = createdAt;
        }
        timeLabel.setText(formattedTime);

        // update style
        this.update_Style();

    }

    @OnDestroy
    public void onDestroy() {
        subscriber.dispose();
    }

    /**
     * Bind this component's width and its message box relative to the parent container width.
     */
    private void bindToParent() {
        Parent p = getParent();
        if (!(p instanceof Region container)) {
            return;
        }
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

    private void update_Style() {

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
        // format positioning
        if (this.style.getAsBoolean()) {
            // draw for inGameChat
            getChildren().addAll(senderLabel, messageText);
        } else {
            // draw for gameLobbyChat
            String ownUserId = tokenProvider.getCurrentUser()._id();
            if (ownUserId.equals(message.sender())) {
                getChildren().addAll(spacer, messageBox);
            } else {
                getChildren().addAll(messageBox, spacer);
            }
        }

        // set username
        if (user != null) {
            senderLabel.setText(user.name());
        } else {
            senderLabel.setText("");
        }

        // set user color
        if (color != null && !color.equals("null")) {
            senderLabel.setStyle("-fx-text-fill: " + color + ";");
        } else {
            senderLabel.setStyle("-fx-text-fill: white;");
        }
        messageText.setText(message.body());

        if (this.style.getAsBoolean()) {

            // remove box around message
            this.messageBox.setStyle(
                "-fx-background-color: transparent; -fx-border-color: transparent");
            // remove time label
            this.timeLabel.setVisible(false);
        }
    }

}