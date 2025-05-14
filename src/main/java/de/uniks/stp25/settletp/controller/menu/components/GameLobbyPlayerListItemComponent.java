package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.concurrent.CompletableFuture;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "GameLobbyPlayerListItem.fxml")
public class GameLobbyPlayerListItemComponent extends StackPane {

    @FXML
    public StackPane root;
    @FXML
    public ImageView avatarImage;
    @FXML
    public Label playerNameLabel;

    @Inject
    UserService userService;

    @Inject
    Subscriber subscriber;

    @Param("member")
    public Member member;
    public CompletableFuture<User> userFuture;

    @Inject
    public GameLobbyPlayerListItemComponent() {

    }

    @OnRender
    public void renderPlayerInfos() {
        playerNameLabel.setText("Test Player");
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    public void receiveUser() {
        Disposable dis = userService.getUserById(member.userId())
            .subscribe(this::handleUserReceived, this::handleUserReceivedError);
    }

    private void handleUserReceivedError(Throwable throwable) {
        Dialog.error(throwable, "Error loading user while user is in game lobby");
    }

    private void handleUserReceived(User user) {
        playerNameLabel.setText(user.name());
        if (user.avatar() != null) {
            avatarImage.setImage(null);
        }
    }


}
