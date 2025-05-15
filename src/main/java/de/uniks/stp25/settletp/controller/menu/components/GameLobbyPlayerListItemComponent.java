package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.Constants;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarUtil;
import org.fulib.fx.FulibFxApp;
import javax.inject.Inject;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.fxml.FXML;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "GameLobbyPlayerListItem.fxml")
public class GameLobbyPlayerListItemComponent extends StackPane {

    public static final AppLogger log = AppLogger.of(GameLobbyPlayerListItemComponent.class);

    @FXML
    public StackPane root;
    @FXML
    public ImageView avatarImage;
    @FXML
    public Label playerNameLabel;

    // No longer using shared memberUserMap; fetch user directly

    @Param("item")
    public Member member;

    @Inject
    public UserService userService;

    @Inject
    public GameLobbyPlayerListItemComponent() {

    }

    @OnRender
    public void renderPlayerInfos() {
        log.info("GameLobby", "Render player info for {}", member.userId());

        // Placeholder
        playerNameLabel.setText(member.userId());
        avatarImage.setImage(AvatarUtil.loadAvatar(Constants.DEFAULT_AVATAR_BASE64, 128, 128));
        // Fetch full user info asynchronously and update UI
        userService.getUserById(member.userId())
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(
                u -> {
                    log.debug("GameLobby", "User {} data received", member.userId());
                    playerNameLabel.setText(u.name());
                    if (u.avatar() != null) {
                        avatarImage.setImage(AvatarUtil.loadAvatar(u.avatar(), 128, 128));
                    }
                },
                err -> log.error("GameLobby", "Error loading user {}", member.userId(), err)
            );
    }




}
