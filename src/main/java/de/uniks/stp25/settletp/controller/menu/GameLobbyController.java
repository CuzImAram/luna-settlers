package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.REST.GameService;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.ErrorHandler;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.SubComponent;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Title("SettleTP - Game Lobby")
@Controller
public class GameLobbyController extends SimpleController {

    public static final AppLogger log = AppLogger.of(GameLobbyController.class);

//    @Inject
//    @SubComponent
//    public BurgerMenuComponent burgerMenuComponent;
    @Inject
    public Provider<GameLobbyPlayerListComponent> playerListComponentProvider;
    @Inject
    public Provider<ChatComponent> chatComponentProvider;
    @Inject
    public Subscriber subscriber;
    @Inject
    public GameMembersService gameMembersService;
    @Inject
    public GameService gameService;
    @Inject
    public WebSocketClient webSocketClient;
    @Inject
    public TokenProvider tokenProvider;

    @FXML
    private Button toggleSoundButton;
    @FXML
    private Label gameNameLabel;
    @FXML
    private Button burgerMenuButton;
    @FXML
    private VBox playerContainer;
    @FXML
    private Button startGameButton;
    @FXML
    private Label readyErrorLabel;
    @FXML
    private Button leaveButton;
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
    private GameCache gameCache;

    @Inject
    public GameLobbyController() {
    }

    @OnRender
    public void manageMemberList() {
        // -----------------------------------------
        // Keep the current game instance up-to-date
        // -----------------------------------------
        if (gameCache == null) {
            gameCache = new GameCache(game, subscriber, webSocketClient);
            // When the game object changes, update local reference and UI
            gameCache.item.addListener((obs, oldVal, newVal) -> {
                if (newVal != null) {
                    this.game = newVal;
                    // Update UI (e.g. name label) on FX thread
                    gameNameLabel.setText(newVal.name());
                    updateStartButton();
                } else {
                    // Game was deleted – leave lobby gracefully
                    app.show("/login/mainLobby");
                }
            });
            // Initial UI
            gameNameLabel.setText(game.name());
        }

        // Update start button on any change to player list
        playerList.addListener((ListChangeListener<Member>) change -> updateStartButton());
        // Clear before loading
        //playerList.clear();
        // REST initial load
        subscriber.subscribe(
            gameMembersService.getGameMembers(game._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    list -> {
                        playerList.addAll(list);
                    },
                    throwable -> {
                        ErrorHandler.create().handle(throwable);
                    }
                )
        );
        // WebSocket updates
        subscriber.subscribe(
            webSocketClient.listen("games." + game._id() + ".members.*.*", Member.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    evt -> {
                        String evtName = evt.event;
                        Member m = evt.data;
                        if (evtName.endsWith(".created")) {
                            playerList.add(m);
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
        // Initial button state
        updateStartButton();

        // render chat box and player list
        renderSubComponents();
    }

    @OnDestroy
    public void onDestroy() {
        // dispose from events
        subscriber.dispose();
    }

    /**
     * Handles the burger menu button click.
     */
    @FXML
    public void handleLeaveButton() {
        String currentUser = tokenProvider.getCurrentUser()._id();
        String gameId = gameCache.get()._id();
        boolean isHost = currentUser.equals(gameCache.get().owner());

        if (isHost) {
            if (playerList.size() <= 1) {
                // Host is alone -> delete game
                subscriber.subscribe(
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

                subscriber.subscribe(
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
            subscriber.subscribe(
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
                "subscriber", subscriber,
                "tokenProvider", tokenProvider
            )
        );
        playerContainer.getChildren().addFirst(playerListNode);
        javafx.scene.layout.VBox.setVgrow(playerListNode, javafx.scene.layout.Priority.ALWAYS);
    }

    /**
     * Enables start button only if all players ready.
     */
    private void updateStartButton() {
        // Treat host as always ready
        String hostId = gameCache.get().owner();
        boolean allReady = playerList.stream()
            .allMatch(m -> m.ready() || m.userId().equals(hostId));
        boolean isHost = tokenProvider.getCurrentUser()._id().equals(gameCache.get().owner());
        // Host button visible and enabled only if host and everyone ready
        startGameButton.setVisible(isHost);
        startGameButton.setDisable(!allReady);
        readyErrorLabel.setVisible(!allReady && isHost);
    }

    /**
     * Adds functionality to the top right burger menu button.
     */
//    @OnRender(1)
//    public void prepareBurgerMenu() {
//        burgerMenuComponent.prepare(overlayPane, burgerMenuButton);
//    }

}
