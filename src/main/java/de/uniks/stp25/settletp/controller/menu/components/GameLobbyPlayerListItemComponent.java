package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.UserService;
import de.uniks.stp25.settletp.services.UserCache;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarUtil;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.controller.menu.components.ConfirmComponent;

import java.util.Map;

import io.reactivex.rxjava3.disposables.Disposable;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

import javax.inject.Provider;
import javax.inject.Inject;

import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

/**
 * This class represents a component for displaying a player's information in the game lobby. It
 * includes functionality for kicking a player and toggling their ready state.
 */
@Component(view = "GameLobbyPlayerListItemComponent.fxml")
public class GameLobbyPlayerListItemComponent extends StackPane {

    public static final AppLogger log = AppLogger.of(GameLobbyPlayerListItemComponent.class);

    @Inject
    public UserService userService;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public GameMembersService gameMembersService;

    @Inject
    public Provider<ConfirmComponent> confirmComponentProvider;
    @Inject
    public Subscriber subscriber;
    @Inject
    public WebSocketBus webSocketBus;

    @Inject
    public FulibFxApp app;

    public UserCache userCache;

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
    @Param("playerList")
    public ObservableList<Member> playerList;

    @Param("overlayPane")
    public javafx.scene.layout.StackPane overlayPane;


    @Inject
    public GameLobbyPlayerListItemComponent() {

    }

    @OnInit
    public void initUserCache() {
        this.userCache = new UserCache(
                userService,
                subscriber,
                webSocketBus.userEvents(userEvent -> true));
    }

    @OnRender
    public void renderPlayerInfos() {
        log.info("GameLobby", "Render player info for {}", member.userId());

        // initial visibility according to current host
        updateHostViews(gameCache.get().owner());

        // react to host changes: update host icon, kick and ready button visibility
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String newHostId = newVal.owner();
                // update host crown and kick button
                updateHostViews(newHostId);
                // update ready button: only visible for current user when not host
                boolean isHostItem2 = member.userId().equals(newHostId);
                boolean isCurrentUser2 = tokenProvider.getCurrentUser()._id()
                        .equals(member.userId());
                readyButton.setVisible(isCurrentUser2 && !isHostItem2);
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

        // Load user info and update avatar and name, react to changes
        if (userCache != null) {
            // initial display if cache already initialized
            if (userCache.initializedProperty().get()) {
                userCache.users.stream()
                        .filter(u -> u._id().equals(member.userId()))
                        .findFirst().ifPresent(u0 -> updateAvatarAndName(u0.name(), u0.avatar()));
            }
            // update when cache initialization completes
            userCache.initializedProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal) {
                    userCache.users.stream()
                            .filter(u -> u._id().equals(member.userId()))
                            .findFirst().ifPresent(u1 -> updateAvatarAndName(u1.name(), u1.avatar()));
                }
            });
            // update when specific user in cache changes
            userCache.users.addListener((ListChangeListener<User>) change -> {
                while (change.next()) {
                    if (change.wasAdded() || change.wasReplaced() || change.wasUpdated()) {
                        for (User u2 : change.getAddedSubList()) {
                            if (u2._id().equals(member.userId())) {
                                updateAvatarAndName(u2.name(), u2.avatar());
                            }
                        }
                    }
                }
            });
        } else {
            // fallback: load user via REST once
            Disposable dis = userService.getUserById(member.userId())
                    .observeOn(FulibFxApp.FX_SCHEDULER)
                    .subscribe(
                            u -> {
                                playerNameLabel.setText(u.name());
                                if (u.avatar() != null) {
                                    avatarImage.setImage(AvatarUtil.loadAvatar(u.avatar(), 128, 128));
                                }
                            },
                            err -> log.error(
                                    "GameLobby",
                                    "Error loading user {}", member.userId(), err
                            )
                    );
            subscriber.subscribe(dis);
        }
    }

    /**
     * Kick this member from the game (host only).
     */
    @FXML
    public void handleKickButton() {
        // Build and show confirmation dialog
        Runnable kickAction = () -> subscriber.subscribe(
                gameMembersService.deleteGameMember(gameCache.get()._id(), member.userId())
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                m -> log.info("GameLobby", "Kicked user {}", member.userId()),
                                err -> {
                                    log.error("GameLobby", "Error kicking user {} {}", member.userId(), err);
                                    Dialog.showErrorAlert(
                                            "Server not reachable",
                                            "Unable to kick player due to server error. Please try again.");
                                }
                        )
        );

        Map<String, Object> params = Map.of(
                "parent", overlayPane,
                "message", "Are you sure you want to kick this player?",
                "confirmText", "Kick",
                "cancelText", "Cancel",
                "onConfirm", (Runnable) kickAction,
                "onCancel", (Runnable) () -> {
                }
        );

        app.initAndRender(confirmComponentProvider.get(), params);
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
                                    // update local member state and shared playerList
                                    this.member = m;
                                    // Reflect change in shared playerList so models stay in sync
                                    if (playerList != null) {
                                        for (int i = 0; i < playerList.size(); i++) {
                                            if (playerList.get(i).userId().equals(m.userId())) {
                                                playerList.set(i, m);
                                                break;
                                            }
                                        }
                                    }
                                    // update UI style and button label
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
    void updateReadyStyle(boolean ready) {
        // Update text color immediately
        if (ready) {
            playerNameLabel.setStyle("-fx-text-fill: green;");
        } else {
            playerNameLabel.setStyle("-fx-text-fill: #E94C4C");
        }
    }

    void updateAvatarAndName(String name, String avatar) {
        playerNameLabel.setText(name);
        avatarImage.setImage(AvatarUtil.loadAvatar(avatar, 128, 128));
    }

    /**
     * Updates the ready button label based on ready status.
     */
    void updateReadyButtonLabel(boolean ready) {
        // Update button label immediately
        readyButton.setText(ready ? "Unready" : "Ready");
    }

    /**
     * Updates host crown visibility and kick button depending on the current host.
     */
    void updateHostViews(String currentHostId) {
        boolean isHostItem = member.userId().equals(currentHostId);
        boolean currentIsHost = tokenProvider.getCurrentUser()._id().equals(currentHostId);
        // Update host icon and kick button visibility immediately
        hostIcon.setVisible(isHostItem);
        // Host cannot kick self, only others
        kickButton.setVisible(!isHostItem && currentIsHost);
    }

    /**
     * Dispose WebSocket subscriptions when this component is destroyed.
     */
    @OnDestroy
    public void onDestroy() {
        subscriber.dispose();
    }
}
