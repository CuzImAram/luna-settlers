package de.uniks.stp25.settletp.controller.gameover;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.gameover.components.PlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.cache.GameOverCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.GameManagementService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.beans.value.ChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Controller
@Title("SettleTP - Game Over")
public class GameOverController extends SimpleController {

    public static final AppLogger logger = AppLogger.of(GameOverController.class);

    @FXML
    private StackPane overlayPane;
    @FXML
    private Text gameLabel;
    @FXML
    private Button leaveGameButton;
    @FXML
    private Button showStatisticsButton;
    @FXML
    private StackPane switchButtonPane;

    PlayerListComponent playerListComponent = new PlayerListComponent();

    @Inject
    public Provider<PlayerListComponent> playerListComponentProvider;

    @Inject
    App app;

    @Inject
    GameOverCache gameOverCache;
    @Inject
    public GameManagementService gameManagementService;
    @Inject
    TokenProvider tokenProvider;

    @Param("game")
    public Game game;

    ChangeListener<State> currentStateListener = (observable, oldValue, newValue) -> {
        renderGameLabel();
    };

    @Inject
    public GameOverController() {
    }

    @OnInit
    public void init() {
        gameOverCache.getState().addListener(currentStateListener);
        app.stage().setMaximized(true);
        app.stage().setFullScreen(true);
    }

    @OnRender
    public void render() {
        this.leaveGameButton.setOnAction(this::handleLeaveGameButton);
        this.showStatisticsButton.setOnAction(this::handleShowStats);
    }

    public void renderGameLabel() {
        if (gameOverCache.getState().get().winner().equals(tokenProvider.getCurrentUser()._id())) {
            if (gameLabel != null) {
                gameLabel.setText("You won the game!");
            }
        } else {
            if (gameLabel != null) {
                gameLabel.setText("Game Over!");
            }
        }
    }

    @OnRender(1)
    public void renderPlayerList() {
        playerListComponent = playerListComponentProvider.get();

        overlayPane.getChildren().add(playerListComponent);
        app.initAndRender(playerListComponent);
    }

    @FXML
    public void handleLeaveGameButton(ActionEvent event) {
        try {
            gameManagementService.leaveAllCurrentUserGames()
                .blockingSubscribe(
                    next -> {
                    },
                    err -> logger.warn("Logout", "Error while leaving games: {}", err.getMessage())
                );
            logger.info("Logout", "User left all games");
            gameOverCache.getState().removeListener(currentStateListener);
            gameOverCache.clean();
        } catch (Exception e) {
            logger.warn("Logout", "Could not leave games: {}", e.getMessage());
        }
        // goto main lobby
        app.show("/login/mainLobby");
    }

    public void handleShowStats(ActionEvent event) {
        app.show("/login/mainLobby/gameLobby/inGame/gameOver/statistics");
    }

    @OnDestroy
    public void destroy() {
        if (gameOverCache.getState() != null) {
            gameOverCache.getState().removeListener(currentStateListener);
        }

        app.stage().setMaximized(false);
        app.stage().setFullScreen(false);

        logger.info("GameOverController", "Destroyed");
        dispose();
    }
}
