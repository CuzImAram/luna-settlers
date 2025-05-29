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
import de.uniks.stp25.settletp.model.enums.Status;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.services.REST.GroupsService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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
    private ArrayList<Game> games;
    public ArrayList<User> onlinePlayers;
    public ArrayList<User> offlinePlayers;
    private static ArrayList<Friend> friendList;

    @FXML
    public ListView<User> playersListView;
    @FXML
    public StackPane overlayPane;
    @FXML
    public Label welcomeLabel;
    @FXML
    public Button toggleSoundButton;
    @FXML
    public VBox gamesContainer;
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
            app.stage().setWidth(1536);
            app.stage()
                .setHeight(1024 + app.stage().getHeight() - app.stage().getScene().getHeight());
            app.stage().centerOnScreen();
        });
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


    @OnRender
    public void renderGames() {
        Observable<List<Game>> obsGames = gameService.getGames();
        if (games == null) {
            games = new ArrayList<>();
        }

        subscriber.subscribe(obsGames.observeOn(fx_Scheduler).subscribe(
            receivedGames -> {
                games.addAll(receivedGames);
                updateGames();
            },
            error -> {
                Dialog.error(error, "render Games failed");
            }

        ));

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
                            games.add(gameEvt.data);
                        } else if (gameEvt.event.contains("updated")) {
                            for (int i = 0; i < games.size(); i++) {
                                if (games.get(i)._id().equals(gameEvt.data._id())) {
                                    games.set(i, gameEvt.data);
                                }
                            }
                        } else if (gameEvt.event.contains("deleted")) {
                            for (int i = 0; i < games.size(); i++) {
                                if (games.get(i)._id().equals(gameEvt.data._id())) {
                                    games.remove(i);
                                }
                            }
                        }
                        updateGames();
                    },
                    error -> {
                        Dialog.error(error, "updating Games failed");
                    }
                )
        );
    }

    /**
     * creates for each game a component in the gamelist.
     */
    private void updateGames() {
        games.sort(Comparator.comparing(Game::createdAt).reversed());
        gamesContainer.getChildren().clear();
        for (Game game : games) {
            GamesComponent gamesComponent = gamesComponentProvider.get();
            app.initAndRender(gamesComponent, Map.of("item", game, "overlayPane", overlayPane));
            gamesContainer.getChildren().add(gamesComponent);
        }
    }

    @OnInit
    public void initUsers(){
        subscriber.subscribe(
                this.userService.getUsers()
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                usersRes -> {
                                    this.users.addAll(usersRes);
                                }
                        )
        );
    }

    /**
     * get the player from the server, sorts them and shows them in the list
     */
    @OnRender
    public void renderPlayers() {
        this.sortedUsers = new SortedList<>(users, Comparator.comparing(User::status));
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
                                    Map.of("player", user)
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
        Disposable dis = authService.logout()
            .observeOn(fx_Scheduler).subscribe(
                response -> {
                    Disposable dis2 = userService.setStatus(tokenProvider.getCurrentUser(), Status.OFFLINE).subscribe(
                            response2 -> {},
                            error2 -> {
                                Dialog.error(error2, "set Offline failed");
                            }
                    );
                    app.show("/login/login");
                }, error -> {
                    Dialog.error(error, "logout failed");
                }
            );
        disposables.add(dis);
    }

    /**
     * gets the players freinds from the server, sorts and puts them in the local frindlist variable
     */
    @OnRender(0)
    public void getFriends() {
        if (friendList == null) {
            friendList = new ArrayList<>();
        }
        disposables.subscribe(
            friendsService.getFriends(tokenProvider.getCurrentUser()._id(), "accepted")
                .observeOn(fx_Scheduler).subscribe(
                    friends -> {
                        for (Friend friend : friends) {
                            friendList.add(friend);
                        }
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
                            for (int i = 0; i < friendList.size(); i++) {
                                if (evt.data._id().equals(friendList.get(i)._id())) {
                                    friendList.remove(i);
                                }
                            }
                        }
                    },
                    error -> {
                        Dialog.error(error, "updating friends failed");
                    }
                )
        );
    }

    /**
     * returns true, if the provided user has a requested or accepted friendrequest with the player.
     */
    public boolean isFriend(User user) {
        for (Friend friend : friendList) {
            if (user._id().equals(friend.to()) || user._id().equals(friend.from())) {
                return true;
            }
        }
        return false;
    }
}
