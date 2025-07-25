package de.uniks.stp25.settletp.controller.gameover;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.gameover.components.StatisticsCountComponent;
import de.uniks.stp25.settletp.model.cache.GameOverCache;
import de.uniks.stp25.settletp.model.cache.GameStatisticsCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.rest.GameManagementService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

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
                GameStatisticsCache.robbersMoved)));
        roundsStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image", new Image(
                    Objects.requireNonNull(StatisticsController.class.getResourceAsStream(
                        "/de/uniks/stp25/settletp/assets/general/rounds.png"))), "count",
                GameStatisticsCache.rounds)));
        devCardsStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image", new Image(
                    Objects.requireNonNull(StatisticsController.class.getResourceAsStream(
                        "/de/uniks/stp25/settletp/assets/devCards/getDevCard.png"))), "count",
                GameStatisticsCache.developmentCardsPlayed + GameStatisticsCache.victoryCardCount)));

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
        yAxis.setUpperBound(Collections.max(GameStatisticsCache.diceValuesRolled.values()) + 1);

        XYChart.Series<String, Number> series = new XYChart.Series<>();

        GameStatisticsCache.diceValuesRolled.forEach((key, value) -> {
            series.getData().add(new XYChart.Data<>(String.valueOf(key), value));
        });

        diceStatisticsBox.getData().add(series);
    }

    @OnRender(1)
    public void renderResources() {
        GameStatisticsCache.resourcesReceived.forEach((k, v) -> receivedStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image",
                Resources.textureFor(k), "count", v))));
        GameStatisticsCache.resourcesSpent.forEach((k, v) -> spentStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image",
                Resources.textureFor(k), "count", v))));
    }


    @OnDestroy
    public void destroy() {
        dispose();
        logger.info("StatisticsController", "Destroyed");
    }

}
