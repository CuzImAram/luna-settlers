package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.BANK;
import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.RESOURCES;
import static de.uniks.stp25.settletp.controller.TestConstants.ROB;
import static de.uniks.stp25.settletp.model.enums.Resources.GRAIN;
import static de.uniks.stp25.settletp.model.enums.Resources.WOOL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.network.Event;
import java.util.Map;
import javafx.animation.PauseTransition;
import javafx.scene.control.skin.VirtualFlow;
import javafx.util.Duration;
import org.junit.jupiter.api.Test;

public class EventLogComponentTest extends InGameControllerTest {

    @Test
    public void updateEventLogRollTest() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "roll", 6, null, null, null, null,
                null)));
        waitForFxEvents();

        double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        pause.setOnFinished(event -> {
            assertEquals(OWN_USER.name() + " rolled a 6.", emc.eventLabel.getText());
            assertEquals("roll", emc.move.action());
        });
        pause.play();
    }

    @Test
    public void updateEventLogTradeTest() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "build", 6, null, null, RESOURCES,
                BANK, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " wants to trade with other players.",
            emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogDropTest() {

        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "drop", 6, null, null, RESOURCES,
                null, null)));

        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " dropped 5 resources.", emc.eventLabel.getText());
        assertEquals("drop", emc.move.action());
    }

    @Test
    public void updateEventLogRobTest() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "rob", 6, null, ROB, null, null,
                null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " placed the robber on " +
            "the Black Hole " +
            "own user robbed own user.", emc.eventLabel.getText());
        assertEquals("rob", emc.move.action());
    }

    @Test
    public void updateEventLogAcceptTest() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "build", 6, null, null, RESOURCES,
                "684072366f72202b72406465", null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " traded 4 Alloy for 1 Carbonfiber with the bank.",
            emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogDroppingTest() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "dropping", 6, null, null, null,
                null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));

        pause.setOnFinished(event -> {
            assertEquals(
                "A 7 was rolled. Players with more than 7 cards must discard half of them.",
                emc.eventLabel.getText());
            assertEquals("dropping", emc.move.action());
        });
        pause.play();
    }

    @Test
    public void updateEventLogGainLongestRoadTest() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "longest-road", 6, null, null, null,
                null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " gained the longest Hyperlane route.",
            emc.eventLabel.getText());
        assertEquals("longest-road", emc.move.action());
    }

    @Test
    public void updateEventLogLossLongestRoadTest() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "longest-road", 6, null, null, null,
                null, null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " lost the longest Hyperlane route.",
            emc.eventLabel.getText());
        assertEquals("longest-road", emc.move.action());
    }

    @Test
    public void updateEventLogGainVictoryPointTest() {

        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "victory-point", 6, null, null, null,
                null, null)));

        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " gained 1 victory point.", emc.eventLabel.getText());
        assertEquals("victory-point", emc.move.action());
    }

    @Test
    public void updateEventLogLostVictoryPoint() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("-2", "0", GAME_2._id(), OWN_USER._id(), "victory-point", 6, null, null, null,
                null,
                null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " lost 2 victory points.", emc.eventLabel.getText());
        assertEquals("victory-point", emc.move.action());
    }

    @Test
    public void updateEventLogBuyDevelopmentCard() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "build", 0, null, null, null,
                null,
                "new")));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " purchased a development card.", emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogPlayKnight() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "build", 0, null, null, null,
                null,
                "knight")));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " played an alien card.", emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogPlayMonopoly() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "build", 0, null, null, null,
                null,
                "monopoly")));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " played a Monopoly card", emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogPlayYearOfPlenty() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "build", 0, null, null, null,
                null,
                "year-of-plenty")));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " played a Year of the Plenty card",
            emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogPlayRoadBuilding() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "build", 0, null, null, null,
                null,
                "road-building")));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " played a Hyperlane Building card.",
            emc.eventLabel.getText());
        assertEquals("build", emc.move.action());
    }

    @Test
    public void updateEventLogMonopoly() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "monopoly", 0, null, null,
                Map.of(GRAIN, 2),
                null,
                null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals("and took all Food.", emc.eventLabel.getText());
        assertEquals("monopoly", emc.move.action());
    }

    @Test
    public void updateEventLogYearOfPlentySingleResource() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "year-of-plenty", 0, null, null,
                Map.of(GRAIN, 2),
                null,
                null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals("and took two Food.", emc.eventLabel.getText());
        assertEquals("year-of-plenty", emc.move.action());
    }

    @Test
    public void updateEventLogYearOfPlentyTwoResources() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "year-of-plenty", 0, null, null,
                Map.of(GRAIN, 1, WOOL, 1),
                null,
                null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertTrue("and took one Biofiber and one Food.".equals(emc.eventLabel.getText())
            || "and took one Food and one Biofiber.".equals(emc.eventLabel.getText()));
        assertEquals("year-of-plenty", emc.move.action());
    }

    @Test
    public void updateEventLogRoadBuilding() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "build-road", 0, null, null, null,
                null,
                null)));
        waitForFxEvents();

        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();

        assertEquals(OWN_USER.name() + " built a Hyperlane.", emc.eventLabel.getText());
        assertEquals("build-road", emc.move.action());
    }
}
