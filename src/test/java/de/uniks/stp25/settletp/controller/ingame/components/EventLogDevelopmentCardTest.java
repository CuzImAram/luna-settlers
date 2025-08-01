package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.model.enums.Resources.GRAIN;
import static de.uniks.stp25.settletp.model.enums.Resources.WOOL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.network.Event;
import java.util.Map;
import javafx.scene.control.skin.VirtualFlow;
import org.junit.jupiter.api.Test;

public class EventLogDevelopmentCardTest extends InGameControllerTest {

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

    @Test
    public void updateEventLogGainBiggestAlienInvasion() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("0", "0", GAME_2._id(), OWN_USER._id(), "biggest-alien-invasion", 0, null, null, null,
                null,null)));
        waitForFxEvents();
        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();
        assertEquals(OWN_USER.name() + " gained the biggest alien invasion.", emc.eventLabel.getText());
    }

    @Test
    public void updateEventLogStoleBiggestAlienInvasion() {
        moveSubject.onNext(new Event<>("games.moves.created",
            new Move("1", "0", GAME_2._id(), OWN_USER._id(), "biggest-alien-invasion", 0, null, null, null,
                null,null)));
        waitForFxEvents();
        assertEquals(1, inGameController.eventLogListView.getChildrenUnmodifiable().size());
        EventMessageComponent emc = (EventMessageComponent) ((VirtualFlow<?>) inGameController.eventLogListView.getChildrenUnmodifiable()
            .getFirst()).getCell(0).getGraphic();
        assertEquals(OWN_USER.name() + " stole the biggest alien invasion.", emc.eventLabel.getText());
    }

}
