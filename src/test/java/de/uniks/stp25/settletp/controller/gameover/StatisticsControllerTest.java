package de.uniks.stp25.settletp.controller.gameover;

import static de.uniks.stp25.settletp.model.enums.Resources.*;
import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
import java.util.*;
import javafx.stage.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.*;
import org.mockito.junit.jupiter.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
public class StatisticsControllerTest extends ControllerTest {

    protected StatisticsController statisticsController;

    @Override
    public void start(Stage stage) throws Exception {
        // Setup stats using the new GameStatisticsCache
        GameStatisticsCache.robbersMoved = 5;
        GameStatisticsCache.rounds = 30;
        for (int i = 2; i <= 12; i++) {
            GameStatisticsCache.diceValuesRolled.put(i, 5);
        }
        Arrays.stream(Resources.values()).distinct().filter(r -> !r.equals(UNKNOWN)).forEach(r -> {
            GameStatisticsCache.resourcesSpent.put(r, 3);
            GameStatisticsCache.resourcesReceived.put(r, 3);
        });

        super.start(stage);

        statisticsController = testComponent.statisticsController().get();
        app.show(statisticsController);
    }

    @Test
    public void testLeaveGame() {
        assertEquals("Luna Settlers - Statistics", stage.getTitle());

        interact(() -> statisticsController.handleLeaveButton(null));

        assertEquals("Luna Settlers - Main Lobby", stage.getTitle());
    }
}
