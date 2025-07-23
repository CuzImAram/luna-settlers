package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

import de.uniks.stp25.settletp.controller.auth.components.AvatarPickerComponent;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.rest.AuthService;
import de.uniks.stp25.settletp.services.rest.FriendsService;
import de.uniks.stp25.settletp.services.rest.GameManagementService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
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
import org.fulib.fx.annotation.event.OnDestroy;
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
    @FXML
    public Button leaveMatchButton;

    final ObservableList<User> users = FXCollections.observableArrayList();
    final ObservableList<Friend> friends = FXCollections.observableArrayList();
    final ObservableList<User> newMessages = FXCollections.observableArrayList();

    // click blocker is used to register a click next to the burger menu
    public final Region clickBlocker = new Region();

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
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public SoundService soundService;


    @Inject
    public Provider<AvatarPickerComponent> avatarPickerComponentProvider;

    public static Subscriber subscriber = new Subscriber();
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
     * the list cells for every user – can take noticeable time.  Therefore, we create it only once
     * and reuse the instance every time the burger menu is shown instead of instantiating a fresh
     * one for every render cycle.
     */
    private FriendListComponent friendListComponent;

    @Inject
    public BurgerMenuComponent() {
    }


    /**
     * wrapper for prepare(false) so the default burger meue is easy to show
     */
    public void prepare() {
        this.prepare(false);
    }

    /**
     * Prepares the burger menu component. This method is called in the parent controller
     *
     * @param showLeaveMatchButton if set to true display the possibility to leave a match
     */
    public void prepare(boolean showLeaveMatchButton) {
        createClickBlocker();
        parentPane.getChildren().add(this);
        // pin to the top right corner of the screen
        StackPane.setAlignment(this, Pos.TOP_RIGHT);
        // hide menu initially
        this.setVisible(false);
        this.setManaged(false);
        menuButton.setOnAction(actionEvent1 -> handleBurgerMenuButton());
        burgerMenuReturnButton.setOnAction(actionEvent -> handleBurgerMenuButton());
        closeGameButton.setOnAction(this::handleCloseGameButton);
        logoutButton.setOnAction(this::handleLogoutButton);
        if (showLeaveMatchButton) {
            if (!this.entryListBox.getChildren().contains(leaveMatchButton)) {
                this.entryListBox.getChildren().add(leaveMatchButton);
            }
            leaveMatchButton.setOnAction(this::handleLeaveMatchButton);
        } else {
            this.entryListBox.getChildren().remove(leaveMatchButton);
        }
        //  init status label
        prepareStatusLabel();
        prepareAvatarSelection();
    }

    /**
     * Dispose all subscriptions when this component is destroyed to avoid memory leaks / hanging
     * threads that would otherwise prevent the JavaFX application from terminating.
     */
    @OnDestroy
    public void destroy() {
        // Dispose RxJava subscriptions tracked via Subscriber and CompositeDisposable
        subscriber.dispose();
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

        this.menuVisible = false;
    }

    /**
     * Opens the menu and sets the position of the menu to the button.
     */
    private void openMenu() {
        // enable click blocker
        clickBlocker.setDisable(false);
        // show a menu immediately to allow layout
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

    private void handleBurgerMenuButton() {
        if (menuVisible) {
            closeMenu();
        } else {
            openMenu();
        }
    }

    private void handleLeaveMatchButton(ActionEvent actionEvent) {
        // try to remove user from all games.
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

        // clean active game cache
        if (this.activeGameCache != null) {
            this.activeGameCache.clean();
        }

        // clean active game service
        if (this.activeGameService != null) {
            this.activeGameService.clean();
        }
        // goto main lobby
        app.show("/mainMenu/mainLobby");

        System.gc();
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

        //will be done in future UserManagementService
        Disposable dis = authService.logout()
            .observeOn(fx_Scheduler).subscribe(
                response -> {
                    Disposable dis2 = userService.setStatus(tokenProvider.getCurrentUser(),
                            "offline")
                        .observeOn(fx_Scheduler)
                        .subscribe(
                            response2 -> app.show("/login/login"),
                            error2 -> {
                                Dialog.error(error2, "set Offline failed");
                                app.show("/login/login");
                            }
                        );
                    subscriber.subscribe(dis2);
                }, error -> Dialog.error(error, "logout failed")
            );
        subscriber.subscribe(dis);
        webSocketBus.dispose();
    }

    private void handleCloseGameButton(ActionEvent actionEvent) {
        // Dispose WebSocket subscriptions first to prevent race conditions
        webSocketBus.dispose();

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
                    app.stop();
                    Platform.exit();
                    System.exit(0);
                },
                error -> {
                    Dialog.error(error, "set Offline failed");
                    app.stop();
                    Platform.exit();
                    System.exit(0);
                }
            );
        subscriber.subscribe(dis);
    }

    /**
     * Handler for status label clicks. Toggles the user status between online and offline.
     *
     * @param event mouse event that was triggered
     */
    @FXML
    public void handleChangeStatusClick(MouseEvent event) {
        // Read the current status directly from the label text
        String current = changeStatusButton
            .getText().replace("Status: ", "").trim();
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
        // WebSocketBus can be partially mocked and might return null here, which would otherwise
        // cause a NullPointerException when calling observeOn(..). Therefore we first check the
        // returned observable and only subscribe when it is not null.
        var selfStatusObservable = this.webSocketBus.userEvents(
            userEvent -> {
                if (tokenProvider.getCurrentUser() != null) {
                    return userEvent.event().endsWith("updated")
                        && userEvent.data()._id().equals(tokenProvider.getCurrentUser()._id());
                } else {
                    return false;
                }
            });

        if (selfStatusObservable != null) {
            subscriber.subscribe(
                selfStatusObservable.observeOn(fx_Scheduler)
                    .subscribe(user -> {
                        if (user == null || user.data() == null) {
                            return;
                        }
                        Platform.runLater(() ->
                            changeStatusButton.setText("Status: " + user.data().status())
                        );
                    })
            );
        }
    }

    private void prepareAvatarSelection() {
        // create a property to receive avatar selections
        StringProperty avatarSelection = new SimpleStringProperty();
        avatarSelection
            .addListener((obs, oldVal, newVal) -> {
                if (newVal != null && !newVal.isEmpty()) {
                    User curr = tokenProvider.getCurrentUser();
                    subscriber.subscribe(
                        userService.setAvatar(curr, newVal)
                            .observeOn(fx_Scheduler)
                            .subscribe(updatedUser -> {
                                // update stored user and button graphic
                                tokenProvider.setCurrentUser(updatedUser);
                                Platform.runLater(() -> {
                                    assert updatedUser.avatar() != null;
                                    Image img = AvatarCache.get(
                                        updatedUser.avatar(),
                                        30,
                                        30);
                                    ImageView iv = new ImageView(img);
                                    iv.setFitWidth(30);
                                    iv.setFitHeight(30);
                                    iv.setPreserveRatio(true);
                                    changeIconButton.setGraphic(iv);
                                });
                            }, error -> log.error(
                                "BurgerMenu",
                                "Failed to update avatar",
                                String.valueOf(error)))
                    );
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
        subscriber.dispose();
        // Listen for general user events (created / updated / deleted). Again, guard against a null
        // observable in test scenarios.
        var userEventsObservable = this.webSocketBus.userEvents(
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

        var friendEventsObservable = this.webSocketBus.friendEvents(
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

        var messageEventsObservable = this.webSocketBus.messageEvents(
            messageEvent -> messageEvent.event().endsWith("created"));

        if (messageEventsObservable != null) {
            subscriber.subscribe(
                messageEventsObservable
                    .observeOn(fx_Scheduler)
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
        subscriber.subscribe(this.userService.getUsers().observeOn(fx_Scheduler).subscribe(
            users::addAll,
            error -> log.error("Error fetching users: {}", error.getMessage())
        ));
        subscriber.subscribe(
            this.friendsService
                .getFriends(tokenProvider.getCurrentUser()._id(), "requested")
                .observeOn(fx_Scheduler)
                .subscribe(
                    friends::addAll,
                    error -> log.error(
                        "Friends",
                        "Error fetching friends: {}",
                        error.getMessage())
                )
        );
        subscriber.subscribe(
            this.friendsService
                .getFriends(tokenProvider.getCurrentUser()._id(), "accepted")
                .observeOn(fx_Scheduler)
                .subscribe(
                    friends::addAll,
                    error -> log.error(
                        "Friends",
                        "Error fetching friends: {}",
                        error.getMessage())
                )
        );
    }

    @OnRender(1)
    public void prepareFriendList() {
        // Ensure that the friends ObservableList is populated even when the initial REST
        // requests (triggered in @OnInit) were stubbed with Observable.never() in tests. This
        // method is executed after the test overrides the stubbing for getFriends(requested |
        // accepted) to return concrete values. Therefore, we reload the two friend lists if the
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
            // First time creation – this is the expensive part. Initialize once and cache.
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
