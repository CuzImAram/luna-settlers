package de.uniks.stp25.settletp.controller.gameover;

import de.uniks.stp25.settletp.controller.*;
import javafx.fxml.*;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.fulib.fx.annotation.controller.*;

@Controller
@Title("SettleTP - Statistics")
public class StatisticsController extends SimpleController {

    @FXML
    public HBox receivedStatisticsBox;
    @FXML
    public BarChart<Integer, Integer> diceStatisticsBox;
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


}
