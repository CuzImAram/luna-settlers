package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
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

    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;
    @Inject
    public Provider<GameLobbyPlayerListComponent> playerListComponentProvider;
    @Inject
    public Provider<ChatComponent> chatComponentProvider;
    @Inject
    public Subscriber subscriber;
    @Inject
    public GameMembersService gameMembersService;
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

    @Inject
    public GameLobbyController() {
    }

    @OnRender
    public void manageMemberList() {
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
        app.show("/login/mainLobby");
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
                "game", game,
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
        boolean allReady = playerList.stream().allMatch(Member::ready);
        startGameButton.setDisable(!allReady);
        readyErrorLabel.setVisible(!allReady);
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

}
