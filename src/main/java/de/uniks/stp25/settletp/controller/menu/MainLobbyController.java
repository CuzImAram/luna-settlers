package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Message;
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

import java.util.*;

@Title("SettleTP - Main Lobby")
@Controller
public class MainLobbyController extends SimpleController {

    public StackPane overlayPane;
    public Label welcomeLabel;
    public Button toggleSoundButton;
    public VBox playersContainer;
    public VBox gamesContainer;
    public Button createGameButton;
    public Button logoutButton;
    public Button burgerMenuButton;

    @Inject
    @SubComponent
    public BurgerMenuComponent burgerMenuComponent;

    @Inject
    Provider<FriendListComponent> friendListComponentProvider;

    @Inject
    WebSocketClient webSocketClient;

    @Inject
    FulibFxApp app;

    @Inject
    FxFor fxFor;
    @Inject
    TokenProvider tokenProvider;

    @Inject
    Subscriber subscriber;

    @Inject
    UserService userService;

    @Inject
    FriendsService friendsService;

    @Inject
    GroupsService groupsService;

    ObservableList<User> users = FXCollections.observableArrayList();
    ObservableList<Friend> friends = FXCollections.observableArrayList();

    @Inject
    public MainLobbyController() {
    }

    @OnInit
    public void initController() {
        super.init();
    }

    @OnRender
    public void render() {
        disposables.add(this.userService.getUsers().observeOn(fx_Scheduler).subscribe(
                usersRes -> {
                    users.addAll(usersRes);
                },
                error -> {
                    System.out.println("Error fetching users: " + error.getMessage());
                }
        ));
        disposables.add(this.friendsService.getFriends(tokenProvider.getCurrentUser()
                        ._id()).observeOn(fx_Scheduler)
                .subscribe(
                        friendsRes -> {
                            friends.addAll(friendsRes.stream().filter(Objects::nonNull).toList());
                        },
                        error -> {
                            System.out.println("Error fetching friends: " + error.getMessage());
                        }
                ));

        disposables.add(
                this.friendsService.getFriends(tokenProvider.getCurrentUser()._id())
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                friendsRes -> {
                                    friends.addAll(friendsRes.stream().filter(Objects::nonNull).toList());
                                },
                                error -> {
                                    System.out.println("Error fetching friends: " + error.getMessage());
                                }
                        )
        );

        disposables.add(this.webSocketClient.listen("users.*.*", User.class)
                .observeOn(fx_Scheduler)
                .subscribe(
                        user -> {
                            if (user == null || user.data == null) return;
                            if(user.event.contains("created")){
                                boolean exists = users.stream().anyMatch(u -> u._id().equals(user.data._id()));
                                if (!exists) {
                                    users.add(user.data);
                                }
                            }
                            if(user.event.contains("updated")){
                                for (int i = 0; i < users.size(); i++) {
                                    if (users.get(i)._id().equals(user.data._id())) {
                                        users.set(i, user.data);
                                        break;
                                    }
                                }
                            }
                            if(user.event.contains("deleted")){
                                users.removeIf(u -> u._id().equals(user.data._id()));
                            }
                        },
                        error -> {
                            error.printStackTrace(); // <-- This avoids OnErrorNotImplementedException
                        }
                ));

    }

    @OnRender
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

    @FXML
    public void createGameButtonClicked() {
        app.show("/login/mainLobby/gameLobby");
    }

    @OnDestroy
    public void destroyController() {
        super.dispose();
    }
}
