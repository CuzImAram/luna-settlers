package de.uniks.stp25.settletp.controller.gameover;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.gameover.components.PlayerListComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.rest.GameManagementService;
import de.uniks.stp25.settletp.services.rest.GameOverCache;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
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
public class GameOverController extends SimpleController {

    public static final AppLogger logger = AppLogger.of(GameOverController.class);

    @FXML
    private StackPane overlayPane;
    @FXML
    private Text gameLabel;
    @FXML
    private Button leaveGameButton;
    @FXML
    private StackPane switchButtonPane;

    public Button showStatistcsButton = new Button();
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

    ChangeListener<State> currentStateListener  = (observable, oldValue, newValue) -> {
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
    public void renderGameLabel() {
        if (gameOverCache.getState().get().winner().equals(tokenProvider.getCurrentUser()._id())) {
            gameLabel.setText("You won the game!");
        } else {
            gameLabel.setText("Game Over!");
        }
    }

    @OnRender(1)
    public void renderPlayerList(){
        playerListComponent = playerListComponentProvider.get();

        overlayPane.getChildren().add(playerListComponent);
        app.initAndRender(playerListComponent);
    }

    @OnRender(1)
    public void renderSwitchButtonPane(){
        showStatistcsButton.setText("Show statistics");
        showStatistcsButton.setMinWidth(250);
        showStatistcsButton.getStyleClass().add("auth-button");
        leaveGameButton.setMinWidth(250);

        showStatistcsButton.setOnAction(event -> {
            showStatistcsButton.setManaged(false);
            showStatistcsButton.setVisible(false);

            playerListComponent.setVisible(false);
            playerListComponent.setManaged(false);
        });

        switchButtonPane.getChildren().clear();
        switchButtonPane.getChildren().add(showStatistcsButton);
    }

    @FXML
    private void handleLeaveGameButton() {
        try {
            gameManagementService.leaveAllCurrentUserGames()
                    .blockingSubscribe(
                            next -> {
                            },
                            err -> logger.warn("Logout", "Error while leaving games: {}", err.getMessage())
                    );
            logger.info("Logout", "User left all games");
        } catch (Exception e) {
            logger.warn("Logout", "Could not leave games: {}", e.getMessage());
        }
        // goto main lobby
        app.show("/login/mainLobby");
    }

    @OnDestroy
    public void destroy(){
        gameOverCache.getState().removeListener(currentStateListener);
        gameOverCache.clean();
        dispose();

        logger.info("GameOverController", "Destroyed");
    }
}
