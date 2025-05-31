package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.controller.menu.MainLobbyController;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.REST.FriendsService;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "MainLobbyPlayersComponent.fxml")
public class MainLobbyPlayersComponent extends HBox {

    public Scheduler fx_Scheduler = FulibFxApp.FX_SCHEDULER;
    @Inject
    public Subscriber subscriber;

    @FXML
    public HBox componentContainer;
    @FXML
    public Button addFriendButton;
    @FXML
    Label onlineStatusLabel;

    @FXML
    Label nameLabel;

    @Inject
    MainLobbyController mainLobbyController;

    @Inject
    FriendsService friendsService;

    @Inject
    TokenProvider tokenProvider;

    @Param("player")
    public User player;
    @Param("friends")
    public ObservableList<Friend> friends;

    private boolean isFriend = false;

    @Inject
    public MainLobbyPlayersComponent() {
    }

    /**
     * sets labels
     */
    @OnRender
    public void render() {
        nameLabel.setText(player.name());
        onlineStatusLabel.setText(player.status());
        addFriendButton.setOnAction(this::handleAddFriendButton);

        isFriend = friends.stream().anyMatch(
                friend -> friend.from().equals(player._id()) || friend.to().equals(player._id())
        );
        friends.addListener((ListChangeListener<Friend>) change -> {
            isFriend = friends.stream().anyMatch(
                    friend -> friend.from().equals(player._id()) || friend.to().equals(player._id())
            );
        });
    }

    /**
     * turns the add friend button visible, when the player is not already a friend
     */
    @OnRender
    public void buttonVisibility() {
        componentContainer.setOnMouseEntered(e -> {
            if (!isFriend) {
                addFriendButton.setDisable(false);
                addFriendButton.setVisible(true);
            } else {
                addFriendButton.setDisable(true);
                addFriendButton.setVisible(false);
            }
        });
        componentContainer.setOnMouseExited(e -> addFriendButton.setVisible(false));
    }

    /**
     * sends a friendrequest to the player
     */
    public void handleAddFriendButton(ActionEvent actionEvent) {
        Disposable disposable = friendsService.sendFriendRequest(
                tokenProvider.getCurrentUser()._id(), player._id())
            .observeOn(fx_Scheduler).subscribe(
                response -> {
                    addFriendButton.setDisable(true);
                    addFriendButton.setVisible(false);
                }, error -> {
                    Dialog.error(error, "friendrequest failed");
                }
            );
        subscriber.subscribe(disposable);
    }

    @org.fulib.fx.annotation.event.OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
