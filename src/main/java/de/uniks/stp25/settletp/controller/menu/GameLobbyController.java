package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.controller.menu.components.ChatUserComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarUtil;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;

import java.util.Map;

import io.reactivex.rxjava3.disposables.Disposable;

import java.util.Objects;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.controlsfx.control.Notifications;
import javafx.util.Duration;

import javax.inject.Inject;
import javax.inject.Provider;

import org.controlsfx.control.Notifications;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Title("Luna Settlers")
@Controller
public class GameLobbyController extends SimpleController {

    public static final AppLogger log = AppLogger.of(GameLobbyController.class);
    private static Image MUTED_ICON;
    private static Image UNMUTED_ICON;

    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;
    @Inject
    public Provider<GameLobbyPlayerListComponent> playerListComponentProvider;
    @Inject
    public Provider<ChatComponent> chatComponentProvider;
    @Inject
    public GameMembersService gameMembersService;
    @Inject
    public GameService gameService;
    @Inject
    public WebSocketBus webSocketBus;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public Subscriber subscriber;

    @FXML
    public ImageView soundIcon;

    @FXML
    private Button toggleSoundButton;
    @FXML
    private Label gameNameLabel;
    @FXML
    private Button burgerMenuButton;
    @FXML
    private VBox playerContainer;
    @FXML
    Button startGameButton;
    @FXML
    Label readyErrorLabel;
    @FXML
    private Button leaveButton;
    @FXML
    private Button readyButton;

    @FXML
    private VBox chatContainer;
    @FXML
    private HBox mainContentHBox;
    @FXML
    private StackPane overlayPane;
    @Param("playerList")
    public ObservableList<Member> playerList = FXCollections.observableArrayList();

    @Param("game")
    public Game game;
    /**
     * Cache that keeps the {@link #game} instance in sync with server-side changes.
     */
    public GameCache gameCache;
    public Member ownMember;

    @Inject
    public GameLobbyController() {
    }

    @OnInit
    public void initServerCommunication() {
        // REST initial load
        // Initial load of members (synchronous on FX thread for immediate rendering)
        // Initial load of members (synchronous on FX thread for immediate rendering)
        // initialize game cache via WebSocketBus-based event stream
        gameCache = new GameCache(game,
                disposables,
                webSocketBus,
                webSocketBus.gameEvents(gameEvent -> gameEvent.event.contains(game._id()))
        );
        disposables.subscribe(
                gameMembersService.getGameMembers(game._id())
                        .subscribe(
                                list -> {
                                    // Add initial members without duplicating existing entries
                                    for (Member m : list) {
                                        if (!playerList.contains(m)) {
                                            playerList.add(m);
                                        }
                                    }
                                    // Initialize ownMember to the current user
                                    this.ownMember = list.stream()
                                            .filter(m -> m.userId().equals(tokenProvider.getCurrentUser()._id()))
                                            .findFirst()
                                            .orElse(null);
                                },
                                throwable -> ErrorHandler.create().handle(throwable)
                        )
        );
        disposables.subscribe(
                this.webSocketBus.memberEvents(
                                memberEvent -> memberEvent.event.contains(this.game._id()))
                        .observeOn(fx_Scheduler)
                        .subscribe(
                                evt -> {
                                    String evtName = evt.event;
                                    Member m = evt.data;
                                    if (evtName.endsWith(".created")) {
                                        // Add new member only if not already present
                                        if (!playerList.contains(m)) {
                                            playerList.add(m);
                                        }
                                    } else if (evtName.endsWith(".updated")) {
                                        for (int i = 0; i < playerList.size(); i++) {
                                            if (playerList.get(i).userId().equals(m.userId())) {
                                                playerList.set(i, m);
                                                break;
                                            }
                                        }
                                    } else if (evtName.endsWith(".deleted")) {
                                        playerList.removeIf(x -> x.userId().equals(m.userId()));
                                        // If the current player was removed (kicked / left), leave lobby
                                        if (m.userId().equals(tokenProvider.getCurrentUser()._id())) {
                                            Label icon = new Label("ℹ️"); // Unicode info symbol
                                            icon.setStyle("-fx-font-size: 18;");
                                            Notifications.create()
                                                    .title("You got kicked")
                                                    .owner(overlayPane.getScene().getWindow())
                                                    .hideAfter(Duration.seconds(5))
                                                    .text("The owner of the game: " + this.game.name()
                                                            + " : kicked you")
                                                    .position(Pos.BOTTOM_RIGHT)
                                                    .graphic(icon)
                                                    .show();
                                            app.show("/login/mainLobby");
                                        }
                                    }
                                },
                                throwable -> {
                                    log.error(
                                            "GameLobby",
                                            "GameLobbyController.manageMemberList: WebSocket error: {}",
                                            throwable);
                                    ErrorHandler.create().handle(throwable);
                                }
                        )
        );
    }

    private void ensureSoundIconsLoaded() {
        if (MUTED_ICON == null) {
            MUTED_ICON = new Image(Objects.requireNonNull(ChatUserComponent.class.getResource(
                    "/de/uniks/stp25/settletp/assets/icons/mute_sound.png")).toExternalForm());
        }
        if (UNMUTED_ICON == null) {
            UNMUTED_ICON = new Image(Objects.requireNonNull(ChatUserComponent.class.getResource(
                    "/de/uniks/stp25/settletp/assets/icons/sound.png")).toExternalForm());
        }
    }


    @OnRender
    public void prepareMuteButton() {
        ensureSoundIconsLoaded();
        this.toggleSoundButton.setOnMouseClicked(this::toggleMute);
        if (tokenProvider.isMuted()) {
            soundIcon.setImage(MUTED_ICON);
        } else {
            soundIcon.setImage(UNMUTED_ICON);
        }
        toggleSoundButton.setStyle("-fx-background-color: transparent;");
    }

    private void toggleMute(MouseEvent mouseEvent) {
        tokenProvider.setMuted(!tokenProvider.isMuted());

        if (tokenProvider.isMuted()) {
            soundIcon.setImage(MUTED_ICON);
        } else {
            soundIcon.setImage(UNMUTED_ICON);
        }
        log.info("Sound toggled: {}", tokenProvider.isMuted() ? "Muted" : "Unmuted");
    }

    @OnRender(1)
    public void renderPlayerInfos() {
        // Guard: ensure ownMember is initialized before proceeding
        if (ownMember == null) {
            // Attempt to initialize ownMember if not yet set
            this.ownMember = playerList.stream()
                    .filter(m -> m.userId().equals(tokenProvider.getCurrentUser()._id()))
                    .findFirst()
                    .orElse(null);
            // Skip rendering until ownMember is available
            if (ownMember == null) {
                return;
            }
        }
        // react to host changes: update host icon, kick and ready button visibility
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String newHostId = newVal.owner();
                // Show ready button only if current user is not host
                boolean isHost = tokenProvider.getCurrentUser()._id()
                        .equals(newHostId);
                readyButton.setVisible(!isHost);
            }
        });
        // Determine host and self for ready behavior
        String hostId = gameCache.get().owner();
        boolean isHostItem = ownMember.userId().equals(hostId);
        boolean isCurrentUser = tokenProvider.getCurrentUser()._id().equals(ownMember.userId());
        // Host is always ready and cannot toggle; only non-host current user may toggle
        readyButton.setVisible(isCurrentUser && !isHostItem);
        boolean readyState = isHostItem || ownMember.ready();
        updateReadyStyle(readyState);
        updateReadyButtonLabel(readyState);
    }

    @OnRender
    public void manageMemberList() {
        // -----------------------------------------
        // Keep the current game instance up-to-date
        // -----------------------------------------
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                this.game = newVal;
                // Update UI (e.g. name label) on FX thread
                gameNameLabel.setText(newVal.name());

                // Ensure that a user who becomes the new host is always ready.
                // If the owner of the game changed to the current user and this user is currently
                // marked as not ready, update the ready status via the REST service.
                String currentUserId = tokenProvider.getCurrentUser()._id();
                if (newVal.owner().equals(currentUserId)) {
                    // find the member representation of the current user
                    playerList.stream()
                            .filter(m -> m.userId().equals(currentUserId))
                            .findFirst()
                            .filter(m -> !m.ready())
                            .ifPresent(m -> disposables.subscribe(
                                    gameMembersService.updateGameMember(
                                                    newVal._id(),
                                                    currentUserId,
                                                    new UpdateMemberDto(true)
                                            )
                                            .subscribe(
                                                    updated -> {/* noop – will be updated via WebSocket event */},
                                                    ErrorHandler.create()::handle
                                            )
                            ));
                }

                updateStartButton();
            } else {
                // Game was deleted – leave lobby gracefully
                app.show("/login/mainLobby");
            }
        });
        gameNameLabel.setText(game.name());

        // Update start button on any change to player list
        playerList.addListener((ListChangeListener<Member>) change -> updateStartButton());
        // Clear before loading (keep any pre-seeded items, but avoid duplicates)
        //playerList.clear();
        // Initial button state
        updateStartButton();

        // render chat box and player list
        renderSubComponents();
    }

    @OnDestroy
    public void onDestroy() {
        // dispose from events
        super.dispose();
    }

    /**
     * Handles the Start Game button click.
     */
    @FXML
    public void handleStartGameButton() {
        // Only host may start
        String currentUser = tokenProvider.getCurrentUser()._id();
        String hostId = gameCache.get().owner();
        boolean isHost = currentUser.equals(hostId);
        // Check if all players ready (treat host as always ready)
        boolean allReady = playerList.stream()
                .allMatch(m -> m.ready() || m.userId().equals(hostId));
        if (isHost) {
            if (!allReady) {
                readyErrorLabel.setText("Cannot start until all players are ready.");
                readyErrorLabel.setVisible(true);
            } else {
                // proceed to in-game view
                app.show("/login/mainLobby/gameLobby/inGame");
            }
        }
    }

    /**
     * Handles the burger menu button click.
     */
    @FXML
    public void handleLeaveButton() {
        JavaFxUtil.disableFor(leaveButton, Duration.seconds(5));
        String currentUser = tokenProvider.getCurrentUser()._id();
        String gameId = gameCache.get()._id();
        boolean isHost = currentUser.equals(gameCache.get().owner());

        if (isHost) {
            if (playerList.size() <= 1) {
                // Host is alone -> delete game
                disposables.subscribe(
                        gameService.deleteGame(gameId)
                                .observeOn(FulibFxApp.FX_SCHEDULER)
                                .subscribe(
                                        g -> app.show("/login/mainLobby"),
                                        ErrorHandler.create()::handle
                                )
                );
            } else {
                // Hand over host role to next member and leave
                String newOwnerId = playerList.stream()
                        .map(Member::userId)
                        .filter(id -> !id.equals(currentUser))
                        .findFirst()
                        .orElse(null);

                if (newOwnerId == null) {
                    // Fallback: should not happen but prevent NPE
                    app.show("/login/mainLobby");
                    return;
                }

                disposables.subscribe(
                        gameService.updateGame(gameId, null, newOwnerId, null)
                                .flatMap(g -> gameMembersService.deleteGameMember(gameId, currentUser))
                                .observeOn(FulibFxApp.FX_SCHEDULER)
                                .subscribe(
                                        x -> app.show("/login/mainLobby"),
                                        ErrorHandler.create()::handle
                                )
                );
            }
        } else {
            // Normal player leaves via members delete
            disposables.subscribe(
                    gameMembersService.deleteGameMember(gameId, currentUser)
                            .observeOn(FulibFxApp.FX_SCHEDULER)
                            .subscribe(
                                    m -> app.show("/login/mainLobby"),
                                    ErrorHandler.create()::handle
                            )
            );
        }
    }


    /**
     * Renders the chat and player list once the UserCache is ready.
     */
    private void renderSubComponents() {
        double spacing = mainContentHBox.getSpacing();
        chatContainer.prefWidthProperty().bind(
                mainContentHBox.widthProperty().subtract(spacing).divide(2)
        );
        playerContainer.prefWidthProperty().bind(
                mainContentHBox.widthProperty().subtract(spacing).divide(2)
        );

        // Add chat component to left side and let it grow to fill
        var chatNode = app.initAndRender(
                chatComponentProvider.get(),
                Map.of("game", game)
        );
        chatContainer.getChildren().add(chatNode);
        javafx.scene.layout.VBox.setVgrow(chatNode, javafx.scene.layout.Priority.ALWAYS);
        // Initialize and insert player list component at top of right side
        // Pass necessary services and parameters to each player item
        var playerListNode = app.initAndRender(
                playerListComponentProvider.get(),
                Map.of(
                        "gameCache", gameCache,
                        "playerList", playerList,
                        "gameMembersService", gameMembersService,
                        "subscriber", disposables,
                        "tokenProvider", tokenProvider,
                        "overlayPane", overlayPane
                )
        );
        playerContainer.getChildren().addFirst(playerListNode);
        javafx.scene.layout.VBox.setVgrow(playerListNode, javafx.scene.layout.Priority.ALWAYS);
        // Subscribe to game start events via WebSocketBus (replace old WebSocketClient usage)
        disposables.subscribe(
                webSocketBus.gameEvents(evt ->
                                evt.event.equals("games." + game._id() + ".started"))
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                evt -> app.show("/login/mainLobby/gameLobby/inGame"),
                                ErrorHandler.create()::handle
                        )
        );
    }

    /**
     * Enables start button only if all players ready.
     */
    void updateStartButton() {
        // Treat host as always ready
        String hostId = gameCache.get().owner();
        boolean allReady = playerList.stream()
                .allMatch(m -> m.ready() || m.userId().equals(hostId));
        boolean isHost = tokenProvider.getCurrentUser()._id().equals(gameCache.get().owner());
        // Host button visible and enabled only if host and everyone ready
        startGameButton.setVisible(isHost);
        if (isHost) {
            // Always enable the button; show red background if not all players ready
            startGameButton.setDisable(false);
            if (allReady) {
                startGameButton.setStyle("-fx-text-fill: green");
            } else {
                startGameButton.setStyle("-fx-text-fill: #E94C4C;");
            }
        }
        // hide error label on any state change
        readyErrorLabel.setVisible(false);
    }

    /**
     * Adds functionality to the top right burger menu button.
     */
    @OnRender(1)
    public void prepareBurgerMenu() {
        BurgerMenuComponent burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent, Map.of(
                "parent", overlayPane,
                "button", burgerMenuButton
        ));
        burgerMenuComponent.prepare();
    }

    /**
     * Toggles ready state when the ready button is clicked.
     */
    @FXML
    public void onReadyClicked() {
        boolean newReady = !ownMember.ready();
        subscriber.subscribe(
                gameMembersService.updateGameMember(
                                gameCache.get()._id(), ownMember.userId(), new UpdateMemberDto(newReady)
                        )
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                m -> {
                                    // Reflect change in shared playerList so models stay in sync
                                    if (playerList != null) {
                                        for (int i = 0; i < playerList.size(); i++) {
                                            if (playerList.get(i).userId().equals(m.userId())) {
                                                playerList.set(i, m);
                                                break;
                                            }
                                        }
                                    }
                                    // Update ownMember reference to reflect new state
                                    this.ownMember = m;
                                },
                                err -> log.error(
                                        "GameLobby",
                                        "Error updating ready state for {}", ownMember.userId(), err
                                )
                        )
        );
        // Optimistically update the UI based on the toggled state
        updateReadyStyle(newReady);
        updateReadyButtonLabel(newReady);
    }

    /**
     * Updates the text color based on ready status.
     */
    void updateReadyStyle(boolean ready) {
        // Update text color immediately
        if (ready) {
            readyButton.setStyle("-fx-text-fill: green;");
        } else {
            readyButton.setStyle("-fx-text-fill: #E94C4C");
        }
    }

    /**
     * Updates the ready button label based on ready status.
     */
    void updateReadyButtonLabel(boolean ready) {
        // Update button label immediately
        readyButton.setText(ready ? "Unready" : "Ready");
    }

}
