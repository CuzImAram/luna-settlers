package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.ChatComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import de.uniks.stp25.settletp.services.UserCache;
import de.uniks.stp25.settletp.util.ErrorHandler;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Title("SettleTP - Game Lobby")
@Controller
public class GameLobbyController extends SimpleController {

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
    public UserCache userCache;
    @Param("playerList")
    public ObservableList<Member> playerList = FXCollections.observableArrayList();
    @Param("game")
    public Game game;

    @Inject
    public GameLobbyController() {
    }

    @OnRender
    public void onRender() {
        // Only render subcomponents after UserCache initialization
        userCache.initializedProperty().addListener((obs, oldV, newV) -> {
            if (newV) {
                renderSubComponents();
            }
        });
        // If already initialized, render immediately
        if (userCache.initializedProperty().get()) {
            renderSubComponents();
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

        chatContainer.getChildren().add(
            app.initAndRender(
                chatComponentProvider.get(),
                Map.of("game", game, "userCache", userCache)
            )
        );
        playerContainer.getChildren().add(
            app.initAndRender(
                playerListComponentProvider.get(),
                Map.of("game", game, "playerList", playerList, "userCache", userCache)
            )
        );
    }

    @OnRender
    public void manageMemberList() {
        // Clear before loading
        playerList.clear();
        // REST initial load
        subscriber.subscribe(
            gameMembersService.getGameMembers(game._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(playerList::addAll, throwable -> ErrorHandler.create().handle(throwable))
        );
        // WebSocket updates
        subscriber.subscribe(
            webSocketClient.listen("games." + game._id() + ".members.*.*", Member.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(evt -> {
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
                }, throwable -> ErrorHandler.create().handle(throwable))
        );
    }

    @FXML
    public void leaveButtonClicked() {
        app.show("/login/mainLobby");
    }

}
