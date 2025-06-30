package de.uniks.stp25.settletp.controller.gameover;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.gameover.components.PlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.services.rest.GameOverCache;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;
import javax.inject.Provider;

@Controller
@Title("SettleTP - Game Over")
public class GameOverController {

    @FXML
    private StackPane overlayPane;
    @FXML
    private Label gameLabel;
    @FXML
    private Button winningPlayerButton;
    @FXML
    private Button leaveGameButton;

    @Inject
    public Provider<PlayerListComponent> playerListComponentProvider;

    @Inject
    App app;

    @Inject
    GameOverCache gameOverCache;

    @Param("game")
    public Game game;

    @Inject
    public GameOverController() {
    }

    @OnInit
    public void init() {
        app.stage().setMaximized(true);
        app.stage().setFullScreen(true);
    }

    @OnRender
    public void renderPlayerList(){
        PlayerListComponent playerListComponent = playerListComponentProvider.get();

        overlayPane.getChildren().add(playerListComponent);
        app.initAndRender(playerListComponent);
    }

    @OnDestroy
    public void destroy(){}
}
