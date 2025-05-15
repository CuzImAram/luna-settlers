package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.Constants;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "GameLobbyPlayerListItem.fxml")
public class GameLobbyPlayerListItemComponent extends StackPane {

    public static final AppLogger log = AppLogger.of(GameLobbyPlayerListItemComponent.class);

    @FXML
    public ImageView avatarImage;
    @FXML
    public Label playerNameLabel;
    @FXML
    public ImageView hostIcon;
    @FXML
    public Button kickButton;

    // No longer using shared memberUserMap; fetch user directly

    @Param("item")
    public Member member;
    @Param("game")
    public Game game;
    @Inject
    public GameMembersService gameMembersService;
    @Inject
    public Subscriber subscriber;
    @Inject
    public TokenProvider tokenProvider;

    @Inject
    public UserService userService;

    @Inject
    public GameLobbyPlayerListItemComponent() {

    }

    /**
     * Kick this member from the game (host only).
     */
    @FXML
    public void onKickClicked() {
        subscriber.subscribe(
            gameMembersService.deleteGameMember(game._id(), member.userId())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    m -> log.info("GameLobby", "Kicked user {}", member.userId()),
                    err -> log.error("GameLobby", "Error kicking user {}", member.userId(), err)
                )
        );
    }

    @OnRender
    public void renderPlayerInfos() {
        log.info("GameLobby", "Render player info for {}", member.userId());

        // Determine host and show Kick/Host icon
        boolean isHostItem = member.userId().equals(game.owner());
        boolean currentIsHost = tokenProvider.getCurrentUser()._id().equals(game.owner());
        hostIcon.setVisible(isHostItem);
        kickButton.setVisible(!isHostItem && currentIsHost);
        // Placeholder before loading details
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
