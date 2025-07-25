package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.FriendsService;
import de.uniks.stp25.settletp.services.rest.GroupsService;
import de.uniks.stp25.settletp.services.rest.MessageService;
import de.uniks.stp25.settletp.util.AvatarCache;
import de.uniks.stp25.settletp.util.Dialog;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.ControllerManager;
import org.fulib.fx.controller.Subscriber;

@Component(view = "DirectMessageComponent.fxml")
public class DirectMessageComponent extends AnchorPane {

    private static final Logger logger = LogManager.getLogger(DirectMessageComponent.class);

    @Inject
    App app;
    @FXML
    private ImageView profileImage;
    @FXML
    private Text chatPartnerName;
    @FXML
    private ImageView statusIcon;
    @FXML
    private Button closeButton;
    @FXML
    private Button sendFRButton;
    @FXML
    private ScrollPane scrollPane;
    @FXML
    public VBox messageContainer;
    @FXML
    public TextField messageField;
    @FXML
    Button sendButton;
    @FXML
    private Button burgerMenuButton;
    @FXML
    private Button newMessagesButton;
    @Inject
    WebSocketBus webSocketBus;

    @Inject
    GroupsService groupsService;

    @Inject
    TokenProvider tokenProvider;

    private boolean chatVisible = false;
    public final Region clickBlocker = new Region();
    private StackPane parentRoot;

    private static final Image OFFLINE_STATUS_ICON = new Image(
        Objects.requireNonNull(ChatUserComponent.class.getResource(
                "/de/uniks/stp25/settletp/assets/icons/offline.png"))
            .toExternalForm()
    );
    private static final Image ONLINE_STATUS_ICON = new Image(
        Objects.requireNonNull(
                ChatUserComponent.class.getResource("/de/uniks/stp25/settletp/assets/icons/online.png"))
            .toExternalForm()
    );

    @Param("chatPartner")
    public User chatPartner;
    @Param("newMessages")
    ObservableList<User> newMessages;
    @Param("friends")
    ObservableList<Friend> friends;

    @Inject
    public DirectMessageComponent() {
    }

    @Inject
    MessageComponent messageComponent;

    @Inject
    public FxFor fxFor;

    @Inject
    Provider<MessageComponent> messageComponentProvider;

    @Inject
    public Subscriber subscriber;

    @Inject
    ControllerManager controllerManager;

    @Inject
    MessageService messageService;
    @Inject
    FriendsService friendsService;

    boolean atBottom = false;

    private String groupID = null;

    final ObservableList<Message> messages = FXCollections.observableArrayList();

    private Message editingMessage = null;

    private final Set<String> subscribedGroups = new HashSet<>();


    @OnInit
    public void init() {
        if (this.chatPartner != null) {
            subscriber.subscribe(webSocketBus.userEvents(
                    event -> event.data()._id().equals(this.chatPartner._id()))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(this::handleUserUpdate));
        }
    }

    private void handleUserUpdate(Event<User> event) {
        final User updatedUser = event.data();
        if (event.event().endsWith(".updated")) {
            if (!Objects.equals(this.chatPartner.avatar(), updatedUser.avatar())) {
                Image avatarImage = AvatarCache.get(updatedUser.avatar(), 32, 32);
                Platform.runLater(() -> profileImage.setImage(avatarImage));
            }
            if (!Objects.equals(this.chatPartner.status(), updatedUser.status())) {
                if (updatedUser.status().equals("offline")) {
                    statusIcon.setImage(OFFLINE_STATUS_ICON);
                } else {
                    statusIcon.setImage(ONLINE_STATUS_ICON);
                }
            }
            this.chatPartner = updatedUser;
        }
    }


    @OnRender
    public void render() {
        chatPartnerName.setText(chatPartner.name());
        sendButton.setOnMouseClicked(this::writeMessage);
        messageField.setOnAction(event -> writeMessage(null));
        sendFRButton.setOnMouseClicked(this::handleSendFriendRequest);
        burgerMenuButton.setOnAction(this::handleCloseChat);
        closeButton.setOnAction(this::handleCloseChat);
        scrollPane.setVvalue(1.0);
        scrollPane.vvalueProperty().addListener((obs, oldVal, newVal) -> {
            atBottom = newVal.doubleValue() == 1.0;
            if (atBottom) {
                newMessagesButton.setVisible(false);
                newMessagesButton.setManaged(false);
            }
        });
        updateSendFriendRequestVisibility(); // 👈 use the new method

        newMessagesButton.setVisible(false);
        newMessagesButton.setManaged(false);
        newMessagesButton.setOnAction(event -> scrollPane.setVvalue(1.0));

        if (chatPartner.status().equals("offline")) {
            statusIcon.setImage(OFFLINE_STATUS_ICON);
        } else {
            statusIcon.setImage(ONLINE_STATUS_ICON);
        }

        Image avatarImage = AvatarCache.get(chatPartner.avatar(), 32, 32);
        Platform.runLater(() -> profileImage.setImage(avatarImage));
    }

    private void updateSendFriendRequestVisibility() {
        if (chatPartner == null) {
            return;
        }
        if (friends == null) {
            return;
        }
        boolean requestSent = friends.stream().anyMatch(
            friend -> friend.to().equals(chatPartner._id()) ||
                friend.from().equals(chatPartner._id())
        );

        sendFRButton.setVisible(!requestSent);
    }

    private void handleSendFriendRequest(MouseEvent mouseEvent) {
        subscriber.subscribe(
            this.friendsService.sendFriendRequest(
                tokenProvider.getCurrentUser()._id(),
                chatPartner._id()
            )
        );
    }

    public void prepare(StackPane root) {
        this.parentRoot = root;
        createClickBlocker(root);
        setTranslateX(prefWidth(-1));
        setVisible(false);
        setManaged(false);
        root.getChildren().add(this);

        subscriber.subscribe(
            fxFor.of(
                messageContainer,
                messages,
                messageComponentProvider,
                Map.of("editAction", (Consumer<Message>) this::editMessage),
                (messageComponent, message) -> messageComponent.groupId = this.groupID
            ).disposable()
        );

        setupFriendListListener(); // 👈 Add this line here

        openMenu();
    }

    private void loadMessagesForGroup(Group group) {
        subscriber.subscribe(messageService.getMessages("groups", group._id())
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(messagesRes -> {
                Platform.runLater(() -> {
                    messages.clear();
                    messages.addAll(messagesRes);
                    scrollPane.setVvalue(1.0);
                });
                subscribeToGroupMessages(group._id());
            }, Throwable::printStackTrace));
    }

    private void createDirectMessageGroup() {
        List<String> members = List.of(chatPartner._id(), tokenProvider.getCurrentUser()._id());
        String name = tokenProvider.getCurrentUser().name() + "-" + chatPartner.name();

        subscriber.subscribe(groupsService.createGroup(name, members)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(grp -> {
                groupID = grp._id();
                subscribeToGroupMessages(grp._id());
            }, Throwable::printStackTrace));
    }

    private void subscribeToGroupMessages(String groupId) {
        if (!subscribedGroups.add(groupId)) {
            // Already subscribed
            return;
        }
        subscriber.subscribe(
            subscribeEvent(
                this.webSocketBus.messageEvents(
                    messageEvent -> messageEvent.event().contains(this.groupID)),
                addEvt -> {
                    if (messages.stream().noneMatch(m -> m._id().equals(addEvt.data()._id()))) {
                        Platform.runLater(() -> {
                            try {
                                boolean shouldScroll = atBottom;
                                messages.add(addEvt.data());
                                String currentUserId = tokenProvider.getCurrentUser()._id();
                                boolean isOwnMessage = addEvt.data().sender().equals(currentUserId);

                                if (shouldScroll || isOwnMessage) {
                                    Platform.runLater(() -> {
                                        scrollPane.applyCss();
                                        scrollPane.layout();
                                        scrollPane.setVvalue(1.0);
                                    });
                                } else { // Only show for other's messages
                                    if (scrollPane.getVvalue() < 1.0) {
                                        newMessagesButton.setVisible(true);
                                        newMessagesButton.setManaged(true);
                                    }
                                }

                            } catch (IllegalArgumentException e) {
                                logger.error("Tried to add duplicate message: {}",
                                    addEvt.data()._id());
                            }
                        });
                    }
                },
                updateEvt -> {
                    for (int i = 0; i < messages.size(); i++) {
                        if (messages.get(i)._id().equals(updateEvt.data()._id())) {
                            messages.set(i, updateEvt.data());
                            break;
                        }
                    }
                },
                removeEvt -> messages.removeIf(m -> m._id().equals(removeEvt.data()._id())),
                Throwable::printStackTrace
            )
        );
    }

    private void handleCloseChat(ActionEvent actionEvent) {
        closeMenu();
    }


    private void createClickBlocker(StackPane pane) {
        if (!pane.getChildren().contains(clickBlocker)) {
            clickBlocker.setStyle("-fx-background-color: rgba(0, 0, 0, 0.0);");
            clickBlocker.setMouseTransparent(true);
            clickBlocker.setPickOnBounds(true);
            // Allow layout to size the blocker so it covers the full pane
            clickBlocker.setManaged(true);
            clickBlocker.prefWidthProperty().bind(pane.widthProperty());
            clickBlocker.prefHeightProperty().bind(pane.heightProperty());

            clickBlocker.setOnMouseClicked(event -> {
                if (!this.getBoundsInParent().contains(event.getX(), event.getY())) {
                    closeMenu();
                }
            });

            pane.getChildren().add(clickBlocker);
        }
    }

    private void openMenu() {

        // Fill the full height of parent
        this.prefHeightProperty().bind(parentRoot.heightProperty());
        this.maxHeightProperty().bind(parentRoot.heightProperty());
        this.minHeightProperty().bind(parentRoot.heightProperty());

        // Set width to 50% of parent width
        this.prefWidthProperty().bind(parentRoot.widthProperty().multiply(0.5));
        this.maxWidthProperty().bind(parentRoot.widthProperty().multiply(0.5));
        this.minWidthProperty().bind(parentRoot.widthProperty().multiply(0.5));

        // Align to top-right
        StackPane.setAlignment(this, Pos.TOP_RIGHT);

        // Start off-screen by its own width
        // this.translateXProperty().bind(this.prefWidthProperty());

        clickBlocker.setMouseTransparent(false);
        clickBlocker.toFront();
        this.toFront();

        this.setTranslateY(0);
        this.setVisible(true);
        this.setManaged(true);
        // Position off-screen by its width
        this.setTranslateX(this.getPrefWidth());

        TranslateTransition slideIn = new TranslateTransition(Duration.millis(200), this);
        slideIn.setToX(0);
        // After opening animation, scroll to the bottom
        slideIn.setOnFinished(evt -> scrollPane.setVvalue(1.0));
        slideIn.play();
        // Ensure scroll position on the initial show
        Platform.runLater(() -> scrollPane.setVvalue(1.0));

        subscriber.subscribe(groupsService.getGroups()
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(groups -> {
                boolean found = false;
                for (Group group : groups) {
                    List<String> members = group.members();
                    if (members.size() == 2
                        && members.contains(chatPartner._id())
                        && members.contains(tokenProvider.getCurrentUser()._id())) {
                        found = true;
                        groupID = group._id();
                        loadMessagesForGroup(group);
                        break;
                    }
                }
                if (!found) {
                    createDirectMessageGroup();
                }
            }, Throwable::printStackTrace)
        );
        this.chatVisible = true;
    }

    private void closeMenu() {
        clickBlocker.setMouseTransparent(true);

        // Use the actual rendered width for the slide-out
        double width = this.getWidth();
        TranslateTransition slideOut = new TranslateTransition(Duration.millis(200), this);
        slideOut.setToX(width);
        slideOut.setOnFinished(e -> {
            // Hide and cleanup after animation
            this.setVisible(false);
            this.setManaged(false);
            this.setTranslateX(0);  // reset for next open
            // Remove blocker and component
            this.parentRoot.getChildren().remove(clickBlocker);
            this.parentRoot.getChildren().remove(this);
            // Clear subscriptions
            subscribedGroups.clear();
            subscriber.dispose();
            this.newMessages.removeIf(m -> m._id().equals(chatPartner._id()));
            this.chatVisible = false;
        });
        slideOut.play();
    }

    private void setupFriendListListener() {
        if (friends == null) {
            // Fallback: initialize to an empty list to avoid NPEs in tests or when not provided.
            this.friends = FXCollections.observableArrayList();
            return; // No need to add a listener – the list is internal and won’t change.
        }
        friends.addListener(
            (ListChangeListener<Friend>) change -> updateSendFriendRequestVisibility());
    }

    private void writeMessage(MouseEvent mouseEvent) {
        if (messageField.getText().isEmpty()) {
            return;
        }
        String content = messageField.getText();
        postMessage(content);
        messageField.clear();
    }

    public void editMessage(Message message) {
        editingMessage = message;
        messageField.setText(message.body());
    }

    public void postMessage(String content) {
        if (editingMessage != null) {
            subscriber.subscribe(
                messageService.updateMessage("groups", groupID, editingMessage._id(),
                    content).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                    sent -> {
                    },
                    err -> logger.error("Error updating message: ", err)
                )
            );
            editingMessage = null;
        } else {
            subscriber.subscribe(
                this.messageService.createMessage("groups", groupID, content)
                    .observeOn(FulibFxApp.FX_SCHEDULER)
                    .subscribe(
                        message -> logger.info("Message sent: {}", message),
                        error ->
                            Dialog.showErrorAlert("Error sending message", error.getMessage())
                    )
            );
        }
    }

    /**
     * Dispose all active subscriptions when the component is destroyed (fallback if closeMenu is
     * not triggered).
     */
    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
