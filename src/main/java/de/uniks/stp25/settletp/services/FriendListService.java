package de.uniks.stp25.settletp.services;


import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.menu.components.DirectMessageComponent;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.FriendsService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import io.reactivex.rxjava3.core.Scheduler;
import java.util.Map;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import org.controlsfx.control.Notifications;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class FriendListService {

    private final AppLogger log = AppLogger.of(FriendListService.class);
    public final Subscriber subscriber = new Subscriber();

    @Inject
    public WebSocketBus webSocketBus;
    @Inject
    public Scheduler fxScheduler;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public UserService userService;
    @Inject
    public App app;
    @Inject
    public SoundService soundService;
    @Inject
    public FriendsService friendsService;
    @Inject
    public Provider<DirectMessageComponent> directMessageComponentProvider;

    @Inject
    FriendListService() {
    }

    public void initWS(
        ObservableList<User> users, ObservableList<Friend> friends,
        ObservableList<User> newMessages, StackPane parentPane) {

        subscriber.dispose();
        // Listen for general user events (created / updated / deleted). Again, guard against a null
        // observable in test scenarios.
        var userEventsObservable = webSocketBus.userEvents(
            userEvent -> userEvent.data() != null);

        if (userEventsObservable != null) {
            subscriber.subscribe(
                subscribeEvent(
                    userEventsObservable,
                    addEvt -> {
                        if (users.stream().noneMatch(u -> u._id().equals(addEvt.data()._id()))) {
                            users.add(addEvt.data());
                        }
                    },
                    updateEvt -> {
                        for (int i = 0; i < users.size(); i++) {
                            if (users.get(i)._id().equals(updateEvt.data()._id())) {
                                users.set(i, updateEvt.data());
                                break;
                            }
                        }
                    },
                    removeEvt -> users.removeIf(u -> u._id().equals(removeEvt.data()._id())),
                    error -> log.error("Error in user update listener", String.valueOf(error))
                )
            );
        }

        var friendEventsObservable = webSocketBus.friendEvents(
            friendEvent -> friendEvent.data() != null);

        if (friendEventsObservable != null) {
            subscriber.subscribe(
                subscribeEvent(
                    friendEventsObservable,
                    addEvt -> {
                        if (friends.stream().noneMatch(f -> f._id().equals(addEvt.data()._id()))) {
                            friends.add(addEvt.data());
                        }
                    },
                    updateEvt -> {
                        friends.removeIf(f -> f._id().equals(updateEvt.data()._id()));
                        friends.add(updateEvt.data());
                    },
                    removeEvt -> friends.removeIf(f -> f._id().equals(removeEvt.data()._id())),
                    error -> log.error("WS", "WebSocket error", error)
                )
            );
        }

        var messageEventsObservable = webSocketBus.messageEvents(
            messageEvent -> messageEvent.event().endsWith("created"));

        if (messageEventsObservable != null) {
            subscriber.subscribe(
                messageEventsObservable
                    .observeOn(fxScheduler)
                    .subscribe(messageEvent -> {
                        if (!soundService.isVFXMuted() && !(messageEvent.data().sender()
                            .equals(tokenProvider.getCurrentUser()._id()))
                            && messageEvent.event().endsWith("created")) {
                            soundService.playSoundEffect(SoundEnum.MESSAGE_SOUND);
                            User user = users.stream()
                                .filter(u -> u._id().equals(messageEvent.data().sender()))
                                .findFirst()
                                .orElse(null);
                            if (user == null) {
                                log.warn("User not found for message: {}",
                                    String.valueOf(messageEvent.data()));
                            }
                            Image avatarImage =
                                user != null ? AvatarCache.get(user.avatar(), 64, 64) : null;
                            ImageView avatarView = new ImageView(avatarImage);
                            avatarView.setFitWidth(48);
                            avatarView.setFitHeight(48);
                            if (!newMessages.contains(user)) {
                                newMessages.add(user);
                            }
                            boolean chatAlreadyOpen = parentPane.getChildren().stream().filter(
                                    node -> node instanceof DirectMessageComponent
                                ).map(node -> (DirectMessageComponent) node)
                                .anyMatch(component ->
                                {
                                    assert user != null;
                                    return component.chatPartner._id().equals(user._id());
                                });

                            if (!chatAlreadyOpen) {
                                Notifications notification = Notifications.create()
                                    .title(user != null ? user.name() : "New Message")
                                    .text("You have a new message.")
                                    .graphic(avatarImage != null ? avatarView : null)
                                    .hideAfter(Duration.seconds(5))
                                    .position(Pos.BOTTOM_RIGHT)
                                    .onAction(event -> {
                                        assert user != null;
                                        DirectMessageComponent component = app.initAndRender(
                                            directMessageComponentProvider.get(),
                                            Map.of("chatPartner", user,
                                                "newMessages", newMessages,
                                                "friends", friends));

                                        component.prepare(parentPane);
                                    });
                                if (parentPane.getScene() != null
                                    && parentPane.getScene().getWindow() != null) {
                                    notification.owner(parentPane.getScene().getWindow());
                                }
                                notification.show();
                            }
                        }
                    })
            );
        }

        // _______________ Load initial data _______________
        subscriber.subscribe(userService.getUsers().observeOn(fxScheduler).subscribe(
            users::addAll,
            error -> log.error("Error fetching users: {}", error.getMessage())
        ));
        subscriber.subscribe(
            friendsService
                .getFriends(tokenProvider.getCurrentUser()._id(), "requested")
                .observeOn(fxScheduler)
                .subscribe(
                    friends::addAll,
                    error -> log.error(
                        "Friends",
                        "Error fetching friends: {}",
                        error.getMessage())
                )
        );
        subscriber.subscribe(
            friendsService
                .getFriends(tokenProvider.getCurrentUser()._id(), "accepted")
                .observeOn(fxScheduler)
                .subscribe(
                    friends::addAll,
                    error -> log.error(
                        "Friends",
                        "Error fetching friends: {}",
                        error.getMessage())
                )
        );
    }

    public void clean() {
        this.subscriber.dispose();
    }
}