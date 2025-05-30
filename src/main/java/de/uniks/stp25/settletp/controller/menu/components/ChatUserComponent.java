package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.ControllerManager;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Provider;
import java.util.HashMap;
import java.util.Map;

@Component(view = "ChatUserComponent.fxml")
public class ChatUserComponent extends AnchorPane {

    public static final AppLogger log = AppLogger.of(ChatUserComponent.class);
    @FXML
    private ImageView newMessageIcon;
    @FXML
    private ImageView profileImage;
    @FXML
    private Label username;
    @FXML
    private HBox friendButtons;
    @FXML
    private Button addButton;
    @FXML
    private Button declineButton;
    @FXML
    private Button singleAddButton;
    @FXML
    private Button chatButton;
    @FXML
    private ImageView chatIcon;
    @FXML
    private ImageView statusIcon;
    @FXML
    private HBox playerEntry;

    @Inject
    public ControllerManager controllerManager;
    @Inject
    public Provider<DirectMessageComponent> directMessageControllerProvider;
    @Inject
    public FulibFxApp app;
    @Inject
    FriendsService friendsService;
    @Inject
    Subscriber subscriber;

    @Param("item")
    public User user;
    @Param("newMessages")
    ObservableList<User> newMessages;
    @Inject
    public TokenProvider tokenProvider;
    @Param("overlayPane")
    public StackPane overlayPane;
    @Param("friend")
    ObservableList<Friend> friends;


    @Inject
    public ChatUserComponent() {
    }

    private static final Image OFFLINE_STATUS_ICON = new Image(
            ChatUserComponent.class.getResource("/de/uniks/stp25/settletp/assets/icons/offline.png").toExternalForm()
    );
    private static final Image ONLINE_STATUS_ICON = new Image(
            ChatUserComponent.class.getResource("/de/uniks/stp25/settletp/assets/icons/online.png").toExternalForm()
    );

    private final Map<String, DirectMessageComponent> directMessages = new HashMap<>();

    @OnInit
    public void init() {
        newMessages.addListener((ListChangeListener<User>) change -> {
            while (change.next()) {
                if (change.wasAdded() || change.wasRemoved()) {
                    updateNewMessageIcon(newMessages.contains(user));
                }
            }
        });
    }

    @OnRender
    public void render() {
        String currentUserId = tokenProvider.getCurrentUser()._id();
        if (user == null) return;

        username.setText(user.name());
        Image avatarImage = AvatarCache.get(user.avatar(), 32, 32);
        Platform.runLater(() -> profileImage.setImage(avatarImage));

        chatButton.setOnMouseClicked(this::handleOpenChatWithUser);
        singleAddButton.setOnMouseClicked(this::sendFriendRequest);
        addButton.setOnMouseClicked(this::handleAcceptRequest);
        declineButton.setOnMouseClicked(this::handleDeclineRequest);

        boolean isFriend = friends.stream().anyMatch(friend ->
                "accepted".equals(friend.status()) &&
                        (
                                friend.from().equals(currentUserId) && friend.to().equals(user._id()) ||
                                        friend.from().equals(user._id()) && friend.to().equals(currentUserId)
                        )
        );

        boolean requestSent = friends.stream().anyMatch(friend ->
                "requested".equals(friend.status()) &&
                        friend.from().equals(currentUserId) &&
                        friend.to().equals(user._id())
        );

        boolean gotRequest = friends.stream().anyMatch(friend ->
                "requested".equals(friend.status()) &&
                        friend.from().equals(user._id()) &&
                        friend.to().equals(currentUserId)
        );


// ✅ Show correct UI button(s)
        if (isFriend || requestSent) {
            // Friend already or request already sent -> show nothing
            singleAddButton.setVisible(false);
            singleAddButton.setManaged(false);
            friendButtons.setVisible(false);
            friendButtons.setManaged(false);
        } else if (gotRequest) {
            // Incoming friend request -> show Accept / Decline
            singleAddButton.setVisible(false);
            singleAddButton.setManaged(false);
            friendButtons.setVisible(true);
            friendButtons.setManaged(true);
        } else {
            // Not friends and no request -> show "Add Friend" (+)
            // Hide by default; will be shown on hover
            singleAddButton.setVisible(false);
            singleAddButton.setManaged(false);
            friendButtons.setVisible(false);
            friendButtons.setManaged(false);
        }

        // Show "Add Friend" button only when hovering over the player entry
        playerEntry.setOnMouseEntered(e -> {
            if (!isFriend && !requestSent && !gotRequest) {
                singleAddButton.setVisible(true);
                singleAddButton.setManaged(true);
            }
        });
        playerEntry.setOnMouseExited(e -> {
            singleAddButton.setVisible(false);
            singleAddButton.setManaged(false);
        });

        if (user.status().equals("offline")) {
            statusIcon.setImage(OFFLINE_STATUS_ICON);
        } else {
            statusIcon.setImage(ONLINE_STATUS_ICON);
        }


        // Preload chat component for this user
        if (!directMessages.containsKey(user._id())) {
            directMessages.put(user._id(), app.initAndRender(directMessageControllerProvider.get(),
                    Map.of("chatPartner", user,
                            "newMessages", newMessages,
                            "friends", friends)));
        }
    }

    /**
     * Cleanup when component is destroyed.
     */
    @org.fulib.fx.annotation.event.OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    private void updateNewMessageIcon(boolean hasNewMessage) {
        if (hasNewMessage) {
            this.newMessageIcon.setVisible(true);
            this.newMessageIcon.setManaged(true);
        } else {
            this.newMessageIcon.setVisible(false);
            this.newMessageIcon.setManaged(false);
        }
    }


    private void handleDeclineRequest(MouseEvent mouseEvent) {
        this.friendsService.deleteFriend(tokenProvider.getCurrentUser()._id(), user._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                        response -> {
                            log.info(
                                    "Friend Service",
                                    "Friend request declined successfully"
                            );
                        },
                        error -> {
                            log.error(
                                    "Friend Service",
                                    "Error declining friend request: " + error.getMessage()
                            );
                        }
                );
    }

    private void handleAcceptRequest(MouseEvent mouseEvent) {
        this.friendsService.answerRequest(user._id(), tokenProvider.getCurrentUser()._id(), "accepted")
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                        response -> {
                            log.info(
                                    "Friend Service",
                                    "Friend request accepted successfully"
                            );
                        },
                        error -> {
                            log.error(
                                    "Friend Service",
                                    "Error accepting friend request: " + error.getMessage()
                            );
                        }
                );

    }


    private void sendFriendRequest(MouseEvent mouseEvent) {
        this.friendsService.sendFriendRequest(tokenProvider.getCurrentUser()._id(), user._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                        response -> {
                            // Handle successful friend request
                            System.out.println("Friend request sent successfully");
                        },
                        error -> {
                            // Handle error
                            System.err.println("Error sending friend request: " + error.getMessage());
                        }
                );
    }

    private void handleOpenChatWithUser(MouseEvent mouseEvent) {
        DirectMessageComponent directMessageComponent = directMessages.get(user._id());
        if (directMessageComponent == null) return;
        newMessages.removeIf(user -> user._id().equals(this.user._id()));

        directMessageComponent.prepare(overlayPane);
        // Ensure the new component gets keyboard focus
        Platform.runLater(directMessageComponent.messageField::requestFocus);
    }
}
