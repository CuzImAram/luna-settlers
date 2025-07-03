package de.uniks.stp25.settletp.controller.gameover;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.controller.gameover.components.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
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
@Title("SettleTP - Statistics")
public class StatisticsController extends SimpleController {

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

    @Inject
    App app;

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
                        "/de/uniks/stp25/settletp/assets/icons/logo_luna_lindworms.png"))),
                "count",
                ActiveGameCache.robbersMoved)));
        roundsStatisticsBox.getChildren()
            .add(app.initAndRender(new StatisticsCountComponent(), Map.of("image", new Image(
                    Objects.requireNonNull(StatisticsController.class.getResourceAsStream(
                        "/de/uniks/stp25/settletp/assets/trade/player.png"))), "count",
                ActiveGameCache.rounds)));

        this.backButton.setOnAction(this::handleBackButton);
        this.leaveGameButton.setOnAction(this::handleLeaveButton);
    }

    private void handleBackButton(ActionEvent event) {

    }

    private void handleLeaveButton(ActionEvent event) {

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


}
