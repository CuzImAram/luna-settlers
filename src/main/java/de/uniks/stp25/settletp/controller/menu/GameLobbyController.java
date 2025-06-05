package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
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
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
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
  private CheckBox toggleSoundButton;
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

  @OnRender
  public void render() {
    toggleSoundButton.setOnAction(this::handleSoundButton);
    app.stage().setMaximized(true);
  }
  @OnInit
  public void initServerCommunication() {
    // REST an initial load
    //  of members (synchronous on FX thread for immediate rendering)
    // Initial load of members (synchronous on FX thread for immediate rendering)
    // initialize game cache via WebSocketBus-based event stream
    gameCache = new GameCache(game,
        disposables,
        webSocketBus,
        webSocketBus.gameEvents(gameEvent -> gameEvent.event().contains(game._id()))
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

  private void handleSoundButton(ActionEvent event) {
    tokenProvider.setMuted(!tokenProvider.isMuted());
    log.info("Sound toggled: {}", tokenProvider.isMuted() ? "Muted" : "Unmuted");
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