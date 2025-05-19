package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.network.repositories.GamesRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.GameService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;

@Title("SettleTP - Game Lobby")
@Controller
public class GameLobbyController extends SimpleController {

    public Button toggleSoundButton;
    public Label gameNameLabel;
    public Button burgerMenuButton;
    public VBox playerContainer;
    public Button startGameButton;
    public Label readyErrorLabel;
    public Button leaveButton;

    @Inject
    Subscriber subscriber;
    @Inject
    WebSocketClient webSocketClient;
    @Inject
    GameService gameService;

    ObservableList<Game> games = FXCollections.observableArrayList();

    @Inject
    public GameLobbyController() {

    }

    @FXML
    public void leaveButtonClicked(){
        app.show("/login/mainLobby");
    }
}
