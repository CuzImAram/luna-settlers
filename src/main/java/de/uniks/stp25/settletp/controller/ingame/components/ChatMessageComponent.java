package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.token.*;
import de.uniks.stp25.settletp.network.websocket.*;
import de.uniks.stp25.settletp.services.rest.*;
import de.uniks.stp25.settletp.util.*;
import de.uniks.stp25.settletp.util.Dialog;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.function.*;
import javafx.fxml.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;
import javafx.stage.*;
import javax.inject.*;
import org.fulib.fx.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;
import org.fulib.fx.controller.*;


@Component(view = "ChatMessageComponent.fxml")
public class ChatMessageComponent extends HBox {

    private static Popup activeDeletePopup;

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
    @Inject
    public MessageService messageService;
    @Param("item")
    public Message message;
    @Param("gameID")
    public String gameID;
    @Param("layout")
    public BooleanSupplier style;
    @Param("editAction")
    public Consumer<Message> editAction;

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
                this.updateStyle();
            }));
        // resolve game member color
        subscriber.subscribe(
            gameMembersService.getGameMemberById(this.gameID, senderId)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(member -> {
                    this.color = member.color();
                    this.updateStyle();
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
                        this.updateStyle();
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
        this.updateStyle();

        if (this.style.getAsBoolean()) {
            return;
        }
        String currentUserId = tokenProvider.getCurrentUser()._id();
        boolean isOwn = senderId.equals(currentUserId);

        if (!isOwn) {
            return;
        }

        // === Delete Popup ===
        Popup deletePopup = new Popup();
        Button deleteButton = new Button("Delete");
        Button editButton = new Button("Edit");
        VBox vBox = new VBox();
        vBox.getChildren().addAll(deleteButton, editButton);
        deleteButton.setStyle("-fx-background-color: #831707;" +
            "-fx-background-radius: 10;" +
            " -fx-text-fill: white;" +
            " -fx-border-radius: 10;" +
            "-fx-border-width: 2;" +
            " -fx-border-color: #4B282A;" +
            " -fx-font-size: 24px;" +
            " -fx-padding: 6 12;");
        editButton.setStyle("-fx-background-color: #b86807;" +
            "-fx-background-radius: 10;" +
            " -fx-text-fill: white;" +
            " -fx-border-radius: 10;" +
            "-fx-border-width: 2;" +
            " -fx-border-color: #4B282A;" +
            " -fx-font-size: 24px;" +
            " -fx-padding: 6 12;");
        deletePopup.getContent().add(vBox);

        // === Confirmation Popup ===
        Popup confirmPopup = new Popup();
        VBox confirmBox = new VBox(10);
        confirmBox.getStylesheets().add(Objects.requireNonNull(Dialog.class.getResource(
                "/de/uniks/stp25/settletp/style/general.css"
            )).toExternalForm()
        );
        confirmBox.getStyleClass().add("confirm-popup");
        Label confirmLabel = new Label("Are you sure?");
        confirmLabel.setAlignment(Pos.CENTER);
        confirmLabel.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(confirmLabel, new Insets(0, 0, 15, 0));
        Button yesButton = new Button("Delete");
        yesButton.getStyleClass().add("auth-button-red");
        Button cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("auth-button");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        yesButton.setDefaultButton(true);
        HBox confirmButtons = new HBox(10, yesButton, spacer, cancelButton);
        HBox.setMargin(confirmButtons, new Insets(0, 15, 0, 15));
        confirmBox.getChildren().addAll(confirmLabel, confirmButtons);
        confirmPopup.getContent().add(confirmBox);

        // === Event handlers ===

        // Show the delete popup on right-click
        messageBox.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.SECONDARY) {
                if (activeDeletePopup != null) {
                    activeDeletePopup.hide();
                }
                deletePopup.show(messageBox, event.getScreenX(), event.getScreenY());
                activeDeletePopup = deletePopup;
            } else {
                deletePopup.hide();
            }
        });

        // Hide the delete popup on other clicks
        this.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.SECONDARY) {
                if (activeDeletePopup != null) {
                    activeDeletePopup.hide();
                    activeDeletePopup = null;
                }
                confirmPopup.hide();
            }
        });

        // Show a confirmation popup when delete is clicked
        deleteButton.setOnAction(e -> {
            double x = deletePopup.getX();
            double y = deletePopup.getY();
            deletePopup.hide();
            activeDeletePopup = null;
            confirmPopup.show(messageBox, x, y);
        });

        editButton.setOnAction(e -> {
            editAction.accept(message);
            deletePopup.hide();
            activeDeletePopup = null;
        });

        // Confirm deletion
        yesButton.setOnAction(e -> {
            confirmPopup.hide();
            deleteMessage();
        });

        // Cancel deletion
        cancelButton.setOnAction(e -> confirmPopup.hide());
    }

    @OnDestroy
    public void onDestroy() {
        subscriber.dispose();
    }

    private void deleteMessage() {
        subscriber.subscribe(
            this.messageService.deleteMessage("games", gameID, this.message._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    message -> {
                        // handled by websocket
                    },
                    throwable -> {
                        // handled by error handler
                    }
                )
        );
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

    private void updateStyle() {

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