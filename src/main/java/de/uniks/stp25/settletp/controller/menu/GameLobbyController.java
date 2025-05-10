package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;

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
    public GameLobbyController() {

    }

    @FXML
    public void leaveButtonClicked(){
        app.show("/login/mainLobby");
    }

}
