package de.uniks.stp25.settletp.controller.gameover;

import static de.uniks.stp25.settletp.controller.TestConstants.*;
import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.controller.*;
import de.uniks.stp25.settletp.model.cache.*;
import javafx.stage.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.*;
import org.mockito.junit.jupiter.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
public class GameOverControllerTest extends ControllerTest {

    protected GameOverController gameOverController;


    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);

        gameOverController = testComponent.gameOverController().get();

        // init caches with necessary data
        gameOverController.gameOverCache.setGameId(GAME_2._id());

        // Setup dice statistics using the new GameStatisticsCache
        for (int i = 2; i <= 12; i++) {
            GameStatisticsCache.diceValuesRolled.put(i, 0);
        }

        app.show(gameOverController);
    }

    @Test
    public void testShowStatistics() {
        assertEquals("Luna Settlers - Game Over", stage.getTitle());

        interact(() -> gameOverController.handleShowStats(null));

        assertEquals("Luna Settlers - Statistics", stage.getTitle());
    }

    @Test
    public void testLeaveGameStatistics() {
        assertEquals("Luna Settlers - Game Over", stage.getTitle());

        interact(() -> gameOverController.handleLeaveGameButton(null));

        assertEquals("Luna Settlers - Main Lobby", stage.getTitle());
    }
}
