package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.UserCache;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarUtil;
import de.uniks.stp25.settletp.util.ControllerUtil;
import de.uniks.stp25.settletp.util.Dialog;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.ReusableItemComponent;
import org.fulib.fx.controller.Subscriber;
import org.jetbrains.annotations.NotNull;

/**
 * This class represents a component for displaying a player's information in the game lobby. It
 * includes functionality for kicking a player and toggling their ready state.
 */
@Component(view = "GameLobbyPlayerListItemComponent.fxml")
public class GameLobbyPlayerListItemComponent extends StackPane implements
    ReusableItemComponent<Member> {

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
    private ImageView playerItemBackdrop;
    @FXML
    private ImageView avatarImage;
    @FXML
    private Label playerNameLabel;
    @FXML
    private ImageView hostIcon;
    @FXML
    private Button kickButton;


    @Param("item")
    public Member member;
    @Param("gameCache")
    public GameCache gameCache;
    @Param("playerList")
    public ObservableList<Member> playerList;

    @Param("overlayPane")
    public javafx.scene.layout.StackPane overlayPane;

    private String color;
    private Image backgroundImage;

    @Inject
    public GameLobbyPlayerListItemComponent() {

    }

    @OnInit
    public void initUserCache() {
        this.userCache = new UserCache(
            userService,
            subscriber,
            webSocketBus.userEvents(userEvent -> true));

        // subscribe to color changes
        // resolve game member color
        subscriber.subscribe(
            gameMembersService.getGameMemberById(this.member.gameId(), this.member.userId())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(member -> {
                    this.color = member.color();
                    this.updateBackgroundColor();
                }));

        // subscribe to all member changes
        subscriber.subscribe(
            webSocketBus.memberEvents(ev -> ev.event().contains(this.member.gameId()))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(ev -> {
                    Member changed = ev.data();
                    // check if this is the member of this message
                    if (changed.userId().equals(this.member.userId())) {
                        this.color = changed.color();
                        this.updateBackgroundColor();
                    }
                })
        );
    }

    @OnRender(1)
    public void renderPlayerInfos() {
        log.info("GameLobby", "Render player info for {}", member.userId());

        // Hide component until all data (esp. avatar image) is fully available to avoid flicker
        this.setVisible(false);

        // get default image
        this.backgroundImage = this.playerItemBackdrop.getImage();

        // initial visibility according to current host
        updateHostViews(gameCache.get().owner());

        // react to host changes: update host icon, kick and ready button visibility
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String newHostId = newVal.owner();
                // update host crown and kick button
                updateHostViews(newHostId);
            }
        });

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
                            javafx.scene.image.Image img = AvatarUtil.loadAvatar(u.avatar(), 128,
                                128);
                            avatarImage.setImage(img);
                            ensureVisibleWhenLoaded(img);
                        }
                    },
                    err -> log.error(
                        "GameLobby",
                        "Error loading user {}", member.userId(), err
                    )
                );
            subscriber.subscribe(dis);
        }
        // Update ready style based on the current member state
        updateReadyLabelStyle(member.ready());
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
            "onConfirm", kickAction,
            "onCancel", (Runnable) () -> {
            }
        );

        app.initAndRender(confirmComponentProvider.get(), params);
    }

    void updateAvatarAndName(String name, String avatar) {
        playerNameLabel.setText(name);

        // Load avatar (maybe cached or remote)
        Image img = AvatarUtil.loadAvatar(avatar, 128, 128);
        avatarImage.setImage(img);

        // Ensure the whole component becomes visible only once the image is fully loaded to
        // prevent showing an empty placeholder or flicker.
        ensureVisibleWhenLoaded(img);
    }

    private void updateBackgroundColor() {
        if (this.color != null && !this.color.equals("null")) {
            // set background color
            this.playerItemBackdrop.setImage(ControllerUtil.tintImage(this.backgroundImage,
                Color.web(this.color)));
        } else {
            // set to default
            this.playerItemBackdrop.setImage(ControllerUtil.tintImage(this.backgroundImage,
                Color.web("#334db3"))); // set to default hue
        }
    }

    /**
     * Makes this component visible only after the given image is completely loaded.
     */
    private void ensureVisibleWhenLoaded(javafx.scene.image.Image img) {
        // Hide while (re-)loading if not already finished
        if (img.getProgress() < 1.0 && !img.isError()) {
            this.setVisible(false);
            img.progressProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal.doubleValue() >= 1.0 || img.isError()) {
                    this.setVisible(true);
                }
            });
        } else {
            this.setVisible(true);
        }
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
     * Toggles the playerNameLabel style class based on ready state.
     */
    private void updateReadyLabelStyle(boolean ready) {
        // Remove existing ready/unready classes
        playerNameLabel.getStyleClass().removeAll(
            "game-lobby-player-label-ready",
            "game-lobby-player-label-unready"
        );
        // Add the appropriate class
        playerNameLabel.getStyleClass().add(
            ready ? "game-lobby-player-label-ready" : "game-lobby-player-label-unready"
        );
    }

    /**
     * Dispose WebSocket subscriptions when this component is destroyed.
     */
    @OnDestroy
    public void onDestroy() {
        subscriber.dispose();
    }

    // ---------------------------------------------------------------------
    // ReusableItemComponent Implementation
    // ---------------------------------------------------------------------

    /**
     * Called by fulibFx when this UI instance should display another Member. We refresh the UI
     * based on the new data instead of creating a brand-new component – avoiding flicker and extra
     * allocations.
     */
    @Override
    public void setItem(@NotNull Member item) {
        // If the same item -> nothing to do
        if (item == this.member || this.member != null && item.userId()
            .equals(this.member.userId()) && item.ready() == this.member.ready()) {
            return;
        }

        // Update reference and refresh visuals
        this.member = item;

        // Ready/Kick/Host visuals depend on member + gameCache state
        if (gameCache != null && gameCache.get() != null) {
            updateHostViews(gameCache.get().owner());
        }

        // Refresh avatar and name via cache / REST
        if (userCache != null && userCache.initializedProperty().get()) {
            userCache.users.stream()
                .filter(u -> u._id().equals(item.userId()))
                .findFirst()
                .ifPresent(u -> updateAvatarAndName(u.name(), u.avatar()));
        }
        updateReadyLabelStyle(item.ready());
    }
}
