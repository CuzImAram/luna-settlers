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


    private static Image MUTED_ICON;
    private static Image UNMUTED_ICON;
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

    @OnRender(1)
    public void prepareBurgerMenu() {
        burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent, Map.of(
                "parent", overlayPane,
                "button", burgerMenuButton
        ));
        burgerMenuComponent.prepare();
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

    private void ensureSoundIconsLoaded() {
        if (MUTED_ICON == null) {
            MUTED_ICON = new Image(MenuUserComponent.class.getResource("/de/uniks/stp25/settletp/assets/icons/mute_sound.png").toExternalForm());
        }
        if (UNMUTED_ICON == null) {
            UNMUTED_ICON = new Image(MenuUserComponent.class.getResource("/de/uniks/stp25/settletp/assets/icons/sound.png").toExternalForm());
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
            SoundUtil.playMp3("/de/uniks/stp25/settletp/assets/sounds/message_sound.mp3");
        }
        toggleSoundButton.setStyle("-fx-background-color: transparent;");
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
