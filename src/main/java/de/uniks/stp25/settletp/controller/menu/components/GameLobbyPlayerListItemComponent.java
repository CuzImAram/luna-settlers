package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.Constants;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.services.UserCache;
import de.uniks.stp25.settletp.util.AvatarUtil;
import java.util.ArrayList;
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

    @Param("userCache")
    UserCache userCache;

    @Param("item")
    public Member member;
    public User user;

    @Inject
    public GameLobbyPlayerListItemComponent() {

    }

    @OnRender
    public void renderPlayerInfos() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        this.user = userCache.users
            .stream()
            .filter(user -> user._id().equals(member.userId()))
            .findAny()
            .orElse(new User("1", "Loading...", "offline", new ArrayList<>(), "", "", null));

        playerNameLabel.setText(user.name());
        if (user.avatar() != null) {
            CompletableFuture.runAsync(() -> {
                avatarImage.setImage(AvatarUtil.loadAvatar(user.avatar(), 128, 128));
            });
        } else {
            avatarImage.setImage(
                AvatarUtil.loadAvatar(Constants.DEFAULT_AVATAR_BASE64, 128, 128));
        }
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    private void handleUserReceived(User user) {
        playerNameLabel.setText(user.name());
        if (user.avatar() != null) {
            avatarImage.setImage(null);
        }
    }


}
