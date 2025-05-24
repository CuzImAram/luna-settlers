package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.controller.menu.components.MainLobbyPlayersComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.enums.Status;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.GroupsService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.SoundUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import de.uniks.stp25.settletp.services.REST.AuthService;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.services.REST.UserService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import javax.inject.Inject;
import javax.inject.Provider;

import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.SubComponent;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;
import org.fulib.fx.annotation.param.Params;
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

    private ArrayList<Game> openGames;
    private ArrayList<Game> runningGames;
    private ArrayList<User> onlinePlayers;
    private ArrayList<User> offlinePlayers;

    @FXML
    public StackPane overlayPane;
    @FXML
    public Label welcomeLabel;
    @FXML
    public Button toggleSoundButton;
    @FXML
    public VBox playersContainer;
    @FXML
    public VBox gamesContainer;
    @FXML
    public Button createGameButton;
    @FXML
    public Button logoutButton;
    @FXML
    public Button burgerMenuButton;

    @Inject
    @SubComponent
    public BurgerMenuComponent burgerMenuComponent;

    @Inject
    public Provider<FriendListComponent> friendListComponentProvider;

    @Inject
    @SubComponent
    public CreateGameComponent createGameComponent;

    @Inject
    FulibFxApp app;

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
    public AuthService authService;

    @Inject
    public Provider<GamesComponent> gamesComponentProvider;

    @Inject
    public Provider<MainLobbyPlayersComponent> playersComponentProvider;

    @Inject
    public MainLobbyController() {
    }

    @OnInit
    public void initController() {
        super.init();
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
        disposables.subscribe(this.webSocketClient.listen("users.*.*", User.class)
                .observeOn(fx_Scheduler)
                .subscribe(
                        user -> {
                            if (user == null || user.data == null) return;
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
    }



    @OnRender(1)
    public void prepareBurgerMenu() {
        burgerMenuComponent.prepare(overlayPane, burgerMenuButton);
    }

    @OnRender
    public void prepareFriendList() {
        FriendListComponent friendListComponent =
                app.initAndRender(friendListComponentProvider.get(),Map.of("userList", users, "friends", friends));
        friendListComponent.prepare(overlayPane, burgerMenuComponent.friendListButton);
        friendListComponent.setButtons();
    }

    /**
     * Bereitet das CreateGame-Overlay vor, indem es in den Overlay-Pane eingebunden wird und
     * initial versteckt.
     */
    @OnRender
    public void prepareCreateGame() {
        createGameComponent.prepare(overlayPane);
    }

    @OnRender(1)
    public void renderJoinGameComponent() {
    }

    @OnRender
    public void renderWelcomeLabel(){
        welcomeLabel.setText("Welcome, " + tokenProvider.getCurrentUser().name());
    }

    @OnRender
    public void renderGames() {
        Observable<List<Game>> obsGames = gameService.getGames();
        if (openGames == null) {
            openGames = new ArrayList<>();
        }
        if(runningGames == null){
            runningGames = new ArrayList<>();
        }
        obsGames.observeOn(fx_Scheduler).subscribe(
                receivedGames -> {
                    for (Game game : receivedGames) {
                        //TODO sort games in openGames and runningGames depending on the state
                        openGames.add(game);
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
                            //TODO sort games in openGames and runningGames depending on the state
                            if (gameEvt.event.contains("created")) {
                                openGames.add(gameEvt.data);
                            } else if (gameEvt.event.contains("updated")) {
                                for (int i = 0; i < openGames.size(); i++) {
                                    if (openGames.get(i)._id().equals(gameEvt.data._id())) {
                                        openGames.set(i, gameEvt.data);
                                    }
                                }
                            } else if (gameEvt.event.contains("deleted")) {
                                for (int i = 0; i < openGames.size(); i++) {
                                    if (openGames.get(i)._id().equals(gameEvt.data._id())) {
                                        openGames.remove(i);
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
        openGames.sort(Comparator.comparing(Game::createdAt).reversed());
        runningGames.sort(Comparator.comparing(Game::createdAt).reversed());
        gamesContainer.getChildren().clear();
        for (Game game : openGames) {
            GamesComponent gamesComponent = gamesComponentProvider.get();
            app.initAndRender(gamesComponent, Map.of("item", game, "overlayPane", overlayPane));
            gamesContainer.getChildren().add(gamesComponent);
        }
        for (Game game : runningGames) {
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
    public void prepareStatusLabel() {
        if (tokenProvider.getCurrentUser() == null) {
            return; // Skip if no user is logged in (during testing)
        }
        disposables.subscribe(this.webSocketClient.listen("users." + tokenProvider.getCurrentUser()._id() + ".updated", User.class)
                .observeOn(fx_Scheduler)
                .subscribe(
                        user -> {
                            if (user == null || user.data == null) return;
                            // update the status label in the burger menu
                            Platform.runLater(() ->
                                    burgerMenuComponent.getStatusLabel()
                                            .setText("Status: " + user.data.status())
                            );
                        }
                )
        );
    }

    @FXML
    public void createGameButtonClicked() {
        // Öffne das CreateGame-Overlay

        createGameComponent.open();
    }

    @OnDestroy
    public void destroyController() {
        subscriber.dispose();
        super.dispose();
    }

    @FXML
    public void handleLogoutButton() {
        userService.setStatus(tokenProvider.getCurrentUser(), Status.OFFLINE).subscribe();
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
