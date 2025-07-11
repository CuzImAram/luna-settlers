package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.*;
import static org.junit.jupiter.api.Assertions.*;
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
    public void updateEventLogFoundingPhase() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "founding-roll", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals("Founding rolls are being made... and set.", emc.eventLabel.getText());
        assertEquals("founding-roll", emc.move.action());

        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "founding-settlement-1", 0, null, null, null, null)));
        waitForFxEvents();
    }

    @Test
    public void updateEventLogTradeTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "build", 6, null, null, RESOURCES, BANK)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();


        assertEquals(OWN_USER.name() + " wants to trade with other players.", emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogDropTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "drop", 6, null, null, RESOURCES, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " dropped 5 resources.", emc.eventLabel.getText());
        assertEquals("drop", emc.move.action());
    }

    @Test
    public void updateEventLogRobTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "rob", 6, null, ROB, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " placed the robber on " +
                "the Black Hole " +
                "own user robbed own user.", emc.eventLabel.getText());
        assertEquals("rob", emc.move.action());
    }

    @Test
    public void updateEventLogDenyTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "accept", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " denied the trade.", emc.eventLabel.getText());
        assertEquals("accept", emc.move.action());
    }

    @Test
    public void updateEventLogAcceptTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "build", 6, null, null, RESOURCES, "684072366f72202b72406465")));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " traded 4 Alloy for 1 Carbonfiber with the bank.", emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogDroppingTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "dropping", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));

        pause.setOnFinished(event -> {
            assertEquals("A 7 was rolled. Players with more than 7 cards must discard half of them.", emc.eventLabel.getText());
            assertEquals("dropping", emc.move.action());
        });
        pause.play();
    }

    @Test
    public void updateEventLogGainLongestRoadTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "longest-road", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " gained the longest Hyperlane route.", emc.eventLabel.getText());
        assertEquals("longest-road", emc.move.action());
    }

    @Test
    public void updateEventLogLossLongestRoadTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("0", "0", GAME_2._id(), OWN_USER._id(), "longest-road", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " lost the longest Hyperlane route.", emc.eventLabel.getText());
        assertEquals("longest-road", emc.move.action());
    }

    @Test
    public void updateEventLogGainVictoryPointTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("1", "0", GAME_2._id(), OWN_USER._id(), "victory-point", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " gained 1 victory point.", emc.eventLabel.getText());
        assertEquals("victory-point", emc.move.action());
    }

    @Test
    public void updateEventLogLossVictoryPointTest() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("-2", "0", GAME_2._id(), OWN_USER._id(), "victory-point", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " lost 2 victory points.", emc.eventLabel.getText());
        assertEquals("victory-point", emc.move.action());
    }

    @Test
    public void updateEventLogEndedTurn() {
        moveSubject.onNext(new Event<>("games.moves.created", new Move("-2", "0", GAME_2._id(), OWN_USER._id(), "build", 6, null, null, null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>)inGameController.eventLogListView.getChildrenUnmodifiable().getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " ended their turn.", emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }
}
