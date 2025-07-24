package de.uniks.stp25.settletp.controller.gameover;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.controller.gameover.components.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.services.DevCardService;
import de.uniks.stp25.settletp.services.rest.*;
import de.uniks.stp25.settletp.util.*;
import java.util.*;
import javafx.event.*;
import javafx.fxml.*;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;

@Controller
@Title("Luna Settlers - Statistics")
public class StatisticsController extends SimpleController {

    public static final AppLogger logger = AppLogger.of(StatisticsController.class);

    @FXML
    public HBox receivedStatisticsBox;
    @FXML
    public BarChart<String, Number> diceStatisticsBox;
    @FXML
    public HBox spentStatisticsBox;
    @FXML
    public VBox robberStatisticsBox;
    @FXML
    public VBox roundsStatisticsBox;
    @FXML
    public Button leaveGameButton;
    @FXML
    public Button backButton;
    @FXML
    public VBox devCardsStatisticsBox;

    @Inject
    public GameManagementService gameManagementService;

    @Inject
    App app;
    @Inject
    GameOverCache gameOverCache;

    @Inject
    public StatisticsController() {
    }

    @OnInit
    public void init() {

    }

    @OnRender
    public void render() {
        robberStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image", new Image(
                    Objects.requireNonNull(StatisticsController.class.getResourceAsStream(
                        "/de/uniks/stp25/settletp/assets/map/robber/robber.png"))),
                "count",
                ActiveGameCache.robbersMoved)));
        roundsStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image", new Image(
                    Objects.requireNonNull(StatisticsController.class.getResourceAsStream(
                        "/de/uniks/stp25/settletp/assets/general/rounds.png"))), "count",
                ActiveGameCache.rounds)));
        devCardsStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image", new Image(
                    Objects.requireNonNull(StatisticsController.class.getResourceAsStream(
                        "/de/uniks/stp25/settletp/assets/devCards/getDevCard.png"))), "count",
                ActiveGameCache.developmentCardsPlayed + ActiveGameCache.victoryCardCount)));

        this.backButton.setOnAction(this::handleBackButton);
        this.leaveGameButton.setOnAction(this::handleLeaveButton);
    }

    private void handleBackButton(ActionEvent event) {
        app.show("/login/mainMenu/mainLobby/gameLobby/inGame/gameOver");
    }

    public void handleLeaveButton(ActionEvent event) {
        try {
            gameManagementService.leaveAllCurrentUserGames()
                .blockingSubscribe(
                    next -> {
                    },
                    err -> logger.warn("Logout", "Error while leaving games: {}", err.getMessage())
                );
            logger.info("Logout", "User left all games");
            gameOverCache.clean();
        } catch (Exception e) {
            logger.warn("Logout", "Could not leave games: {}", e.getMessage());
        }
        // goto main lobby
        app.stage().setFullScreen(false);
        app.show("/mainMenu/mainLobby");
    }

    @OnRender(1)
    public void renderBarChart() {
        diceStatisticsBox.setLegendVisible(false);
        NumberAxis yAxis = (NumberAxis) diceStatisticsBox.getYAxis();
        yAxis.setTickUnit(1);
        yAxis.setMinorTickCount(0);
        yAxis.setForceZeroInRange(true);
        yAxis.setAutoRanging(false);
        yAxis.setLowerBound(0);
        yAxis.setUpperBound(Collections.max(ActiveGameCache.diceValuesRolled.values()) + 1);

        XYChart.Series<String, Number> series = new XYChart.Series<>();

        ActiveGameCache.diceValuesRolled.forEach((key, value) -> {
            series.getData().add(new XYChart.Data<>(String.valueOf(key), value));
        });

        diceStatisticsBox.getData().add(series);
    }

    @OnRender(1)
    public void renderResources() {
        ActiveGameCache.resourcesReceived.forEach((k, v) -> receivedStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image",
                Resources.textureFor(k), "count", v))));
        ActiveGameCache.resourcesSpent.forEach((k, v) -> spentStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image",
                Resources.textureFor(k), "count", v))));
    }


    @OnDestroy
    public void destroy() {
        dispose();
        logger.info("StatisticsController", "Destroyed");
    }

}
