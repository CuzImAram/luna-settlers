package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.controller.menu.components.ChatUserComponent;
import de.uniks.stp25.settletp.controller.menu.components.CreateGameComponent;
import de.uniks.stp25.settletp.controller.menu.components.DirectMessageComponent;
import de.uniks.stp25.settletp.controller.menu.components.FriendListComponent;
import de.uniks.stp25.settletp.controller.menu.components.GamesComponent;
import de.uniks.stp25.settletp.controller.menu.components.MainLobbyPlayersComponent;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.services.REST.GroupsService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import io.reactivex.rxjava3.disposables.Disposable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import javax.inject.Inject;
import javax.inject.Provider;

import org.controlsfx.control.Notifications;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

@Title("Luna Settlers")
@Controller
public class MainLobbyController extends SimpleController {

    public static final AppLogger log = AppLogger.of(MainLobbyController.class);
    private static Image MUTED_ICON;
    private static Image UNMUTED_ICON;
    public ImageView soundIcon;

    @FXML
    public ListView<User> playersListView;
    @FXML
    public ListView<Game> gamesListView;
    @FXML
    public StackPane overlayPane;
    @FXML
    public Label welcomeLabel;
    @FXML
    public Button toggleSoundButton;
    @FXML
    public Button createGameButton;
    @FXML
    public Button logoutButton;
    @FXML
    public Button burgerMenuButton;

    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;

    @Inject
    public Provider<FriendListComponent> friendListComponentProvider;

    @Inject
    public Provider<CreateGameComponent> createGameComponentProvider;

    @Inject
    public FulibFxApp app;
    @Inject
    Provider<DirectMessageComponent> directMessageComponentProvider;

    @Inject
    FxFor fxFor;
    @Inject
    public TokenProvider tokenProvider;

    @Inject
    public Subscriber subscriber;

    @Inject
    public GameService gameService;

    @Inject
    public UserService userService;

    @Inject
    FriendsService friendsService;
    @Inject
    GroupsService groupsService;
    @Inject
    WebSocketBus webSocketBus;


    public ObservableList<User> users = FXCollections.observableArrayList();
    private SortedList<User> sortedUsers;

    public ObservableList<Game> gamesList = FXCollections.observableArrayList();
    public SortedList<Game> sortedGames;

    public ObservableList<Friend> friendList = FXCollections.observableArrayList();

    @Inject
    AuthService authService;
    @Inject
    public Provider<GamesComponent> gamesComponentProvider;

    @Inject
    public Provider<MainLobbyPlayersComponent> playersComponentProvider;

    BurgerMenuComponent burgerMenuComponent;

    CreateGameComponent createGameComponent;


    @Inject
    public MainLobbyController() {
    }

    @OnInit
    public void initController() {
        super.init();
        // stage formatting
        Platform.runLater(() -> {
            app.stage().setResizable(true);
            // Prevent window from being resized below 900x600
            app.stage().setMinWidth(900);
            app.stage().setMinHeight(600);
            app.stage().setWidth(1536);
            app.stage()
                    .setHeight(1024 + app.stage().getHeight() - app.stage().getScene().getHeight());
            app.stage().centerOnScreen();
        });
        disposables.subscribe(
                this.userService.updateUser(
                        tokenProvider.getCurrentUser()._id(),
                        null,
                        "online",
                        null,
                        null
                ).observeOn(fx_Scheduler).subscribe(user -> {
                            log.info("Login", "Set status to online for user: {}", user._id());
                        },
                        throwable -> {
                            log.error("Login", "Failed to update user", throwable);
                        }));
    }

    @OnRender(1)
    public void prepareBurgerMenu() {
        burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent, Map.of(
                "parent", overlayPane,
                "button", burgerMenuButton
        ));
        burgerMenuComponent.prepare();
    }


    /**
     * Sets the name at the top of the screen
     */
    @OnRender(3)
    public void prepareWelcomeLabel() {
        welcomeLabel.setText("Welcome, " + tokenProvider.getCurrentUser().name());
    }


    /**
     * updates the list of Games.
     */
    @OnRender
    public void connectGamesToWS() {
        subscriber.subscribe(
                this.webSocketBus.gameEvents(
                                gameEvent -> gameEvent.data != null)
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                gameEvt -> {
                                    if (gameEvt.event.contains("created")) {
                                        gamesList.add(gameEvt.data);
                                    } else if (gameEvt.event.contains("updated")) {
                                        for (int i = 0; i < gamesList.size(); i++) {
                                            if (gamesList.get(i)._id().equals(gameEvt.data._id())) {
                                                gamesList.set(i, gameEvt.data);
                                            }
                                        }
                                    } else if (gameEvt.event.contains("deleted")) {
                                        gamesList.removeIf(game -> game._id().equals(gameEvt.data._id()));
                                    }
                                },
                                error -> {
                                    Dialog.error(error, "updating Games failed");
                                }
                        )
        );
    }

    @OnInit
    public void initFriends() {
        subscriber.subscribe(
                this.friendsService.getFriends(
                        tokenProvider.getCurrentUser()._id(),
                        "requested"
                ).observeOn(fx_Scheduler).subscribe(
                        friendsRes ->
                                friendList.addAll(friendsRes)
                )
        );
    }


    @OnInit
    public void initGames() {
        subscriber.subscribe(
                this.gameService.getGames()
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                gamesRes -> {
                                    this.gamesList.addAll(gamesRes);
                                    log.info("Lobby", "Loaded Games");
                                },
                                error -> {
                                    log.error("Lobby", error.getMessage());
                                }

                        )
        );
    }

    @OnInit
    public void initUsers() {
        subscriber.subscribe(
                this.userService.getUsers()
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                usersRes -> {
                                    this.users.addAll(usersRes);
                                    log.info("Lobby", "Loaded Users");
                                },
                                error -> {
                                    log.error("Lobby", error.getMessage());
                                }
                        )
        );
    }

    @OnRender
    public void renderGames() {
        this.sortedGames = new SortedList<>(
                gamesList,
                Comparator.comparing(Game::createdAt).reversed()
        );
        this.gamesListView.setItems(sortedGames);
        this.gamesListView.setCellFactory(
                listView -> new ListCell<>() {
                    @Override
                    protected void updateItem(Game game, boolean empty) {
                        super.updateItem(game, empty);
                        if (empty || game == null) {
                            setGraphic(null);
                        } else {
                            GamesComponent gamesComponent = app.initAndRender(
                                    gamesComponentProvider.get(),
                                    Map.of("item", game, "overlayPane", overlayPane)
                            );
                            setGraphic(gamesComponent);
                        }
                    }
                }
        );
    }

    /**
     * get the player from the server, sorts them and shows them in the list
     */
    @OnRender
    public void renderPlayers() {
        User currentUser = tokenProvider.getCurrentUser();

        FilteredList<User> filteredUsers = new FilteredList<>(users, user ->
                !user._id().equals(currentUser._id())
        );

        this.sortedUsers = new SortedList<>(
                filteredUsers,
                Comparator
                        // "online" before "offline"
                        .comparing((User u) -> {
                            String status = u.status().toLowerCase();
                            return status.equals("online") ? 0 : 1; // online = 0, offline = 1
                        })
                        // Then by name
                        .thenComparing(User::name, String.CASE_INSENSITIVE_ORDER)
        );
        this.playersListView.setItems(sortedUsers);
        this.playersListView.setCellFactory(
                listView -> new ListCell<>() {
                    @Override
                    protected void updateItem(User user, boolean empty) {
                        super.updateItem(user, empty);
                        if (empty || user == null) {
                            setGraphic(null);
                        } else {
                            MainLobbyPlayersComponent playerComponent = app.initAndRender(
                                    playersComponentProvider.get(),
                                    Map.of("player", user,
                                            "friends", friendList)
                            );
                            setGraphic(playerComponent);
                        }
                    }
                }
        );
    }

    /**
     * updates the list of players.
     */
    @OnRender
    public void connectPlayersToWS() {
        subscriber.subscribe(
                this.webSocketBus.userEvents(
                                userEvent -> userEvent.data != null)
                        .observeOn(fx_Scheduler).subscribe(
                                userEvt -> {
                                    if (userEvt.event.contains("created")) {
                                        users.add(userEvt.data);
                                    } else if (userEvt.event.contains("updated")) {
                                        for (int i = 0; i < users.size(); i++) {
                                            if (users.get(i)._id().equals(userEvt.data._id())) {
                                                users.set(i, userEvt.data);
                                            }
                                        }
                                    } else if (userEvt.event.contains("deleted")) {
                                        users.removeIf(user -> user._id().equals(userEvt.data._id()));
                                    }
                                },
                                error -> {
                                    Dialog.error(error, "updating player failed");
                                }
                        )
        );
    }


    private void ensureSoundIconsLoaded() {
        if (MUTED_ICON == null) {
            MUTED_ICON = new Image(ChatUserComponent.class.getResource(
                    "/de/uniks/stp25/settletp/assets/icons/mute_sound.png").toExternalForm());
        }
        if (UNMUTED_ICON == null) {
            UNMUTED_ICON = new Image(ChatUserComponent.class.getResource(
                    "/de/uniks/stp25/settletp/assets/icons/sound.png").toExternalForm());
        }
    }

    @OnRender
    public void prepareMuteButton() {
        ensureSoundIconsLoaded();
        this.toggleSoundButton.setOnMouseClicked(this::toggleMute);
        if (tokenProvider.isMuted()) {
            soundIcon.setImage(MUTED_ICON);
        } else {
            soundIcon.setImage(UNMUTED_ICON);
        }
        toggleSoundButton.setStyle("-fx-background-color: transparent;");
    }

    private void toggleMute(MouseEvent mouseEvent) {
        tokenProvider.setMuted(!tokenProvider.isMuted());

        if (tokenProvider.isMuted()) {
            soundIcon.setImage(MUTED_ICON);
        } else {
            soundIcon.setImage(UNMUTED_ICON);
        }
        log.info("Sound toggled: {}", tokenProvider.isMuted() ? "Muted" : "Unmuted");
    }

    @FXML
    public void handleCreateGameButton() {
        createGameComponent = createGameComponentProvider.get();
        app.initAndRender(createGameComponent);
        overlayPane.getChildren().add(createGameComponent);
        // Ensure the new component gets keyboard focus
        Platform.runLater(createGameComponent.gameNameField::requestFocus);
    }

    @OnDestroy
    public void destroyController() {

        super.dispose();
        subscriber.dispose();
    }

    /**
     * logs the player out, wenn the logout button is pressed.
     */
    @FXML
    public void handleLogoutButton() {
        //will be done in future UserManagementService
        JavaFxUtil.disableFor(logoutButton, Duration.seconds(5));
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

    /**
     * gets the players freinds from the server, sorts and puts them in the local frindlist
     * variable
     */
    @OnRender(0)
    public void getFriends() {
        disposables.subscribe(
                friendsService.getFriends(tokenProvider.getCurrentUser()._id(), "accepted")
                        .observeOn(fx_Scheduler).subscribe(
                                friends -> {
                                    friendList.addAll(friends);
                                },
                                error -> {
                                    Dialog.error(error, "loading friends failed");
                                }
                        ));
    }

    /**
     * updates the local variable friendlist.
     */
    @OnRender(2)
    public void connectFriendToWS() {
        disposables.subscribe(
                this.webSocketBus.friendEvents(
                                friendEvent -> friendEvent.data != null)
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                evt -> {

                                    if (evt.event.contains("created")) {
                                        friendList.add(evt.data);
                                    } else if (evt.event.contains("updated")) {
                                        for (int i = 0; i < friendList.size(); i++) {
                                            if (evt.data._id().equals(friendList.get(i)._id())) {
                                                friendList.set(i, evt.data);
                                            }
                                        }
                                    } else if (evt.event.contains("deleted")) {
                                        friendList.removeIf(friend -> evt.data._id().equals(friend._id()));
                                    }
                                },
                                error -> {
                                    Dialog.error(error, "updating friends failed");
                                }
                        )
        );
    }
}
