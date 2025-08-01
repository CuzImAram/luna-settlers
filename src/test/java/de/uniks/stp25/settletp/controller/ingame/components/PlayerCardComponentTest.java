package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER_UPDATED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.network.Event;
import javafx.application.Platform;
import javafx.scene.control.skin.VirtualFlow;
import org.junit.jupiter.api.Test;

public class PlayerCardComponentTest extends InGameControllerTest {

    @Test
    public void updatePlayerTest() {
        Platform.runLater(() -> {
            // get first PlayerComponent from Listview
            PlayerComponent pc = (PlayerComponent) ((VirtualFlow<?>)inGameController.playersList.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();
            int size = inGameController.playersList.getChildrenUnmodifiable().size();
            assertInstanceOf(PlayerComponent.class, pc);
            // check initial rendering
            assertEquals("4", pc.resourceCountLabel.getText());
            assertEquals("user 2", pc.playerNameLabel.getText());
            assertEquals("1", pc.victoryPointCountLabel.getText());
            assertEquals("0", pc.alienInvasionCountLabel.getText());
            assertEquals("0xffffffff", pc.victoryPointCountLabel.getTextFill().toString());
            assertEquals("0xffffffff", pc.longestRoadCountLabel.getTextFill().toString());
            assertEquals("0xffffffff", pc.alienInvasionCountLabel.getTextFill().toString());

            // send event
            ownPlayerSubject.onNext(new Event<>("players." + PLAYER_UPDATED.userId() + ".updated", PLAYER_UPDATED));
        });
        waitForFxEvents();
        Platform.runLater(() -> {
            // get first PlayerComponent again
            PlayerComponent pc = (PlayerComponent) ((VirtualFlow<?>)inGameController.playersList.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();
            assertInstanceOf(PlayerComponent.class, pc);
            // check that playerCard was overridden (not added) and Values have changed
            assertEquals(1, inGameController.playersList.getChildrenUnmodifiable().size()); // or `size`, if dynamic
            assertEquals("6", pc.resourceCountLabel.getText());
            assertEquals("user 2", pc.playerNameLabel.getText());
            assertEquals("4", pc.victoryPointCountLabel.getText());
            assertEquals("3", pc.alienInvasionCountLabel.getText());
            assertEquals("0xffd700ff", pc.victoryPointCountLabel.getTextFill().toString());
            assertEquals("6", pc.longestRoadCountLabel.getText());
            assertEquals("0xffd700ff", pc.alienInvasionCountLabel.getTextFill().toString());
        });    }

}
