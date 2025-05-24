package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.auth.AvatarPickerComponent;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.controller.menu.components.MainLobbyPlayersComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.GroupsService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AvatarCache;
import de.uniks.stp25.settletp.util.SoundUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import javax.inject.Inject;
import javax.inject.Provider;

import javafx.util.Duration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.controlsfx.control.Notifications;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.SubComponent;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

import java.util.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

import java.util.*;

@Title("SettleTP - Main Lobby")
@Controller
public class MainLobbyController extends SimpleController {


    private static final Image MUTED_ICON = new Image(
            MenuUserComponent.class.getResource("/de/uniks/stp25/settletp/assets/icons/mute_sound.png").toExternalForm()
    );

    private static final Image UNMUTED_ICON = new Image(
            MenuUserComponent.class.getResource("/de/uniks/stp25/settletp/assets/icons/sound.png").toExternalForm()
    );
    private static final Logger log = LogManager.getLogger(MainLobbyController.class);
    public ImageView soundIcon;
    private ArrayList<Game> games;
    private ArrayList<User> onlinePlayers;
    private ArrayList<User> offlinePlayers;

    public StackPane overlayPane;
    public Label welcomeLabel;
    public Button toggleSoundButton;
    public VBox playersContainer;
    public VBox gamesContainer;
    public Button createGameButton;
    public Button logoutButton;
    public Button burgerMenuButton;

    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;

    @Inject
    public Provider<FriendListComponent> friendListComponentProvider;

    @Inject
    public Provider<CreateGameComponent> createGameComponentProvider;

    @Inject
    FulibFxApp app;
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
    public WebSocketClient webSocketClient;

    @Inject
    GroupsService groupsService;

    ObservableList<User> users = FXCollections.observableArrayList();
    ObservableList<Friend> friends = FXCollections.observableArrayList();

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
            app.stage().setHeight(1024 + app.stage().getHeight() - app.stage().getScene().getHeight());
            app.stage().centerOnScreen();
        });
    }

    @OnRender
    public void render() {
        disposables.subscribe(this.userService.getUsers().observeOn(fx_Scheduler).subscribe(
                usersRes -> {
                    users.addAll(usersRes);
                },
                error -> {
                    System.out.println("Error fetching users: " + error.getMessage());
                }
        ));
        disposables.subscribe(
                this.friendsService
                        .getFriends(tokenProvider.getCurrentUser()._id(), "requested")
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                friendsRes -> {
                                    friends.addAll(friendsRes);
                                },
                                error -> {
                                    System.out.println("Error fetching friends: " + error.getMessage());
                                }
                        )
        );
        disposables.subscribe(
                this.friendsService
                        .getFriends(tokenProvider.getCurrentUser()._id(), "accepted")
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                friendsRes -> {
                                    friends.addAll(friendsRes);
                                },
                                error -> {
                                    System.out.println("Error fetching friends: " + error.getMessage());
                                }
                        )
        );
        disposables.subscribe(this.webSocketClient.listen("users.*.*", User.class)
                .observeOn(fx_Scheduler)
                .subscribe(
                        user -> {
                            if (user == null || user.data == null) {
                                return;
                            }
                            if (user.event.contains("created")) {
                                boolean exists = users.stream().anyMatch(u -> u._id().equals(user.data._id()));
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
                        error -> {
                            error.printStackTrace(); // <-- This avoids OnErrorNotImplementedException
                        }
                ));
        disposables.subscribe(this.webSocketClient.listen("users.*.friends.*.*", Friend.class)
                .observeOn(fx_Scheduler)
                .subscribe(
                        friendEvent -> {
                            if (friendEvent == null || friendEvent.data == null) return;

                            if (friendEvent.event.contains("created")) {
                                boolean exists = friends.stream().anyMatch(f -> f._id().equals(friendEvent.data._id()));
                                if (!exists) {
                                    friends.add(friendEvent.data);
                                }
                            }
                            if (friendEvent.event.contains("updated")) {
                                for (int i = 0; i < friends.size(); i++) {
                                    if (friends.get(i)._id().equals(friendEvent.data._id())) {
                                        friends.set(i, friendEvent.data);
                                        break;
                                    }
                                }
                            }
                            if (friendEvent.event.contains("deleted")) {
                                friends.removeIf(f -> f._id().equals(friendEvent.data._id()));
                            }
                        }
        ));

        disposables.subscribe(
                webSocketClient.listen("groups.*.messages.*.created", Message.class)
                        .observeOn(fx_Scheduler) // Already puts you on JavaFX thread
                        .subscribe(messageEvent -> {
                            if (!tokenProvider.isMuted() && !(messageEvent.data.sender().equals(tokenProvider.getCurrentUser()._id())) && messageEvent.event.endsWith("created")) {
                                SoundUtil.playMp3("/de/uniks/stp25/settletp/assets/sounds/message_sound.mp3");
                                User user = users.stream()
                                        .filter(u -> u._id().equals(messageEvent.data.sender()))
                                        .findFirst()
                                        .orElse(null);
                                if (user == null) {
                                    log.warn("User not found for message: {}", messageEvent.data);
                                }
                                Image avatarImage = user != null ? AvatarCache.get(user.avatar(), 64, 64) : null;
                                ImageView avatarView = new ImageView(avatarImage);
                                avatarView.setFitWidth(48);
                                avatarView.setFitHeight(48);

                                Notifications.create()
                                        .title(user != null ? user.name() : "New Message")
                                        .text("You have a new message.")
                                        .graphic(avatarImage != null ? avatarView : null)
                                        .hideAfter(Duration.seconds(5))
                                        .position(Pos.BOTTOM_RIGHT)
                                        .onAction(event -> {
                                            DirectMessageComponent component = app.initAndRender(
                                                    directMessageComponentProvider.get(),
                                                    Map.of("chatPartner", Objects.requireNonNull(user))
                                            );
                                            component.prepare(overlayPane);
                                        })
                                        .show();
                            }
                        })
        );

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

    @OnRender(2)
    public void prepareFriendList() {
        FriendListComponent friendListComponent =
                app.initAndRender(friendListComponentProvider.get(), Map.of(
                        "parent", overlayPane,
                        "button", burgerMenuComponent.friendListButton,
                        "userList", users,
                        "friends", friends));
        friendListComponent.prepare();
        friendListComponent.setButtons();
    }

    @OnRender(3)
    public void prepareWelcomeLabel() {
        if (tokenProvider.getCurrentUser() != null) {
            welcomeLabel.setText("Welcome, " + tokenProvider.getCurrentUser().name());
        } else {
            welcomeLabel.setText("Welcome, Anon");
        }
    }

    /**
     * Bereitet das CreateGame-Overlay vor, indem es in den Overlay-Pane eingebunden wird und
     * initial versteckt.
     */
    @OnRender
    public void prepareCreateGame() {
        createGameComponent = createGameComponentProvider.get();
        app.initAndRender(createGameComponent);
        createGameComponent.prepare(overlayPane);
    }

    @OnRender(1)
    public void renderJoinGameComponent() {
    }

    @OnRender
    public void renderGames() {
        Observable<List<Game>> obsGames = gameService.getGames();
        if (games == null) {
            games = new ArrayList<>();
        }
        obsGames.observeOn(fx_Scheduler).subscribe(
                receivedGames -> {
                    System.out.println(receivedGames.size());
                    for (Game game : receivedGames) {
                        games.add(game);
                    }
                    updateGames();
                },
                error -> {
                    Dialog.error(error, "render Games failed");
                }
        );
    }

    @OnRender
    public void connectGamesToWS() {
        subscriber.subscribe(
                this.webSocketClient.listen("games.*.*", Game.class).observeOn(fx_Scheduler).subscribe(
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
                ));
    }

    private void updateGames() {
        games.sort(Comparator.comparing(Game::createdAt).reversed());
        gamesContainer.getChildren().clear();
        for (Game game : games) {
            GamesComponent gamesComponent = gamesComponentProvider.get();
            app.initAndRender(gamesComponent, Map.of("item", game, "overlayPane", overlayPane));
            gamesContainer.getChildren().add(gamesComponent);
        }
    }


    @OnRender
    public void renderPlayers() {
        playersContainer.getChildren().clear();
        Observable<List<User>> obsUsers = userService.getUsers();
        obsUsers.observeOn(fx_Scheduler).subscribe(
                users -> {
                    if (onlinePlayers == null) {
                        onlinePlayers = new ArrayList<>();
                    }
                    if (offlinePlayers == null) {
                        offlinePlayers = new ArrayList<>();
                    }

                    for (User user : users) {
                        if (user.status().equals("online")) {
                            onlinePlayers.add(user);
                        }
                    }
                    for (User user : users) {
                        if (user.status().equals("offline")) {
                            offlinePlayers.add(user);
                        }
                    }
                    updatePlayers();
                },
                error -> {
                    Dialog.error(error, "render player failed");
                }
        );
    }

    @OnRender
    public void connectPlayersToWS() {
        subscriber.subscribe(
                this.webSocketClient.listen("users.*.*", User.class).observeOn(fx_Scheduler).subscribe(
                        userEvt -> {
                            if (userEvt.event.contains("created")) {
                                if (userEvt.data.status().equals("online")) {
                                    onlinePlayers.add(userEvt.data);
                                } else {
                                    offlinePlayers.add(userEvt.data);
                                }
                            } else if (userEvt.event.contains("updated")) {
                                for (int i = 0; i < onlinePlayers.size(); i++) {
                                    if (onlinePlayers.get(i)._id().equals(userEvt.data._id())) {
                                        onlinePlayers.remove(i);
                                    }
                                }
                                for (int i = 0; i < offlinePlayers.size(); i++) {
                                    if (offlinePlayers.get(i)._id().equals(userEvt.data._id())) {
                                        offlinePlayers.remove(i);
                                    }
                                }
                                if (userEvt.data.status().equals("online")) {
                                    onlinePlayers.add(userEvt.data);
                                } else {
                                    offlinePlayers.add(userEvt.data);
                                }
                            } else if (userEvt.event.contains("deleted")) {
                                for (int i = 0; i < onlinePlayers.size(); i++) {
                                    if (onlinePlayers.get(i)._id().equals(userEvt.data._id())) {
                                        onlinePlayers.remove(i);
                                    }
                                }
                                for (int i = 0; i < offlinePlayers.size(); i++) {
                                    if (offlinePlayers.get(i)._id().equals(userEvt.data._id())) {
                                        offlinePlayers.remove(i);
                                    }
                                }
                            }
                            updatePlayers();
                        },
                        error -> {
                            Dialog.error(error, "updating player failed");
                        }
                ));
    }

    private void updatePlayers() {
        onlinePlayers.sort(Comparator.comparing(User::name, String.CASE_INSENSITIVE_ORDER));
        offlinePlayers.sort(Comparator.comparing(User::name, String.CASE_INSENSITIVE_ORDER));
        playersContainer.getChildren().clear();
        for (User user : onlinePlayers) {
            MainLobbyPlayersComponent playersComponent = playersComponentProvider.get();
            app.initAndRender(playersComponent, Map.of("player", user));
            playersContainer.getChildren().add(playersComponent);
        }
        for (User user : offlinePlayers) {
            MainLobbyPlayersComponent playersComponent = playersComponentProvider.get();
            app.initAndRender(playersComponent, Map.of("player", user));
            playersContainer.getChildren().add(playersComponent);
        }
    }

    @OnRender
    public void prepareMuteButton() {
        this.toggleSoundButton.setOnMouseClicked(this::toggleMute);
        if (tokenProvider.isMuted()) {
            soundIcon.setImage(MUTED_ICON);
        } else {
            soundIcon.setImage(UNMUTED_ICON);
            SoundUtil.playMp3("/de/uniks/stp25/settletp/assets/sounds/sound_on.mp3");
        }
        toggleSoundButton.setStyle("-fx-background-color: transparent;-fx-border-color: white; -fx-border-width: 2;");
    }

    private void toggleMute(MouseEvent mouseEvent) {
        tokenProvider.setMuted(!tokenProvider.isMuted());

        if (tokenProvider.isMuted()) {
            soundIcon.setImage(MUTED_ICON);
        } else {
            soundIcon.setImage(UNMUTED_ICON);
            SoundUtil.playMp3("/de/uniks/stp25/settletp/assets/sounds/message_sound.mp3");
        }
        log.info("Sound toggled: {}", tokenProvider.isMuted() ? "Muted" : "Unmuted");
    }

    @FXML
    public void createGameButtonClicked() {
        // Öffne das CreateGame-Overlay

        createGameComponent.open();
    }

    @OnDestroy
    public void destroyController() {
        super.dispose();
    }

    @FXML
    public void handleLogoutButton() {
        Disposable dis = authService.logout()
                .observeOn(fx_Scheduler).subscribe(
                        response -> {
                            app.show("/login/login");
                        }, error -> {
                            Dialog.error(error, "logout failed");
                        }
                );
        disposables.add(dis);
    }
}
