package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyPlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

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


    @Inject
    public Provider<GameLobbyPlayerListComponent> playerListComponentProvider;

    @Param("playerList")
    public ObservableList<Member> playerList = FXCollections.observableArrayList(
        // Example player list
        new Member("0", "0", "1", "0", false),
        new Member("0", "0", "2", "0", false),
        new Member("0", "0", "3", "0", false),
        new Member("0", "0", "4", "0", false),
        new Member("0", "0", "5", "0", false),
        new Member("0", "0", "6", "0", false),
        new Member("0", "0", "7", "0", false),
        new Member("0", "0", "8", "0", false)
    );
    @Param("game")
    public Game game = new Game("0", "0", "1", "name", "1", 0);

    @Inject
    public GameLobbyController() {
    }

    @OnRender
    public void onRender() {
        
        playerContainer.getChildren().add(
            app.initAndRender(
                playerListComponentProvider.get(),
                Map.of("game", game, "playerList", playerList)
            )
        );
    }

    @FXML
    public void leaveButtonClicked() {
        app.show("/login/mainLobby");
    }

}
