package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.auth.AvatarPickerComponent;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.controller.menu.components.MainLobbyPlayersComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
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

    private ArrayList<Game> games;
    private ArrayList<User> onlinePlayers;
    private ArrayList<User> offlinePlayers;
    private static ArrayList<Friend> friendList;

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
    public FriendsService friendsService;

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
    }

    @OnRender
    public void renderWelcomeLabel(){
        if(tokenProvider.getCurrentUser() != null) {
            welcomeLabel.setText("Welcome, " + tokenProvider.getCurrentUser().name());
        }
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
                app.initAndRender(friendListComponentProvider.get(),Map.of(
                        "parent", overlayPane,
                        "button", burgerMenuComponent.friendListButton,
                        "userList", users,
                        "friends", friends));
        friendListComponent.prepare();
        friendListComponent.setButtons();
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


    @OnRender(2)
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

    @OnRender(2)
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

    @OnRender(0)
    public void getFriends(){
        if(friendList == null){
            friendList = new ArrayList<>();
        }
        if(tokenProvider.getCurrentUser() != null) {
            disposables.subscribe(friendsService.getFriends(tokenProvider.getCurrentUser()._id()).observeOn(fx_Scheduler).subscribe(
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
    }

    @OnRender(2)
    public void connectFriendToWS(){
        disposables.subscribe(this.webSocketClient.listen("users.*.friends.*.*", Friend.class).observeOn(fx_Scheduler).subscribe(
                evt -> {

                    if (evt.event.contains("created")) {
                        friendList.add(evt.data);
                    }
                    else if (evt.event.contains("updated")) {
                        for (int i = 0; i < friendList.size(); i++) {
                            if (evt.data._id().equals(friendList.get(i)._id())) {
                                friendList.set(i, evt.data);
                            }
                        }
                    }
                    else if (evt.event.contains("deleted")) {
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
        ));
    }

    public boolean isFriend(User user) {
        for(Friend friend: friendList){
            if(user._id().equals(friend.to()) || user._id().equals(friend.from())){
                return true;
            }
        }
        return false;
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
