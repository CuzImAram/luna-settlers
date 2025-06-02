package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.controller.menu.components.ChatUserComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.dto.UpdateMemberDto;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import de.uniks.stp25.settletp.services.rest.GameService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.JavaFxUtil;
import java.util.Map;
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
     * Cache, der das {@link #game}-Objekt mit Server-Änderungen synchron hält.
     */
    public GameCache gameCache;
    public Member ownMember;

    @Inject
    public GameLobbyController() {
    }

    @OnInit
    public void initServerCommunication() {
        // REST: Initiale Mitglieder-Liste laden
        gameCache = new GameCache(
            game,
            disposables,
            webSocketBus,
            webSocketBus.gameEvents(gameEvent -> gameEvent.event().contains(game._id()))
        );
        disposables.subscribe(
            gameMembersService.getGameMembers(game._id())
                .subscribe(
                    list -> {
                        // Anfangszustand: alle Mitglieder hinzufügen
                        for (Member m : list) {
                            if (!playerList.contains(m)) {
                                playerList.add(m);
                            }
                        }
                        // Eigene Member-Instanz setzen
                        this.ownMember = list.stream()
                            .filter(m -> m.userId().equals(tokenProvider.getCurrentUser()._id()))
                            .findFirst()
                            .orElse(null);
                    },
                    throwable -> ErrorHandler.create().handle(throwable)
                )
        );
        // WebSocket-Event-Stream für Member-Events abonnieren
        disposables.subscribe(
            this.webSocketBus.memberEvents(
                    memberEvent -> memberEvent.event().contains(this.game._id()))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    evt -> {
                        String evtName = evt.event();
                        Member m = evt.data();
                        if (evtName.endsWith(".created")) {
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
                            if (m.userId().equals(tokenProvider.getCurrentUser()._id())) {
                                Label icon = new Label("ℹ️");
                                icon.setStyle("-fx-font-size: 18;");
                                Notifications.create()
                                    .title("You got kicked")
                                    .owner(overlayPane.getScene().getWindow())
                                    .hideAfter(Duration.seconds(5))
                                    .text("The owner of the game: " + this.game.name()
                                        + " kicked you")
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
                            throwable
                        );
                        ErrorHandler.create().handle(throwable);
                    }
                )
        );
        // Wenn sich in playerList etwas ändert, die Buttons ggf. neu rendern
        playerList.addListener((ListChangeListener<Member>) change -> {
            while (change.next()) {
                if (change.wasAdded() || change.wasUpdated()) {
                    renderPlayerInfos();
                }
            }
        });
    }

    private void ensureSoundIconsLoaded() {
        if (MUTED_ICON == null) {
            MUTED_ICON = new Image(Objects.requireNonNull(
                ChatUserComponent.class.getResource(
                    "/de/uniks/stp25/settletp/assets/icons/mute_sound.png"
                )
            ).toExternalForm());
        }
        if (UNMUTED_ICON == null) {
            UNMUTED_ICON = new Image(Objects.requireNonNull(
                ChatUserComponent.class.getResource(
                    "/de/uniks/stp25/settletp/assets/icons/sound.png"
                )
            ).toExternalForm());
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
        // Solange ownMember noch null ist, abbrechen
        if (ownMember == null) {
            this.ownMember = playerList.stream()
                .filter(m -> m.userId().equals(tokenProvider.getCurrentUser()._id()))
                .findFirst()
                .orElse(null);
            if (ownMember == null) {
                return;
            }
        }
        // Listener auf gameCache.item, um auf Host-Änderungen zu reagieren
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String newHostId = newVal.owner();
                boolean isHost = tokenProvider.getCurrentUser()._id().equals(newHostId);
                readyButton.setVisible(!isHost);
            }
        });
        // Initial-Zustand des Ready-Buttons
        String hostId = gameCache.get().owner();
        boolean isHostItem = ownMember.userId().equals(hostId);
        boolean isCurrentUser = tokenProvider.getCurrentUser()._id().equals(ownMember.userId());
        readyButton.setVisible(isCurrentUser && !isHostItem);
        boolean readyState = isHostItem || ownMember.ready();
        updateReadyStyle(readyState);
        updateReadyButtonLabel(readyState);
    }

    @OnRender
    public void manageMemberList() {
        // Listener, damit game immer aktuell bleibt
        gameCache.item.addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                this.game = newVal;
                gameNameLabel.setText(newVal.name());
                // Falls aktueller User neu zum Host wird, sicherstellen, dass er „ready“ ist
                String currentUserId = tokenProvider.getCurrentUser()._id();
                if (newVal.owner().equals(currentUserId)) {
                    playerList.stream()
                        .filter(m -> m.userId().equals(currentUserId))
                        .findFirst()
                        .filter(m -> !m.ready())
                        .ifPresent(m -> disposables.subscribe(
                            gameMembersService.updateGameMember(
                                    newVal._id(),
                                    currentUserId,
                                    new UpdateMemberDto(true, null)
                                )
                                .subscribe(
                                    updated -> { /* noop – wird per WebSocket aktualisiert */ },
                                    ErrorHandler.create()::handle
                                )
                        ));
                }
                updateStartButton();
            } else {
                // Spiel wurde gelöscht -> zurück zur Lobby
                app.show("/login/mainLobby");
            }
        });

        gameNameLabel.setText(game.name());
        playerList.addListener((ListChangeListener<Member>) change -> updateStartButton());
        updateStartButton();
        renderSubComponents();
    }

    /**
     * Start-Button klicken.
     */
    @FXML
    public void handleStartGameButton() {
        String currentUser = tokenProvider.getCurrentUser()._id();
        String hostId = gameCache.get().owner();
        boolean isHost = currentUser.equals(hostId);
        boolean allReady = playerList.stream()
            .allMatch(m -> m.ready() || m.userId().equals(hostId));

        if (isHost) {
            if (!allReady) {
                readyErrorLabel.setText("Cannot start until all players are ready.");
                readyErrorLabel.setVisible(true);
            } else {
                gameService.updateStartingFlag(game._id(), true)
                    .blockingSubscribe();
                app.show("/login/mainLobby/gameLobby/inGame",
                    Map.of("game", gameCache.get()));
            }
        }
    }

    /**
     * Leave-Button klicken.
     */
    @FXML
    public void handleLeaveButton() {
        JavaFxUtil.disableFor(leaveButton, Duration.seconds(5));

        String currentUser = tokenProvider.getCurrentUser()._id();
        String gameId = gameCache.get()._id();
        boolean isHost = currentUser.equals(gameCache.get().owner());

        if (isHost) {
            if (playerList.size() <= 1) {
                // Host ist allein -> Spiel löschen
                disposables.subscribe(
                    gameService.deleteGame(gameId)
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                            g -> app.show("/login/mainLobby"),
                            ErrorHandler.create()::handle
                        )
                );
            } else {
                // Host gibt Rechte an nächstes Mitglied ab und verlässt das Spiel
                String newOwnerId = playerList.stream()
                    .map(Member::userId)
                    .filter(id -> !id.equals(currentUser))
                    .findFirst()
                    .orElse(null);

                if (newOwnerId == null) {
                    // Sollte nie passieren, aber absichern
                    app.show("/login/mainLobby");
                    return;
                }

                disposables.subscribe(
                    gameService.updateGame(gameId, null, newOwnerId, null, null)
                        .flatMap(g -> gameMembersService.deleteGameMember(gameId, currentUser))
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                            x -> app.show("/login/mainLobby"),
                            ErrorHandler.create()::handle
                        )
                );
            }
        } else {
            // Normaler Spieler verlässt das Spiel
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
     * Rendert Chat und Spieler-Liste.
     */
    private void renderSubComponents() {
        double spacing = mainContentHBox.getSpacing();
        chatContainer.prefWidthProperty().bind(
            mainContentHBox.widthProperty().subtract(spacing).divide(2)
        );
        playerContainer.prefWidthProperty().bind(
            mainContentHBox.widthProperty().subtract(spacing).divide(2)
        );

        // Chat-Komponente links hinzufügen
        var chatNode = app.initAndRender(
            chatComponentProvider.get(),
            Map.of("game", game)
        );
        chatContainer.getChildren().add(chatNode);
        VBox.setVgrow(chatNode, javafx.scene.layout.Priority.ALWAYS);

        // Spieler-Liste rechts hinzufügen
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
        VBox.setVgrow(playerListNode, javafx.scene.layout.Priority.ALWAYS);

        // WebSocket: auf Spiel-Start hören
        disposables.subscribe(
            webSocketBus.gameEvents(evt ->
                    evt.event().equals("games." + game._id() + ".started"))
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    evt -> app.show("/login/mainLobby/gameLobby/inGame"),
                    ErrorHandler.create()::handle
                )
        );
    }

    /**
     * Start-Button nur dann aktivieren, wenn alle bereit sind.
     */
    void updateStartButton() {
        String hostId = gameCache.get().owner();
        boolean allReady = playerList.stream()
            .allMatch(m -> m.ready() || m.userId().equals(hostId));
        boolean isHost = tokenProvider.getCurrentUser()._id().equals(hostId);

        startGameButton.setVisible(isHost);
        if (isHost) {
            startGameButton.setDisable(false);
            if (allReady) {
                startGameButton.setStyle("-fx-text-fill: green");
            } else {
                startGameButton.setStyle("-fx-text-fill: #E94C4C;");
            }
        }
        readyErrorLabel.setVisible(false);
    }

    /**
     * Burger-Menü vorbereiten.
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
     * Fertig-Button („Ready“) klicken.
     */
    @FXML
    public void onReadyClicked() {
        boolean newReady = !ownMember.ready();
        subscriber.subscribe(
            gameMembersService.updateGameMember(
                    gameCache.get()._id(),
                    ownMember.userId(),
                    new UpdateMemberDto(newReady, null)
                )
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    m -> {
                        if (playerList != null) {
                            for (int i = 0; i < playerList.size(); i++) {
                                if (playerList.get(i).userId().equals(m.userId())) {
                                    playerList.set(i, m);
                                    break;
                                }
                            }
                        }
                        this.ownMember = m;
                    },
                    err -> log.error(
                        "GameLobby",
                        "Error updating ready state for {}",
                        ownMember.userId(),
                        err
                    )
                )
        );
        // Optimistische UI-Aktualisierung
        updateReadyStyle(newReady);
        updateReadyButtonLabel(newReady);
    }

    /**
     * Textfarbe des Ready-Buttons je nach Status setzen.
     */
    void updateReadyStyle(boolean ready) {
        if (ready) {
            readyButton.setStyle("-fx-text-fill: green;");
        } else {
            readyButton.setStyle("-fx-text-fill: #E94C4C");
        }
    }

    /**
     * Label des Ready-Buttons je nach Status setzen.
     */
    void updateReadyButtonLabel(boolean ready) {
        readyButton.setText(ready ? "Unready" : "Ready");
    }

    @OnDestroy
    public void destroy() {
        // Hier könnten z.B. noch Disposables aufgeräumt werden
    }
}