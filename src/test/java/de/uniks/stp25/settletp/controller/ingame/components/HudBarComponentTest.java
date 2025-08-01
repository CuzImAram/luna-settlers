package de.uniks.stp25.settletp.controller.ingame.components;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Test;

public class HudBarComponentTest extends InGameControllerTest {

    private static final Logger log = LogManager.getLogger(HudBarComponentTest.class);

    @Test
    public void leaveGameTest() {
        Platform.runLater(() -> {
            BurgerMenuComponent burger = inGameController.overlayPane.getChildren().stream()
                .filter(c -> c instanceof BurgerMenuComponent)
                .map(c -> (BurgerMenuComponent) c)
                .findAny().orElseThrow();
            burger.prepareFriendList();
            burger.menuButton.fire();
            burger.leaveMatchButton.fire();
        });
        waitForFxEvents();

        // verify that mainLobby is shown
        // Not that leaving the game on the Server is not possible once the game has started
        verify(app).show(eq("/mainMenu/mainLobby"));
    }

    @Test
    public void testHudComponentMethods() {
        Platform.runLater(() -> {
            Stage testStage = new Stage();
            VBox testRoot = new VBox();
            Scene testScene = new Scene(testRoot);
            testStage.setScene(testScene);

            HudComponent hudComponent = testComponent.hudComponent().get();
            testRoot.getChildren().add(hudComponent);

            Player player = new Player("testId", "testUserId", "testName", true, 0,
                Map.of(Resources.BRICK, 5,
                    Resources.GRAIN, 3,
                    Resources.LUMBER, 2,
                    Resources.ORE, 4,
                    Resources.WOOL, 1),
                Map.of(BuildingEnum.ROAD, 15,
                    BuildingEnum.SETTLEMENT, 5,
                    BuildingEnum.CITY, 4),
                0, 0, false, false, Collections.emptyMap(), null, 0);

            try {
                hudComponent.setPreviousResources(new HashMap<>(player.resources()));

                hudComponent.updateResources(player.resources());

                hudComponent.updateResourcesAndStructures(player);

                Label testLabel = new Label("10");
                testRoot.getChildren().add(testLabel);
                testLabel.setVisible(true);

                hudComponent.checkAndShowChangeTooltip(testLabel, 15, 10);
                hudComponent.showChangeTooltip(testLabel, 5);

                Map<Resources, Integer> newResources = Map.of(
                    Resources.BRICK, 6,
                    Resources.GRAIN, 4,
                    Resources.LUMBER, 3,
                    Resources.ORE, 5,
                    Resources.WOOL, 2
                );
                hudComponent.toolTipResourceCheckAll(newResources);

                testStage.show();
                Thread.sleep(500);

                // Cleanup
                testStage.close();

            } catch (Exception e) {
                log.error(e);
            }
        });

        waitForFxEvents();
    }
}
