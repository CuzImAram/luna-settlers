package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.network.Event;
import javafx.animation.PauseTransition;
import javafx.scene.control.skin.VirtualFlow;
import javafx.util.Duration;
import org.junit.jupiter.api.Test;

public class EventLogComponentTest extends InGameControllerTest {

    @Test
    public void updateEventLogRollTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "roll", 6, null, null, null, null)));
        waitForFxEvents();

        double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        pause.setOnFinished(event -> {
            assertEquals(OWN_USER.name() + " rolled a 6.", emc.eventLabel.getText());
            assertEquals("roll", emc.move.action());
        });
        pause.play();
    }

    @Test
    public void updateEventLogOfferTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "offer", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " wants to trade with other players.", emc.eventLabel.getText());
        assertEquals("offer", emc.move.action());
    }
}
