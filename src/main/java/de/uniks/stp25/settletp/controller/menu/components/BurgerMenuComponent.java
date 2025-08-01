package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.controller.auth.components.AvatarPickerComponent;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.FriendListService;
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
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Provider;
import java.util.Map;

@Component(view = "BurgerMenuComponent.fxml")
public class BurgerMenuComponent extends VBox {

    private static final AppLogger log = AppLogger.of(BurgerMenuComponent.class);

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
    public static final Subscriber subscriber = new Subscriber();
    @Inject
    public FriendsService friendsService;
    @Inject
    public Scheduler fx_Scheduler;
    @Inject
    public GameManagementService gameManagementService;
    @Inject
    public Provider<FriendListService> friendListServiceProvider;

    @Param("parent")
    public StackPane parentPane;
    @Param("button")
    public Button menuButton;

    public AvatarPickerComponent avatarPickerComponent;
    // Cached instance of the FriendListComponent.
    private FriendListComponent friendListComponent;
    final ObservableList<User> users = FXCollections.observableArrayList();
    final ObservableList<Friend> friends = FXCollections.observableArrayList();
    final ObservableList<User> newMessages = FXCollections.observableArrayList();
    // click blocker is used to register a click next to the burger menu
    public final Region clickBlocker = new Region();
    private boolean menuVisible = false;

    @Inject
    public BurgerMenuComponent() {
    }


    /**
     * wrapper for prepare(false) so the default burger menu is easy to show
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

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
        this.friendListServiceProvider.get().clean();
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
        System.gc();
        // goto main lobby
        app.show("/mainMenu/mainLobby");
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
    public void initFriendListData() {
        this.friendListServiceProvider.get().initWS(users, friends, newMessages, parentPane);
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
