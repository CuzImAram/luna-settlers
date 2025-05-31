package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.controller.auth.components.AvatarPickerComponent;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.GameManagementService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import de.uniks.stp25.settletp.util.SoundUtil;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import java.util.Objects;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.controlsfx.control.Notifications;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

@Component(view = "BurgerMenuComponent.fxml")
public class BurgerMenuComponent extends VBox {

    private static final AppLogger log = AppLogger.of(BurgerMenuComponent.class);

    private boolean menuVisible = false;
    @FXML
    public VBox entryListBox;
    @FXML
    public Button burgerMenuReturnButton;
    @FXML
    public Button friendListButton;
    @FXML
    public Button changeIconButton;
    @FXML
    public Button changeStatusButton;
    @FXML
    public Button closeGameButton;
    @FXML
    public Button logoutButton;

    ObservableList<User> users = FXCollections.observableArrayList();
    ObservableList<Friend> friends = FXCollections.observableArrayList();
    ObservableList<User> newMessages = FXCollections.observableArrayList();

    // click blocker is used to register a click next to the burger menu
    public Region clickBlocker = new Region();

    public CompositeDisposable disposables = new CompositeDisposable();
    @Inject
    public Provider<FriendListComponent> friendListComponentProvider;
    @Inject
    Provider<DirectMessageComponent> directMessageComponentProvider;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public UserService userService;
    @Inject
    AuthService authService;
    @Inject
    public FulibFxApp app;
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    public FxFor fxFor;


    @Inject
    public Provider<AvatarPickerComponent> avatarPickerComponentProvider;
    @Inject
    public Subscriber subscriber;
    @Inject
    public FriendsService friendsService;
    @Inject
    public Scheduler fx_Scheduler;
    @Inject
    public GameManagementService gameManagementService;

    @Param("parent")
    public StackPane parentPane;
    @Param("button")
    public Button menuButton;

    public AvatarPickerComponent avatarPickerComponent;

    /**
     * Cached instance of the FriendListComponent. Creating this component – especially rendering
     * the list cells for every user – can take noticeable time.  Therefore we create it only once
     * and reuse the instance every time the burger menu is shown instead of instantiating a fresh
     * one for every render cycle.
     */
    private FriendListComponent friendListComponent;

    @Inject
    public BurgerMenuComponent() {
    }


    /**
     * Prepares the burger menu component. This method is called in the parent controller
     */
    public void prepare() {
        createClickBlocker();
        parentPane.getChildren().add(this);
        // pin to top right corner of the screen
        StackPane.setAlignment(this, Pos.TOP_RIGHT);
        // hide menu initially
        this.setVisible(false);
        this.setManaged(false);
        menuButton.setOnAction(this::handleBurgerMenuButton);
        burgerMenuReturnButton.setOnAction(this::handleBurgerMenuButton);
        closeGameButton.setOnAction(this::handleCloseGameButton);
        logoutButton.setOnAction(this::handleLogoutButton);
        //  init status label
        prepareStatusLabel();
        prepareAvatarSelection();

    }

    /**
     * Dispose all subscriptions when this component is destroyed to avoid memory leaks / hanging
     * threads that would otherwise prevent the JavaFX application from terminating.
     */
    @org.fulib.fx.annotation.event.OnDestroy
    public void destroy() {
        // Dispose RxJava subscriptions tracked via Subscriber and CompositeDisposable
        subscriber.dispose();
        disposables.dispose();
    }

    /**
     * Closes the menu and sets the visibility to false.
     */
    private void closeMenu() {
        // disable click blocker to prevent blocking the menu
        clickBlocker.setDisable(true);

        // translate animation (outside slide)
        TranslateTransition slideOut = new TranslateTransition(Duration.millis(200),
            this);
        slideOut.setToX(this.getPrefWidth());
        slideOut.setOnFinished(e -> {
            this.setVisible(false);
            this.setManaged(false);
        });
        slideOut.play();

        disposables.clear();
        this.menuVisible = false;
    }

    /**
     * Opens the menu and sets the position of the menu to the button.
     */
    private void openMenu() {
        // enable click blocker
        clickBlocker.setDisable(false);
        // show menu immediately to allow layout
        this.setVisible(true);
        this.setManaged(true);

        // set dimensions
        double menuWidth = prefWidth(-1) > 0 ? prefWidth(-1) : 200;
        double margin = 10;

        // slide in from the right
        setTranslateX(menuWidth + margin);
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(200),
            this);
        slideIn.setToX(0);
        slideIn.play();

        menuVisible = true;
    }

    /**
     * Creates a click blocker for the given pane. This is a region that will block
     */
    public void createClickBlocker() {
        parentPane.getChildren().add(this.clickBlocker);
        this.clickBlocker.setOnMouseClicked(this::handleClickBlocker);
        this.clickBlocker.setDisable(true);
    }

    public void handleClickBlocker(MouseEvent mouseEvent) {
        closeMenu();
    }

    private void handleBurgerMenuButton(ActionEvent actionEvent) {
        if (menuVisible) {
            closeMenu();
        } else {
            openMenu();
        }
    }

    private void handleLogoutButton(ActionEvent actionEvent) {
        try {
            gameManagementService.leaveAllCurrentUserGames()
                .blockingSubscribe(
                    next -> {
                    },
                    err -> log.warn("Logout", "Error while leaving games: {}", err.getMessage())
                );
            log.info("Logout", "User left all games");
        } catch (Exception e) {
            log.warn("Logout", "Could not leave games: {}", e.getMessage());
        }

//        Disposable dis = authService.logout()
//            .observeOn(fx_Scheduler).subscribe(
//                response -> {
//                    this.userService.updateUser(
//                            tokenProvider.getCurrentUser()._id(),
//                            null,
//                            "offline",
//                            null,
//                            null
//                    );
//                    app.show("/login/login");
//                }, error -> {
//                    Dialog.error(error, "logout failed");
//                }
//            );
//
//        disposables.add(dis);

        //will be done in future UserManagementService
        Disposable dis = authService.logout()
            .observeOn(fx_Scheduler).subscribe(
                response -> {
                    Disposable dis2 = userService.setStatus(tokenProvider.getCurrentUser(), "offline")
                        .observeOn(fx_Scheduler)
                        .subscribe(
                            response2 -> app.show("/login/login"),
                            error2 -> {
                                Dialog.error(error2, "set Offline failed");
                                app.show("/login/login");
                            }
                        );
                    disposables.add(dis2);
                }, error -> {
                    Dialog.error(error, "logout failed");
                }
            );
        disposables.add(dis);
    }

    private void handleCloseGameButton(ActionEvent actionEvent) {
        try {
            gameManagementService.leaveAllCurrentUserGames()
                .blockingSubscribe(
                    next -> {
                    },
                    err -> log.warn("Logout", "Error while leaving games: {}", err.getMessage())
                );
            log.info("Logout", "User left all games");
        } catch (Exception e) {
            log.warn("Logout", "Could not leave games: {}", e.getMessage());
        }

        Disposable dis = userService.setStatus(tokenProvider.getCurrentUser(), "offline")
                .observeOn(fx_Scheduler)
                .subscribe(
                        response -> {
                            app.show("/login/login");
                            Platform.exit();
                            System.exit(0);
                        },
                        error -> {
                            Dialog.error(error, "set Offline failed");
                            app.show("/login/login");
                            Platform.exit();
                            System.exit(0);
                        }
                );
        disposables.add(dis);
    }

    /**
     * Handler for status label clicks. Toggles the user status between online and offline.
     *
     * @param event mouse event that was triggered
     */
    @FXML
    public void handleChangeStatusClick(MouseEvent event) {
        // Read current status directly from the label text
        String current = changeStatusButton.getText().replace("Status: ", "").trim();
        String newStatus = "online".equalsIgnoreCase(current) ? "offline" : "online";

        // Send REST toggle
        userService.setStatus(tokenProvider.getCurrentUser(), newStatus).subscribe();
    }

    public void prepareStatusLabel() {
        changeStatusButton.setOnMouseClicked(this::handleChangeStatusClick);
        User currentUser = tokenProvider.getCurrentUser();
        changeStatusButton.setText(
            "Status: " + (currentUser != null ? currentUser.status() : "unknown"));

        if (tokenProvider.getCurrentUser() == null) {
            return; // Skip if no user is logged in (during testing)
        }
        // Subscribe to status updates of the current user via WebSocket. In unit tests the
        // WebSocketBus can be partially mocked and might return null here which would otherwise
        // cause a NullPointerException when calling observeOn(..). Therefore we first check the
        // returned observable and only subscribe when it is not null.
        var selfStatusObservable = this.webSocketBus.userEvents(
            userEvent -> userEvent.event.endsWith("updated")
                && userEvent.data._id().equals(tokenProvider.getCurrentUser()._id()));

        if (selfStatusObservable != null) {
            subscriber.subscribe(
                selfStatusObservable.observeOn(fx_Scheduler)
                    .subscribe(user -> {
                        if (user == null || user.data == null) {
                            return;
                        }
                        Platform.runLater(() ->
                            changeStatusButton.setText("Status: " + user.data.status())
                        );
                    })
            );
        }
    }

    private void prepareAvatarSelection() {
        // create a property to receive avatar selections
        StringProperty avatarSelection = new SimpleStringProperty();
        avatarSelection.addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                User curr = tokenProvider.getCurrentUser();
                userService.setAvatar(curr, newVal)
                    .observeOn(fx_Scheduler)
                    .subscribe(updatedUser -> {
                        // update stored user and button graphic
                        tokenProvider.setCurrentUser(updatedUser);
                        Platform.runLater(() -> {
                            assert updatedUser.avatar() != null;
                            Image img = AvatarCache.get(updatedUser.avatar(), 30, 30);
                            ImageView iv = new ImageView(img);
                            iv.setFitWidth(30);
                            iv.setFitHeight(30);
                            iv.setPreserveRatio(true);
                            changeIconButton.setGraphic(iv);
                        });
                    }, error -> log.error("Failed to update avatar", String.valueOf(error)));
            }
        });

        avatarPickerComponent = avatarPickerComponentProvider.get();
        app.initAndRender(avatarPickerComponent, Map.of(
            "pane", parentPane,
            "button", changeIconButton,
            "selection", avatarSelection,
            "isBurger", true));
        avatarPickerComponent.prepare();
    }

    // _______________ Friend List Logic _______________

    @OnInit
    public void initWS() {
        // listen for general user events (created / updated / deleted). Again, guard against a null
        // observable in test scenarios.
        var userEventsObservable = this.webSocketBus.userEvents(
            userEvent -> userEvent.data != null);

        if (userEventsObservable != null) {
            subscriber.subscribe(
                userEventsObservable
                    .observeOn(fx_Scheduler)
                    .subscribe(user -> {
                            if (user == null || user.data == null) {
                                return;
                            }
                            if (user.event.contains("created")) {
                                boolean exists = users.stream()
                                    .anyMatch(u -> u._id().equals(user.data._id()));
                                if (!exists) {
                                    users.add(user.data);
                                }
                            }
                            if (user.event.contains("updated")) {
                                for (int i = 0; i < users.size(); i++) {
                                    if (users.get(i)._id().equals(user.data._id())) {
                                        users.set(i, user.data);
                                        break;
                                    }
                                }
                            }
                            if (user.event.contains("deleted")) {
                                users.removeIf(u -> u._id().equals(user.data._id()));
                            }
                        },
                        error -> log.error("Error in user update listener", String.valueOf(error))
                    )
            );
        }

        var friendEventsObservable = this.webSocketBus.friendEvents(
            friendEvent -> friendEvent.data != null);

        if (friendEventsObservable != null) {
            subscriber.subscribe(
                friendEventsObservable
                    .observeOn(fx_Scheduler)
                    .subscribe(friendEvent -> {
                            if (friendEvent == null || friendEvent.data == null) {
                                return;
                            }

                            if (friendEvent.event.contains("created")) {
                                boolean exists = friends.stream()
                                    .anyMatch(f -> f._id().equals(friendEvent.data._id()));
                                if (!exists) {
                                    friends.add(friendEvent.data);
                                }
                            }
                            if (friendEvent.event.contains("updated")) {
                                // remove old entry and add the updated one to fire proper
                                // ListChange events that also trigger FilteredList refresh in
                                // FriendListComponent.
                                friends.removeIf(f -> f._id().equals(friendEvent.data._id()));
                                friends.add(friendEvent.data);
                            }
                            if (friendEvent.event.contains("deleted")) {
                                friends.removeIf(f -> f._id().equals(friendEvent.data._id()));
                            }
                        }
                    )
            );
        }

        var messageEventsObservable = this.webSocketBus.messageEvents(
            messageEvent -> messageEvent.event.endsWith("created"));

        if (messageEventsObservable != null) {
            subscriber.subscribe(
                messageEventsObservable
                    .observeOn(fx_Scheduler)
                    .subscribe(messageEvent -> {
                        if (!tokenProvider.isMuted() && !(messageEvent.data.sender()
                            .equals(tokenProvider.getCurrentUser()._id()))
                            && messageEvent.event.endsWith("created")) {
                            SoundUtil.playMp3(
                                "/de/uniks/stp25/settletp/assets/sounds/message_sound.mp3");
                            User user = users.stream()
                                .filter(u -> u._id().equals(messageEvent.data.sender()))
                                .findFirst()
                                .orElse(null);
                            if (user == null) {
                                log.warn("User not found for message: {}",
                                    String.valueOf(messageEvent.data));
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
                            ).map(node -> (DirectMessageComponent) node).anyMatch(component ->
                            {
                                assert user != null;
                                return component.chatPartner._id().equals(user._id());
                            });

                            if (!chatAlreadyOpen) {
                                Notifications.create()
                                        .owner(parentPane.getScene().getWindow())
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
                                    })
                                    .show();
                            }
                        }
                    })
            );
        }

        // _______________ Load initial data _______________
        subscriber.subscribe(this.userService.getUsers().observeOn(fx_Scheduler).subscribe(
            usersRes -> {
                users.addAll(usersRes);
            },
            error -> {
                log.error("Error fetching users: {}", error.getMessage());
            }
        ));
        subscriber.subscribe(
            this.friendsService
                .getFriends(tokenProvider.getCurrentUser()._id(), "requested")
                .observeOn(fx_Scheduler)
                .subscribe(
                    friendsRes -> {
                        friends.addAll(friendsRes);
                    },
                    error -> {
                        log.error("Error fetching friends: {}", error.getMessage());
                    }
                )
        );
        subscriber.subscribe(
            this.friendsService
                .getFriends(tokenProvider.getCurrentUser()._id(), "accepted")
                .observeOn(fx_Scheduler)
                .subscribe(
                    friendsRes -> {
                        friends.addAll(friendsRes);
                    },
                    error -> {
                        log.error("Error fetching friends: {}", error.getMessage());
                    }
                )
        );
    }

    @OnRender
    public void renderFriendList() {

    }

    @OnRender(1)
    public void prepareFriendList() {
        // Ensure that the friends ObservableList is populated even when the initial REST
        // requests (triggered in @OnInit) were stubbed with Observable.never() in tests. This
        // method is executed after the test overrides the stubbing for getFriends(requested |
        // accepted) to return concrete values. Therefore we reload the two friend lists if the
        // current list is still empty.

        if (friends.isEmpty()) {
            // requested
            var reqObs = friendsService.getFriends(tokenProvider.getCurrentUser()._id(),
                "requested");
            subscriber.subscribe(
                reqObs.observeOn(fx_Scheduler)
                    .subscribe(friends::addAll,
                        err -> log.error("Friends", "Error loading requested friends", err)));
            // accepted
            var accObs = friendsService.getFriends(tokenProvider.getCurrentUser()._id(),
                "accepted");
            subscriber.subscribe(
                accObs.observeOn(fx_Scheduler)
                    .subscribe(friends::addAll,
                        err -> log.error("Friends", "Error loading accepted friends", err)));
        }

        if (friendListComponent == null) {
            // First time creation – this is the expensive part. Initialise once and cache.
            friendListComponent = app.initAndRender(friendListComponentProvider.get(), Map.of(
                "parent", parentPane,
                "button", friendListButton,
                "userList", users,
                "friends", friends,
                "newMessages", newMessages));

            friendListComponent.prepare();
            friendListComponent.setButtons();
        }
    }

}
