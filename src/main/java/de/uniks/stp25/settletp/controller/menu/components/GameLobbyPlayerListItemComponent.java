package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.Constants;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarUtil;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.application.Platform;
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

/**
 * This class represents a component for displaying a player's information in the game lobby. It
 * includes functionality for kicking a player and toggling their ready state.
 */
@Component(view = "GameLobbyPlayerListItem.fxml")
public class GameLobbyPlayerListItemComponent extends StackPane {

    public static final AppLogger log = AppLogger.of(GameLobbyPlayerListItemComponent.class);

    @Inject
    public UserService userService;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public WebSocketClient webSocketClient;
    @Inject
    public GameMembersService gameMembersService;
    @Inject
    public Subscriber subscriber;

    @FXML
    private ImageView avatarImage;
    @FXML
    private Label playerNameLabel;
    @FXML
    private ImageView hostIcon;
    @FXML
    private Button kickButton;
    @FXML
    private Button readyButton;

    @Param("item")
    public Member member;
    @Param("gameCache")
    public GameCache gameCache;


    @Inject
    public GameLobbyPlayerListItemComponent() {

    }

    @OnRender
    public void renderPlayerInfos() {
        log.info("GameLobby", "Render player info for {}", member.userId());

        // initial visibility according to current host
        updateHostViews(gameCache.get().owner());

        // react to host changes
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                updateHostViews(newVal.owner());
            }
        });
        // Determine host and self for ready behavior
        String hostId = gameCache.get().owner();
        boolean isHostItem = member.userId().equals(hostId);
        boolean isCurrentUser = tokenProvider.getCurrentUser()._id().equals(member.userId());
        // Host is always ready and cannot toggle; only non-host current user may toggle
        readyButton.setVisible(isCurrentUser && !isHostItem);
        boolean readyState = isHostItem || member.ready();
        updateReadyStyle(readyState);
        updateReadyButtonLabel(readyState);
        // Placeholder details
        playerNameLabel.setText(member.userId());
        avatarImage.setImage(
            AvatarUtil.loadAvatar(Constants.DEFAULT_AVATAR_BASE64, 128, 128)
        );
        // Fetch full user info asynchronously and update UI
        Disposable dis = userService.getUserById(member.userId())
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(
                u -> {
                    log.debug("GameLobby", "User {} data received", member.userId());
                    playerNameLabel.setText(u.name());
                    if (u.avatar() != null) {
                        avatarImage.setImage(
                            AvatarUtil.loadAvatar(u.avatar(), 128, 128)
                        );
                    }
                },
                err ->
                    log.error(
                        "GameLobby",
                        "Error loading user {}", member.userId(), err)
            );
        subscriber.subscribe(dis);
        // Listen for ready-state updates via WebSocket
        subscriber.subscribe(
            webSocketClient.listen(
                    "games." + gameCache.get()._id() + ".members.*.*", Member.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(evt -> {
                    Member m = evt.data;
                    if (m.userId().equals(member.userId()) && evt.event.endsWith(".updated")) {
                        // Recompute host status and ready state
                        boolean hostItemWs = m.userId().equals(gameCache.get().owner());
                        boolean readyWs = hostItemWs || m.ready();
                        updateReadyStyle(readyWs);
                        updateReadyButtonLabel(readyWs);
                    }
                }, err -> log.error(
                    "GameLobby",
                    "Error on member WS updates", err))
        );
    }

    /**
     * Kick this member from the game (host only).
     */
    @FXML
    public void handleKickButton() {
        subscriber.subscribe(
            gameMembersService.deleteGameMember(gameCache.get()._id(), member.userId())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    m -> log.info("GameLobby",
                        "Kicked user {}", member.userId()),
                    err -> {
                        log.error("GameLobby",
                            "Error kicking user {} {}", member.userId(), err);
                        Dialog.showErrorAlert(
                            "Server not reachable",
                            "Unable to kick player due to server error. "
                                + "Please try again.");
                    }
                )
        );
    }

    /**
     * Toggles ready state when the ready button is clicked.
     */
    @FXML
    public void onReadyClicked() {
        boolean newReady = !member.ready();
        subscriber.subscribe(
            gameMembersService.updateGameMember(
                    gameCache.get()._id(), member.userId(), new UpdateMemberDto(newReady)
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    m -> {
                        // update local member state for later toggles
                        this.member = m;
                        updateReadyStyle(m.ready());
                        updateReadyButtonLabel(m.ready());
                    },
                    err -> log.error(
                        "GameLobby",
                        "Error updating ready state for {}", member.userId(), err
                    )
                )
        );
    }

    /**
     * Updates the text color based on ready status.
     */
    private void updateReadyStyle(boolean ready) {
        Platform.runLater(() -> {
            if (ready) {
                playerNameLabel.setStyle("-fx-text-fill: green;");
            } else {
                playerNameLabel.setStyle("-fx-text-fill: red;");
            }
        });
    }

    /**
     * Updates the ready button label based on ready status.
     */
    private void updateReadyButtonLabel(boolean ready) {
        Platform.runLater(() -> readyButton.setText(ready ? "Unready" : "Ready"));
    }

    /**
     * Updates host crown visibility and kick button depending on the current host.
     */
    private void updateHostViews(String currentHostId) {
        boolean isHostItem = member.userId().equals(currentHostId);
        boolean currentIsHost = tokenProvider.getCurrentUser()._id().equals(currentHostId);
        Platform.runLater(() -> {
            hostIcon.setVisible(isHostItem);
            // Host cannot kick himself, only others
            kickButton.setVisible(!isHostItem && currentIsHost);
        });
    }


}
